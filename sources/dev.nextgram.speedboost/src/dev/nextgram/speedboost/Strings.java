package dev.nextgram.speedboost;

import java.util.Locale;

final class Strings {

    private Strings() {
    }

    private static boolean ru() {
        return "ru".equalsIgnoreCase(Locale.getDefault().getLanguage());
    }

    static String title() {
        return "Speed Boost";
    }

    static String subtitle() {
        return ru()
                ? "Ускорение скачивания и отправки файлов"
                : "Download and upload speed boost";
    }

    static String downloadSection() {
        return ru() ? "Скачивание" : "Download";
    }

    static String downloadBoost() {
        return ru() ? "Ускорить скачивание" : "Boost downloads";
    }

    static String downloadBoostHint() {
        return ru()
                ? "Увеличивает число соединений, размер чанков и буфер загрузки"
                : "Increases connections, chunk size and download buffer";
    }

    static String downloadLevelHint() {
        return ru()
                ? "1 — умеренно, 4 — максимум (как в Premium)"
                : "1 — mild, 4 — maximum (Premium-like)";
    }

    static String downloadInfo() {
        return ru()
                ? "Уровни 1–4: соединения 4→8, чанк 256→512 КБ, буфер 4→16 МБ, параллельных загрузок 2→4."
                : "Levels 1–4: connections 4→8, chunk 256→512 KB, buffer 4→16 MB, active queue 2→4.";
    }

    static String uploadSection() {
        return ru() ? "Отправка" : "Upload";
    }

    static String uploadBoost() {
        return ru() ? "Ускорить отправку" : "Boost uploads";
    }

    static String uploadBoostHint() {
        return ru()
                ? "Увеличивает число соединений и параллельных частей при отправке"
                : "Increases connections and parallel parts when uploading";
    }

    static String uploadLevelHint() {
        return ru()
                ? "1 — умеренно, 4 — максимум (как в Premium)"
                : "1 — mild, 4 — maximum (Premium-like)";
    }

    static String uploadInfo() {
        return ru()
                ? "Уровни 1–4: соединения 4→8, буфер 10→24 МБ, одновременных отправок 1→3. При FLOOD_WAIT буфер снижается автоматически."
                : "Levels 1–4: connections 4→8, buffer 10→24 MB, concurrent uploads 1→3. Automatically backs off on FLOOD_WAIT.";
    }

    static String levelTitle() {
        return ru() ? "Уровень ускорения" : "Boost level";
    }

    static String resetSection() {
        return ru() ? "Сброс" : "Reset";
    }

    static String reset() {
        return ru() ? "Сбросить настройки" : "Reset settings";
    }

    static String resetDone() {
        return ru() ? "Настройки сброшены" : "Settings reset";
    }

    static String unavailable() {
        return ru()
                ? "Нет доступа к управлению скоростью. Включите разрешение transfer.speed и перезапустите NextGram."
                : "Transfer speed access is unavailable. Grant transfer.speed and restart NextGram.";
    }
}
