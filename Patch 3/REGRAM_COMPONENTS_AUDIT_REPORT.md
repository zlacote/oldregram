# Regram (`telegram-13.4`) — Patch 3: UI Components (`org/telegram/ui/Components/**`)

- **Базовый срез:** `regram-telegram-13.4-ui-components.zip` (коммит `d801729ed8cc31d04f94bfd67f765e567d08e896`, 829 Java-файлов)
- **Изменено файлов:** 50 (все публичные API и сигнатуры сохранены; сторонние классы вне среза не выдумывались)
- **Дифф:** `+474 / -890` строк
- **Артефакты в папке `Regram/Patch 3`:**
  1. `regram-telegram-13.4-ui-components-optimized.zip` — полный обновлённый срез `Components` + патч и отчёт внутри
  2. `regram-telegram-13.4-ui-components-fixes-and-dedup.patch` — чистый unified diff (`git apply` / `patch -p1`)
  3. `REGRAM_COMPONENTS_AUDIT_REPORT.md` — этот отчёт

---

## 1. Реальные баги, NPE, бесконечный цикл и утечки ресурсов

1. **`org/telegram/ui/Components/Paint/Slice.java`**
   - **Бесконечный цикл (`getData()`):** при чтении обрезанного/повреждённого файла `fin.read(input)` возвращал `-1`, но при `inflater.needsInput() == true` цикл `while (true)` уходил на бесконечный `continue`. Добавлен выход при `numRead == -1`.
   - **Утечка нативной памяти zlib (`Deflater`/`Inflater`) и файловых дескрипторов:** `deflater.end()` и `inflater.end()` перенесены в `finally`, `FileOutputStream`/`FileInputStream` переведены на `try-with-resources`, буфер увеличен с 1 КБ до 4 КБ.
2. **`org/telegram/ui/Components/ChatAttachAlertLocationLayout.java`**
   - **Утечка нативного `MediaMetadataRetriever`:** экземпляр при извлечении геолокации из видео никогда не вызывал `release()`. Обёрнут в `try/finally` с `mediaMetadataRetriever.release()`.
   - Предкомпилирован `static final Pattern VIDEO_LOCATION_PATTERN`.
3. **`org/telegram/ui/Components/WebPlayerView.java`**
   - **NPE при пустом ответе:** `return done ? result.toString() : null;` падал с `NullPointerException`, если сервер возвращал 0 байт (`done == true`, `result == null`).
   - **Порча многобайтовых UTF-8 символов на границе 32 КБ чанков:** `new String(data, 0, read, "UTF-8")` заменён на потоковый `InputStreamReader(..., StandardCharsets.UTF_8)` с `char[8192]`.
   - Добавлен `httpConnection.disconnect()` после завершения.
4. **`org/telegram/ui/Components/TranslateAlert2.java`**
   - Добавлены таймауты `connectTimeout`/`readTimeout` (15s) и `connection.disconnect()` в `finally`.
   - Посимвольное чтение `reader.read()` заменено на буферное `char[4096]`, а квадратичная конкатенация `result += blockText` в цикле — на `StringBuilder`.
5. **`org/telegram/ui/Components/PhotoViewerWebView.java`**
   - Добавлены таймауты (15s), `con.disconnect()` в `finally`, `try-with-resources` для `OutputStream`/`InputStream`, null-check на `getErrorStream()` (устраняет NPE при HTTP-ошибке без тела) и `StandardCharsets.UTF_8`.
6. **Незакрытые / утекавшие `FileOutputStream`, `InputStream` и `RandomAccessFile` (12 файлов):**
   - `ChatAttachAlert.java` (`new FileOutputStream(file)` в `b.compress(...)` вообще не закрывался)
   - `StickersAlert.java` (`new FileOutputStream(file)` в `b.compress(...)` вообще не закрывался)
   - `Paint/Views/PhotoView.java` (`new FileOutputStream(segmentedFile)` вообще не закрывался; при ошибке `segmentedFile` больше не фиксируется как валидный файл)
   - `ChatThemeBottomSheet.java` (оба `FileOutputStream` при выборе обоев вообще не закрывались + добавлена проверка `bitmap != null`)
   - `WallpaperUpdater.java` (2 из 3 `FileOutputStream` вообще не закрывались + проверка `bitmap != null`)
   - `VideoSeekPreviewImage.java` (`RandomAccessFile` вообще не закрывался)
   - `voip/PrivateVideoPreviewDialog.java` (`FileOutputStream` вообще не закрывался), `voip/PrivateVideoPreviewDialogNew.java`, `voip/VoIPTextureView.java`
   - `ChatAttachAlertPhotoLayout.java` (убраны 2 лишних `ByteArrayOutputStream` + `toByteArray()` при сохранении PNG 800×800 — теперь стриминг напрямую в `FileOutputStream` с `try-with-resources`; закрыты потоки на строках 2988 и 3081; гарантирован `lastBitmap.recycle()` в `finally`; null-check `bitmap`)
   - `ChatActivityEnterView.java` (`editPhoto`: `try-with-resources`, null-check `openInputStream`, буфер 8 КБ вместо 1 КБ, убран `fos.flush()` на каждом килобайте)
   - `Crop/CropView.java` (`try-with-resources`)
7. **Мутация общих `Drawable`-ресурсов без `.mutate()` перед `setColorFilter` (8 файлов):**
   - `AvatarConstructorFragment.java`, `BackupImageView.java`, `ChatActivityEnterView.java`, `ChatAttachAlertPollLayout.java`, `InviteLinkBottomSheet.java`, `Paint/Views/PaintTextOptionsView.java`, `Premium/StarParticlesView.java`, `Premium/boosts/cells/statistics/GiftedUserCell.java`.

---

## 2. Оптимизации на hot path

1. **`org/telegram/ui/Components/CheckBox2.java`**
   - Убрана аллокация `new Paint()` на **каждом кадре `onDraw`** (при наличии `iconDrawable`) — вынесено в ленивое поле `iconStrokePaint` с `Paint.ANTI_ALIAS_FLAG`.
2. **`org/telegram/ui/Components/voip/VoIPToggleButton.java`**
   - Удалён дублирующийся блок `if (iconChangeColor)` в `onDraw`, из-за которого на каждом кадре создавалось по 2 `PorterDuffColorFilter`. Введён кэш `getIconMultiplyFilter(color)`.
3. **`org/telegram/ui/Components/FilterTabsView.java`**
   - Убрано безусловное покадровое создание `new PorterDuffColorFilter(...)` в `onDraw` каждого таба папок (пересоздаётся только при изменении цвета текста).
4. **`org/telegram/ui/Components/TopicsSidePanel.java`**
   - Кэширование `PorterDuffColorFilter` для иконок pin/mute в `onDraw` вместо 2 аллокаций на каждый кадр.
5. **Предкомпиляция регулярных выражений (`static final Pattern`):**
   - `DialogsBotsAdapter.java`, `PostsSearchContainer.java`, `Premium/GLIcon/Icon3D.java`, `TextSelectionHint.java`, `ChatAttachAlertLocationLayout.java`.

---

## 3. Логическая дедубликация (без изменения публичных API)

1. **`Paint/Views/EntityView.java` + 9 наследников** (`LinkView`, `LocationView`, `TextPaintView`, `WeatherView`, `MessageEntityView`, `PhotoView`, `ReactionWidgetEntityView`, `RoundView`, `StickerView`):
   - В `EntityView` вынесен `getDefaultSelectionBounds(int extraDp)` (объединены 3 одинаковых `getSelectionBounds`).
   - В `EntityView.SelectionView` вынесены `pointInsideRectHandle`, `drawRectSelection`, `pointInsideCircleHandle` (заодно заменён `Math.pow(..., 2)` на умножение `dx * dx + dy * dy`) и `drawCircleSelection` — объединены 6 прямоугольных и 3 круглых selection-вью (удалено ~500 строк точного дубликата).
2. **`BitmapSectionsItemDecoration.java` + `SectionsScrollView.java`**: общий `sortOpaqueIntervals(float[], int)`.
3. **`Forum/ForumUtilities.java`**: объединены обе перегрузки `setMonoForumAvatar` через `resolveMonoForumAvatarChat(...)`.
4. **`TextPaintMarkSpan.java` + `TextPaintUrlSpan.java`**: объединены все 4 одинаковых `updateMeasureState`/`updateDrawState` через `TextPaintMarkSpan.applyTextPaint(...)`.
5. **`BlobDrawable.java` + `CapsuleBlobDrawable.java`**: общий `BlobDrawable.stepAmplitude(...)`.
6. **`Premium/boosts/adapters/BoostAdapter.java` + `SelectorAdapter.java`**: общий `SelectorAdapter.resolveParticipantsCount(...)`.

---

## 4. Верификация и риски
- По всем 50 изменённым файлам пройдена статическая проверка: 0 ошибок баланса скобок, 0 сломанных строковых/символьных литералов, 0 дублирующихся или отсутствующих импортов, 13/13 кросс-файловых проверок видимости пройдены.
- Полная компиляция Gradle не выполнялась из-за отсутствия экранов/ядра/ресурсов в срезе — после применения патча рекомендуется прогнать `./gradlew assembleDebug`.
