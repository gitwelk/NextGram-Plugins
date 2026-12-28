package dev.nextgram.changemytheme;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class Strings {

    private static boolean ru() {
        return "ru".equals(Locale.getDefault().getLanguage());
    }

    static String title() {
        return "Change My Theme";
    }

    static String subtitle() {
        return ru() ? "Палитра цветов, обои и размытие" : "Color picker, wallpaper and blur";
    }

    static String sectionPreset() {
        return ru() ? "Пресет" : "Preset";
    }

    static String sectionSurfaces() {
        return ru() ? "Поверхности" : "Surfaces";
    }

    static String sectionChat() {
        return ru() ? "Сообщения в чатах" : "Chat messages";
    }

    static String sectionChatDetails() {
        return ru() ? "Детали сообщений" : "Message details";
    }

    static String sectionControls() {
        return ru() ? "Элементы управления" : "Controls";
    }

    static String sectionWallpaper() {
        return ru() ? "Обои в чатах" : "Chat wallpaper";
    }

    static String preset() {
        return ru() ? "Цветовая схема" : "Color scheme";
    }

    static String presetLight() {
        return ru() ? "Светлая" : "Light";
    }

    static String presetDark() {
        return ru() ? "Тёмная" : "Dark";
    }

    static String presetAmoled() {
        return ru() ? "AMOLED" : "AMOLED";
    }

    static String presetMidnight() {
        return ru() ? "Полночь" : "Midnight";
    }

    static List<String> presets() {
        return Arrays.asList(presetLight(), presetDark(), presetAmoled(), presetMidnight());
    }

    static String presetLabel(int code) {
        if (code == ThemeConfig.PRESET_DARK) {
            return presetDark();
        }
        if (code == ThemeConfig.PRESET_AMOLED) {
            return presetAmoled();
        }
        if (code == ThemeConfig.PRESET_MIDNIGHT) {
            return presetMidnight();
        }
        return presetLight();
    }

    static int presetCode(String label) {
        if (presetDark().equals(label)) {
            return ThemeConfig.PRESET_DARK;
        }
        if (presetAmoled().equals(label)) {
            return ThemeConfig.PRESET_AMOLED;
        }
        if (presetMidnight().equals(label)) {
            return ThemeConfig.PRESET_MIDNIGHT;
        }
        return ThemeConfig.PRESET_LIGHT;
    }

    static String presetHint() {
        return ru()
                ? "Пресет заполняет все цвета. Любой цвет можно настроить в палитре или через hex."
                : "A preset fills every color. Every field can be edited with the color wheel or hex.";
    }

    static String resetColors() {
        return ru() ? "Сбросить цвета пресета" : "Reset colors to preset";
    }

    static String chooseWallpaper() {
        return ru() ? "Выбрать изображение" : "Choose image";
    }

    static String removeWallpaper() {
        return ru() ? "Удалить обои" : "Remove wallpaper";
    }

    static String enableWallpaper() {
        return ru() ? "Включить свои обои" : "Enable custom wallpaper";
    }

    static String wallpaperBlur() {
        return ru() ? "Размытие обоев" : "Wallpaper blur";
    }

    static String wallpaperHint() {
        return ru()
                ? "Размытие применяется только к обоям и не связано с Better Blur."
                : "Blur is applied to the wallpaper only and is independent of Better Blur.";
    }

    static String wallpaperMissing() {
        return ru() ? "Сначала выберите изображение" : "Choose an image first";
    }

    static String wallpaperApplied() {
        return ru() ? "Обои применены" : "Wallpaper applied";
    }

    static String wallpaperRemoved() {
        return ru() ? "Обои удалены" : "Wallpaper removed";
    }

    static String wallpaperCancelled() {
        return ru() ? "Выбор обоев отменён" : "Wallpaper selection cancelled";
    }

    static String wallpaperFailed() {
        return ru() ? "Не удалось применить обои" : "Could not apply the wallpaper";
    }

    static String colorsReset() {
        return ru() ? "Цвета сброшены к пресету" : "Colors reset to the preset";
    }

    static String invalidColor() {
        return ru()
                ? "Введите hex-цвет: #RRGGBB или #AARRGGBB"
                : "Enter a hex color: #RRGGBB or #AARRGGBB";
    }

    static String cancel() {
        return ru() ? "Отмена" : "Cancel";
    }

    static String save() {
        return ru() ? "Сохранить" : "Save";
    }

    static String brightness() {
        return ru() ? "Яркость" : "Brightness";
    }

    static String opacity() {
        return ru() ? "Непрозрачность" : "Opacity";
    }

    static String previewSampleText() {
        return ru() ? "Привет! Так выглядит текст" : "Hello! This is how text looks";
    }

    static String previewOutgoingText() {
        return ru() ? "Выглядит отлично!" : "Looks great!";
    }

    static String previewSecondaryText() {
        return ru() ? "Вторичный текст · 12:34" : "Secondary text · 12:34";
    }

    static String previewReplyAuthor() {
        return ru() ? "Алексей" : "Alex";
    }

    static String previewReplyText() {
        return ru() ? "Отличная идея!" : "Great idea!";
    }

    static String previewForwarded() {
        return ru() ? "Переслано от: Алексей" : "Forwarded from: Alex";
    }

    static String previewService() {
        return ru() ? "Сегодня" : "Today";
    }

    static String previewHeader() {
        return "NextGram";
    }

    static String previewHeaderSub() {
        return ru() ? "в сети" : "online";
    }

    static String previewButton() {
        return ru() ? "Кнопка" : "Button";
    }

    static String previewChats() {
        return ru() ? "Чаты" : "Chats";
    }

    static String previewDialogTitle() {
        return ru() ? "Диалог" : "Dialog";
    }

    static String previewDialogBody() {
        return ru() ? "Пример текста в диалоге" : "Sample dialog text";
    }

    static String previewLink() {
        return "https://nextgram.app";
    }

    static String previewDisabled() {
        return ru() ? "Неактивный элемент" : "Disabled item";
    }

    static String previewStatusDanger() {
        return ru() ? "Ошибка действия" : "Action error";
    }

    static String previewStatusWarning() {
        return ru() ? "Предупреждение" : "Warning message";
    }

    static String previewStatusSuccess() {
        return ru() ? "Изменения сохранены" : "Changes saved";
    }

    static String previewSelection() {
        return ru() ? "Выделенный текст" : "Selected text";
    }

    static String permissionRequired() {
        return ru()
                ? "Разрешите плагину доступ к ресурсам и медиа в настройках плагина"
                : "Grant the plugin resource and media permissions in the plugin manager";
    }

    static String label(String key) {
        switch (key) {
            case "window_background":
                return ru() ? "Фон приложения" : "Window background";
            case "window_background_gray":
                return ru() ? "Вторичный фон" : "Secondary background";
            case "action_bar_background":
                return ru() ? "Фон шапки" : "Header background";
            case "action_bar_text":
                return ru() ? "Текст и иконки шапки" : "Header text and icons";
            case "chat_background":
                return ru() ? "Фон чата" : "Chat background";
            case "bubble_in":
                return ru() ? "Входящее сообщение" : "Incoming bubble";
            case "bubble_out":
                return ru() ? "Исходящее сообщение" : "Outgoing bubble";
            case "bubble_text_in":
                return ru() ? "Текст входящего" : "Incoming text";
            case "bubble_text_out":
                return ru() ? "Текст исходящего" : "Outgoing text";
            case "chat_service":
                return ru() ? "Служебное сообщение" : "Service message";
            case "text_primary":
                return ru() ? "Основной текст" : "Primary text";
            case "text_secondary":
                return ru() ? "Вторичный текст" : "Secondary text";
            case "text_disabled":
                return ru() ? "Неактивный текст" : "Disabled text";
            case "accent":
                return ru() ? "Акцент" : "Accent";
            case "divider":
                return ru() ? "Разделители" : "Dividers";
            case "link":
                return ru() ? "Ссылки" : "Links";
            case "button_background":
                return ru() ? "Фон кнопки" : "Button background";
            case "button_text":
                return ru() ? "Текст кнопки" : "Button text";
            case "badge":
                return ru() ? "Значок непрочитанных" : "Unread badge";
            case "dialog_background":
                return ru() ? "Фон диалога" : "Dialog background";
            case "dialog_text":
                return ru() ? "Текст диалога" : "Dialog text";
            case "selection_background":
                return ru() ? "Выделение" : "Selection";
            case "danger":
                return ru() ? "Опасное действие" : "Danger";
            case "warning":
                return ru() ? "Предупреждение" : "Warning";
            case "success":
                return ru() ? "Успех" : "Success";
            case "time_in":
                return ru() ? "Время входящего" : "Incoming time";
            case "time_out":
                return ru() ? "Время исходящего" : "Outgoing time";
            case "selected_in":
                return ru() ? "Выделенное входящее" : "Selected incoming bubble";
            case "selected_out":
                return ru() ? "Выделенное исходящее" : "Selected outgoing bubble";
            case "reply_line_in":
                return ru() ? "Линия ответа входящего" : "Incoming reply line";
            case "reply_line_out":
                return ru() ? "Линия ответа исходящего" : "Outgoing reply line";
            case "reply_name_in":
                return ru() ? "Имя в ответе (входящее)" : "Incoming reply name";
            case "reply_name_out":
                return ru() ? "Имя в ответе (исходящее)" : "Outgoing reply name";
            case "forwarded_in":
                return ru() ? "Переслано от (входящее)" : "Incoming forwarded name";
            case "forwarded_out":
                return ru() ? "Переслано от (исходящее)" : "Outgoing forwarded name";
            default:
                return key;
        }
    }

    private Strings() {
    }
}
