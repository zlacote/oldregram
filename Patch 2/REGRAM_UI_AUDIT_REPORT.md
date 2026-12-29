# Regram (`telegram-13.4`) — Patch 2: UI Core (screens, cells, ActionBar)

- **Базовый срез:** `regram-telegram-13.4-ui-screens-cells.zip` (коммит `d801729ed8cc31d04f94bfd67f765e567d08e896`, 428 Java-файлов)
- **Изменено файлов:** 31 (все публичные API и сигнатуры сохранены; сторонние классы вне среза не выдумывались)
- **Дифф:** `+340 / -441` строк
- **Артефакты в папке `Regram/Patch 2`:**
  1. `regram-telegram-13.4-ui-screens-cells-optimized.zip` — полный обновлённый UI-срез + патч и отчёт внутри
  2. `regram-telegram-13.4-ui-fixes-and-dedup.patch` — чистый unified diff (`git apply` / `patch -p1`)
  3. `REGRAM_UI_AUDIT_REPORT.md` — этот отчёт

---

## 1. Реальные баги, NPE и утечки ресурсов

1. **`org/telegram/ui/Cells/ThemeCell.java`**
   - **Баг сравнения типов (`String.equals(int)`):** `key.equals(Theme.key_actionBarDefault)` всегда возвращал `false` (так как `Theme.key_actionBarDefault` — это `int`, а `key` — `String`), из-за чего цвет превью для пользовательских `.attheme`-файлов никогда не парсился. Исправлено на `ThemeColors.stringKeyToInt(key) == Theme.key_actionBarDefault`.
   - `FileInputStream` переведён на `try-with-resources`, кодировка `"UTF-8"` заменена на `StandardCharsets.UTF_8`.
2. **`org/telegram/ui/AvatarSpan.java` & `org/telegram/ui/ImageReceiverSpan.java`**
   - **NPE при отсоединении (`setParent(null)`):** при `this.parent != null && this.parent.isAttachedToWindow()` условие `!parent.isAttachedToWindow()` вызывало `NullPointerException`, когда в `setParent` передавался `null`. Исправлено на безопасную проверку с одновременной дедубликацией в общий `AvatarSpan.updateParent(...)`.
3. **`org/telegram/ui/Cells/DialogCell.java`**
   - **Бесконечное дублирование spoiler-entity в хуке AyuGram:** `AyuUtils.blurify(message)` вызывался при каждом `DialogCell.update()`, каждый раз добавляя ещё один `TL_messageEntitySpoiler` в `message.messageOwner.entities`. Добавлена проверка `hasFullSpoiler(message)`.
4. **`org/telegram/ui/ChatActivity.java`**
   - **Утечка `InputStream` / `FileOutputStream` + лишний I/O:** в копировании медиа по `photoInfo.uri` потоки теперь закрываются через `try-with-resources`, добавлен `if (in == null) continue;`, убран `fos.flush()` на каждом 8 КБ блоке.
   - **AyuGram-хук фильтрации альбомов:** если `group.findPrimaryMessageObject()` возвращает `null`, добавлен fallback на `msg`, чтобы не пропускать фильтрацию.
5. **`org/telegram/ui/ActionBar/Theme.java`**
   - **Утечка `FileOutputStream`:** поток записи превью темы (`cacheFile`) ранее вообще не закрывался — переведён на `try-with-resources`.
6. **`org/telegram/ui/ThemePreviewActivity.java`**
   - **Утечка `FileOutputStream` + потенциальный NPE:** поток записи выбранного фото-фона вообще не закрывался и не проверялся `bitmap != null` — добавлена проверка, `try-with-resources` и `FileLog.e(e)`.
7. **`org/telegram/ui/NotificationsSoundActivity.java`**
   - **Утечка `Cursor` в двух методах (`loadTones`, `findRingtonePathByName`):** `RingtoneManager.getCursor()` никогда не закрывался и не проверялся на `null`. Обёрнут в `try-with-resources` + безопасные сравнения строк (`"NoSound".equals(uri)`).
8. **`org/telegram/ui/PhotoViewer.java`**
   - В `saveCoverFrameAndFinish` и генерации миниатюры `FileOutputStream` переведён на `try-with-resources`, а `thumb.recycle()` / `dst.recycle()` гарантированы в `finally`.
9. **`org/telegram/ui/ProfileActivity.java`**
   - При упаковке логов в ZIP в `finally` ошибка `origin.close()` могла пропустить `out.close()` (утечка и битый архив). Переведено на вложенный `try-with-resources` с `out.closeEntry()` и `FileLog.e(e)`.
10. **`org/telegram/ui/PeerColorActivity.java`**
    - Добавлен `.mutate()` перед `lockDrawable.setColorFilter(...)` на `R.drawable.msg_mini_lock3`, чтобы не мутировать общий `ConstantState` ресурса по всему приложению.

---

## 2. Оптимизации на hot path

1. **`org/telegram/ui/SelectAnimatedEmojiDialog.java`**
   - В двух `dispatchDraw(...)` убрано покадровое создание `new PorterDuffColorFilter(...)` — фильтр пересоздаётся только при фактическом изменении смешанного цвета.
2. **`org/telegram/ui/Cells/ChatMessageCell.java` & `org/telegram/ui/PinchToZoomHelper.java`**
   - Иммутабельный `ColorMatrixColorFilter` (`fancyBlurFilter`) вынесен в единый статический синглтон `ChatMessageCell.getSharedFancyBlurFilter()` вместо создания отдельной копии на каждую ячейку сообщения и `PinchToZoomHelper`.
3. **`org/telegram/ui/AccountFrozenAlert.java`**
   - Предкомпилирован `static final Pattern APPEAL_URL_PATTERN` + добавлена null-проверка `appealUrl`.
4. **`org/telegram/ui/LaunchActivity.java`**
   - Повторяющийся блок проверки `exportUri` вынесен в `isExportChatUri(...)` с кэшированием скомпилированных `Pattern` (ограничение до 64 записей) вместо `Pattern.compile` на каждый URI в цикле при мульти-шаринге.

---

## 3. Логическая дедубликация (без изменения публичных API)

1. **`DialogsActivity.java` + `MainTabsActivity.java`**: идентичный 45-строчный `accountView(int, boolean)` объединён через package-private `DialogsActivity.createAccountView(...)`.
2. **`BubbleActivity.java` + `ExternalActionActivity.java`**: идентичные `onPasscodePause()` / `onPasscodeResume()` / отмена `lockRunnable` объединены через package-private `BubbleActivity.PasscodeLockController`.
3. **`AvatarSpan.java` + `ImageReceiverSpan.java`**: `setParent(View)` объединён через `AvatarSpan.updateParent(...)` (одновременно с фиксом NPE).
4. **`ChatMessageCell.java` + `PinchToZoomHelper.java`**: `getFancyBlurFilter()` объединён через `ChatMessageCell.getSharedFancyBlurFilter()`.
5. **`TwoStepVerificationActivity.java` + `TwoStepVerificationSetupActivity.java`**: `getNewSrpPassword()` объединён через `TwoStepVerificationActivity.createSrpPassword(...)` (+ null-check).
6. **`PassportActivity.java` + `TwoStepVerificationSetupActivity.java`**: `showAlertWithText(...)` объединён через `PassportActivity.showSimpleAlert(...)`.
7. **`ChatEditActivity.java` + `ProfileActivity.java`**: `getFormatterTON()` объединён через `ChatEditActivity.createTonFormatter()`.
8. **`ChatActivity.java` + `MessageSendPreview.java`**: `getValidGroupedMessage(...)` объединён через `ChatActivity.getValidGroupedMessage(map, message)` (+ null-check).
9. **`Cells/TopicExceptionCell.java` + `Cells/TopicSearchCell.java`**: `updateColors()` и окраска general-иконки объединены через `TopicExceptionCell.updateGeneralTopicIconColor(...)`.
10. **`FilterCreateActivity.java` + `FilterChatlistActivity.java`**: `qrcode()` объединён через `FilterCreateActivity.showInviteQrCode(...)`.
11. **`ReportBottomSheet.java`**: 3 одинаковые перегрузки `setReportChooseOption(...)` сведены к единому `bindReportOption(...)`.
12. **`ChangeUsernameActivity.java`**: удалён неиспользуемый мёртвый приватный класс `LinkMovementMethodMy` (дубликат класса из `ThemeSetUrlActivity`).

---

## 4. Верификация и риски
- По всем 31 изменённым файлам пройдена статическая проверка: 0 ошибок баланса скобок, 0 незакрытых/сломанных строковых и символьных литералов, 0 дублирующихся импортов, 21/21 кросс-файловых вызовов и областей видимости подтверждены.
- Полная компиляция Gradle не выполнялась из-за отсутствия `Components`/`Stories`/`Stars`/ресурсов в срезе — рекомендуется прогнать `./gradlew assembleDebug` после применения патча.
