package dev.nextgram.customfont;

import java.util.Locale;

final class Strings {

    private static boolean ru() {
        return "ru".equals(Locale.getDefault().getLanguage());
    }

    static String title() {
        return ru() ? "Свой шрифт" : "Custom Font";
    }

    static String subtitle(String fontName) {
        if (fontName != null && !fontName.isEmpty()) {
            return fontName;
        }
        return ru() ? "Системный шрифт" : "System font";
    }

    static String sectionFont() {
        return ru() ? "Шрифт" : "Font";
    }

    static String current() {
        return ru() ? "Текущий шрифт" : "Current font";
    }

    static String systemFont() {
        return ru() ? "Системный" : "System";
    }

    static String unnamedFont() {
        return ru() ? "Свой шрифт" : "Custom font";
    }

    static String chooseFont() {
        return ru() ? "Выбрать файл шрифта" : "Choose font file";
    }

    static String resetFont() {
        return ru() ? "Вернуть системный шрифт" : "Reset to system font";
    }

    static String hint() {
        return ru()
                ? "Поддерживаются TTF, OTF и TTC до 8 МБ. Жирный и курсивный варианты создаются из выбранного файла."
                : "TTF, OTF and TTC up to 8 MB. Bold and italic are synthesized from the selected file.";
    }

    static String fontApplied() {
        return ru() ? "Шрифт применён" : "Font applied";
    }

    static String fontReset() {
        return ru() ? "Системный шрифт восстановлен" : "System font restored";
    }

    static String fontCancelled() {
        return ru() ? "Выбор шрифта отменён" : "Font selection cancelled";
    }

    static String fontFailed() {
        return ru() ? "Не удалось применить шрифт" : "Could not apply the font";
    }

    static String unsupportedFont() {
        return ru()
                ? "Выберите файл TTF, OTF или TTC до 8 МБ"
                : "Choose a TTF, OTF or TTC file up to 8 MB";
    }

    static String permissionRequired() {
        return ru()
                ? "Разрешите плагину доступ к ресурсам и медиа в настройках плагина"
                : "Grant the plugin resource and media permissions in the plugin manager";
    }

    private Strings() {
    }
}
