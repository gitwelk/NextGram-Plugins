# Material Tools

NextGram Android 13.4.4+ • Java plugin • SDK 1 • GPL-3.0-or-later

Material Tools is the new name of Expressive Nav. The ID stays `local.expressivenav` so existing installations can update with the same signing key.

## Использование

1. Отключите другие плагины нижней панели. Установите пакет, включите оформление, настройки и замену экранов. Перезапустите NextGram.
2. Откройте Material Tools. Нажимайте на вкладки прямо в примере. Нажимайте на сообщения, чтобы выбрать форму. Кнопка применения сохраняет её для всех чатов после полного перезапуска приложения. Цвета примера зависят от системной темы.
3. Если NextGram показывает Новости, включите «Новости в конце». Иначе отметьте, есть ли в клиенте Звонки. SDK передаёт позиции без названий. Штатные счётчики, аватар и контекстные меню в новой панели не отображаются.
4. Для галочки включите «Прочитать всё», разрешите доступ к списку чатов, действиям Telegram и внутреннему API, включая общий переключатель внутреннего API. Перезапустите клиент после выдачи разрешений. Галочка появляется справа над списком. Подтверждение затронет все непрочитанные диалоги текущего аккаунта, включая архив и секретные чаты. Могут быть отправлены уведомления о прочтении. Отменить отправку нельзя.
5. Отключение возвращает обычную панель после перезапуска. Радиус сообщений останется в настройках клиента. Для возврата выберите предыдущую форму или настройте скругление в самом NextGram (по умолчанию 17 dp).

## Review notes

- `ui.appearance`, `ui.settings`, `ui.screens` control the main bar and inline interactive preview. Only MAIN_NAVIGATION is replaced. The preview uses a link-enabled text row with spans, with no additional window. The two example messages cycle through 0, 5, 11 and 17 dp. Apply writes only the host's global mainconfig/bubbleRadius preference. This host-specific behavior may change.
- `ui.chatlist` supplies the optional CHAT_LIST_HEADER action. It defaults to off. The action requires `telegram.actions`, `internal.access`, a successful InternalHost lookup and explicit confirmation. The plugin does not enumerate conversations. After confirmation it checks the account and grants again and directly invokes the host-specific MessagesStorage.getInstance(account).readAllDialogs(-1). This is outside the stable SDK. The public list API caps results at 100 and markAsRead only flushes pending reads at the tested revision. Obfuscated or incompatible builds can disable the shortcut. No network endpoints, background services or scheduled jobs.
- The Java package runs in the host process. Review before granting internal access. The local development build is for testing only.

## Build

From a gitwelk/NextGram checkout at 07dd998 with JDK 17, Android platform 36 and build tools installed, set ANDROID_HOME and run

    ./gradlew :nextgram-plugin-sdk:compileJava :nextgram-plugin-sdk-android:assembleDebug
    bash /path/to/local.expressivenav/build.sh "$PWD" "$PWD/material-tools.ngp"

The wrapper checks the upstream bulk-read signatures and adds compile-only declarations and the internal SDK to a temporary copy of the SDK. No host classes are packaged. Set the official builder's NGP_KEYSTORE, NGP_KEY_ALIAS, NGP_STORE_PASS and NGP_KEY_PASS for your own release. Never publish the builder's default development key.
Авторская реализация на Android Canvas. Использованы Google Material Symbols Rounded (chat, group, settings, call, newspaper, person) и контуры Material Shapes (Cookie 7, 9, 12 и Sunny) по формулам Material Components с AndroidX graphics-shapes 1.1.0. Иконки преобразованы в команды Path, контуры масштабируются и поворачиваются. Лицензия Apache 2.0 в assets/Apache-2.0.txt.

https://github.com/google/material-design-icons
https://github.com/material-components/material-components-android
