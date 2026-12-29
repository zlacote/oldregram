# Regram (`telegram-13.4`) — Отчёт по исправлениям, оптимизациям и дедубликации

- **Базовый срез:** `regram-telegram-13.4-core-messenger.zip` (коммит `d801729ed8cc31d04f94bfd67f765e567d08e896`, 666 Java-файлов)
- **Изменено файлов:** 49 (публичные API и сигнатуры сохранены; сторонние файлы вне среза не выдумывались)
- **Артефакты в папке Regram:**
  1. `regram-telegram-13.4-core-messenger-optimized.zip` — полный обновлённый срез исходников (готов к применению поверх дерева)
  2. `regram-telegram-13.4-fixes-and-dedup.patch` — чистый unified diff (`git apply` / `patch -p1`)
  3. `REGRAM_AUDIT_REPORT.md` — этот отчёт

---

## 1. Критические баги, гонки потоков, утечки и NPE

### 1.1 Модуль `com/radolyn/ayugram/**`
- **`AyuConfig.java`**
  - Исправлен `shouldSaveFor`: для групп/каналов (`!DialogObject.isUserDialog(dialogId)`) больше не вызывается `getUser(Math.abs(dialogId))`, что раньше вызывало ложные совпадения ID групп с ботами и потерю истории.
  - Переиспользуемый `static final Gson GSON` вместо аллокации `new Gson()` при каждом чтении/записи regex-фильтров; защита `getRegexFilters()` от `null` и `JsonSyntaxException`; проверка границ в `editFilter`/`removeFilter`.
  - В `setGhostMode()` 4 раздельных `.apply()` через общий мутабельный `editor` объединены в одну атомарную транзакцию `preferences.edit()...apply()`.
- **`AyuFilter.java`**
  - `patterns` переведён на `volatile`, `filteredCache` защищён `cacheLock` (матчинг regex выполняется вне лока, чтобы UI и фон не блокировали друг друга).
  - `Pattern.compile` обёрнут в `try/catch (PatternSyntaxException)` — один битый регекс больше не роняет приложение.
  - Ограничен рост кэша (`MAX_CACHED_DIALOGS = 128`, `MAX_CACHED_MESSAGES_PER_DIALOG = 512`), устранена утечка RAM.
- **`AyuUtils.java`**
  - Исправлен off-by-one в `getMinRealId` (`i >= 0` вместо `i > 0`) + null-проверки.
  - Защита от NPE/OOB в `extractImageSizeFromName` (`TextUtils.isEmpty`, `end <= start`, `size.length < 2`), `shortify` (`maxLength <= 0`), `blurify` (`entities == null`), `htmlToString` (`text == null`).
- **`AyuForwarder.java`**
  - Убран сужающий каст `(int) messagePath.length()` в `mapDocument` (`TLRPC.Document.size` имеет тип `long` — исправлено переполнение для файлов > 2 ГБ).
  - Добавлены проверки пустых списков и `null` (`messages`, `message`, `messageOwner`, `photo`, `generatePhotoSizes(...) == null`).
- **`AyuMessagesController.java` & `AyuData.java`**
  - Потокобезопасный DCL с `volatile instance` и синхронизированным `clean()` + синхронизация `AyuData.create()`/`clean()` с `volatile`-ссылками и null-check перед `database.close()`.
  - Исправлено сравнение медиа в `onMessageEditedInner`: когда у одного из сообщений вложенный `photo`/`document` равен `null`, а у другого нет, `sameMedia` теперь корректно `false`.
  - Null-проверки `oldMessage`/`newMessage`, `reactions.results`, `msg.message`.
- **`AyuStateVariable.java`, `AyuState.java`, `AyuGhostUtils.java`**
  - Добавлен синхронизированный `AyuStateVariable.set(val, resetAfter)`, исправлен баг с `resetAfter == 0`, который раньше декрементился до `-1` и переводил флаг в вечный режим.
  - `AyuState.deletePermitted` синхронизирован, пустые списки удаляются из `LongSparseArray`.
  - Null-проверки `peer` в `AyuGhostUtils.getDialogId`.
- **`EasyWaiter.java`, `AyuEasyUtils.java`, `DummyFileLoadWaiter.java`, `DummyFileUploadWaiter.java`, `DummyMessageWaiter.java`**
  - `AyuEasyUtils`: устранена утечка observer'а `uploadWaiter` при `groupId != 0`; безопасный анбоксинг `Long groupId`; null-check `bigPhoto.location`; в `loadDocumentsSync` предварительная фильтрация `loadable`, чтобы не зависнуть на пустом/незагружаемом списке.
  - `DummyFileLoadWaiter`: защитная копия списка + синхронизация; исправлен критический баг с `name.contains("") == true` для фото и добавлен полноценный матчинг фото по `FileLoader.getAttachFileName(photoSize)`.
  - `DummyFileUploadWaiter`: защита от `null`/пустой строки в `process()`.
  - `DummyMessageWaiter`: синхронизация `alreadySent` и `sendingId` под `lock` с вызовом `unsubscribe()` строго вне лока (исключён lost wakeup и дедлок с UI-потоком); корректный `unsubscribe()` при `InterruptedException`.
  - `EasyWaiter`: идемпотентный `unsubscribe()` (`AtomicBoolean`), восстановление interrupt-флага, дедубликация `subscribe`/`unsubscribe` через `updateObservers(boolean add)`.
- **`AyuSyncController.java`, `AyuSyncWebSocketClient.java`, `AyuSyncState.java`**
  - `volatile` на полях `AyuSyncState`, синхронизированный жизненный цикл и безопасная публикация сокета в `AyuSyncWebSocketClient` (устранена утечка двойного WebSocket).
  - В `AyuSyncController`: `volatile instance`, `stateLock`, `ConcurrentHashMap` для `accounts`, таймауты OkHttp, захват локальной ссылки `localInstance` в лямбде `create()`, проверка `response.isSuccessful() && response.body() != null` в `getSelfForConnect()` (401/500 больше не парсятся как `NoMVP`), проверки `accountId != null` (фикс NPE при `userId == 0`), `dialog != null`, `ws != null`, валидация JSON-полей.

### 1.2 Модуль `com/exteragram/messenger/**`
- **`UpdaterUtils.java` & `TranslatorUtils.java`**
  - Исправлена вечная блокировка `checkingForUpdates` (сброс перенесён в `finally`, вход защищён синхронизацией).
  - Исправлен формат даты GitHub `published_at` на 24-часовой `"yyyy-MM-dd HH:mm:ss"` в `UTC` (`Locale.US`), убран `replaceAll` с regex, убрана мутация статического `uri`.
  - Исправлен `DownloadReceiver`: проверка `downloadId == id`, закрытие `Cursor` в `try/finally` с проверками `null` и `columnIndex >= 0`, сброс `id = 1L` и `updateDownloaded = false` также при `STATUS_FAILED`.
  - В `TranslatorUtils`: синхронизированный однократный запуск `translateQueue` (фикс `IllegalThreadStateException`), URL-кодирование `fromLang`.
  - Общий сетевой helper `TranslatorUtils.httpGetUtf8(String url)` с таймаутами (15s/15s), буферным чтением `char[4096]` вместо посимвольного `reader.read()` и обязательным `connection.disconnect()` в `finally`.
- **`ChatUtils.java` & `SystemUtils.java`**
  - Убран статический `useFallback` (передан параметром `allowFallback` — устранена гонка параллельных `searchById`), добавлены null-проверки `userId`/`callback`, предкомпилированные `Pattern` вместо `replaceAll` в цикле, безопасный `indexOf('@')`.
  - Убрана лишняя аллокация `SpannableStringBuilder` + `.toString()` в горячем `ChatUtils.getMessageContent()` (вызывается из `AyuFilter` на каждом сообщении).
  - В `SystemUtils.addFileToClipboard`: null-проверки `file`, `clipboard`, `callback`.
- **`CameraXController.java`** *(дополнительная находка)*
  - `FileOutputStream` переведён на `try-with-resources`, а `image.close()` перенесён в `finally` (устранена утечка файлового дескриптора и зависание пайплайна CameraX при исключении).

### 1.3 Ядро `org/telegram/**`
- **`FilePathDatabase.java`**: `dispatchQueue` стал `volatile`, устранена небезопасная публикация (`setPriority` вызывается на локальной переменной до присваивания полю).
- **`FileLoader.java`, `ConnectionsManager.java`, `SimBindController.java`** *(дополнительная находка)*: `Instance[]` переведены на `AtomicReferenceArray<T>` для корректной volatile-семантики элементов при DCL.
- **`AndroidUtilities.java`**: потоконебезопасный статический `SimpleDateFormat generatingVideoPathFormat` заменён на `ThreadLocal<SimpleDateFormat>` (совместимо со всеми Android API).
- **`FeedWidgetProvider.java`** *(дополнительная находка)*: `getSharedPreferences`, `edit()` и единственный `commit()` вынесены из цикла `onDeleted`.

---

## 2. Логическая дедубликация (без изменения публичных API)

1. **Видео / OpenGL:**
   - `TextureRenderer.java` + `WebmEncoder.java`: вынесен package-private `TextureRenderer.RoundRadiusDrawer` (также убрана покадровая аллокация `new RectF(...)` за счёт переиспользуемого поля).
   - `RoundVideoOverlayRenderer.java` + `RoundVideoTranscoder.java`: объединена компиляция GL-шейдеров через package-private `RoundVideoOverlayRenderer.createShader`, плюс исправлена утечка vertex-шейдера при ошибке компиляции fragment-шейдера.
2. **Виджеты:**
   - `ChatsWidgetProvider.java` + `ContactsWidgetProvider.java`: вынесен общий `ChatsWidgetProvider.deleteShortcutWidgets(Context, int[])`.
3. **Настройки exteraGram:**
   - `CanvasUtils.drawPreferenceDivider(Canvas, View)` объединил отрисовку разделителя в **7 ячейках**: `ChatListPreviewCell`, `DoubleTapCell`, `FabShapeCell`, `SolarIconsPreview`, `FoldersPreviewCell`, `AvatarCornersPreviewCell`, `CameraTypeSelector`.
   - `CanvasUtils.animateSelection(...)` объединил анимацию выбора в `FabShapeCell` и `StickerShapeCell` (плюс добавлена отмена предыдущего `ValueAnimator` при быстрых кликах).
4. **Утилиты ядра и сетевой слой:**
   - `OrientationHelper.roundOrientation` (`public static`) переиспользован в `CameraSession` (удалён дубликат).
   - `Emoji.EmojiSpan.expandFontMetrics` (package-private) переиспользован в `RichMessageLayout` (удалён дубликат).
   - `MediaController.updateAspectRatioFrameLayout` объединил два одинаковых `onVideoSizeChanged`.
   - `UserObject.buildRequirementToContact` объединил перегрузки `getRequirementToContact(User)` и `getRequirementToContact(UserFull)`.
   - `EasyWaiter.updateObservers(boolean)` объединил `subscribe()` / `unsubscribe()`.
   - `TranslatorUtils.httpGetUtf8(String)` объединил HTTP GET + UTF-8 чтение для `TranslatorUtils` и `UpdaterUtils`.

*Примечание по `SendMessagesHelper.applyMonoForumPeerId`*: все 4 `TLRPC.TL_messages_send*` класса наследуются напрямую от `TLObject` и не имеют общего базового класса с полями `flags` и `reply_to`. Искусственное объединение через рефлексию или обёртки ухудшило бы производительность и типобезопасность, поэтому 4 компактные перегрузки осознанно оставлены без изменений.

---

## 3. Верификация и риски
- Проверена синтаксическая целостность (баланс `{}`, `()`, `[]`, порядок `package`/`import`, отсутствие дублирующихся импортов, видимость всех кросс-файловых вызовов) по всем 49 изменённым файлам — **0 ошибок**.
- Поскольку в срезе отсутствуют `org/telegram/ui`, ресурсы `R.*`, Android SDK и Gradle, полная компиляция `javac`/Gradle не выполнялась; рекомендуется прогнать `./gradlew assembleDebug` в полном репозитории.
