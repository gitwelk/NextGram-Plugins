package dev.nextgram.uwu;

import java.util.Locale;

final class Strings {

    private Strings() {
    }

    private static boolean ru() {
        return "ru".equals(Locale.getDefault().getLanguage());
    }

    private static String text(String english, String russian) {
        return ru() ? russian : english;
    }

    static String title() {
        return "UwU Mode";
    }

    static String subtitle() {
        return text("Cute outgoing messages", "Милота для исходящих сообщений");
    }

    static String section() {
        return text("Cuteness", "Милота");
    }

    static String levelTitle() {
        return text("Cuteness level", "Уровень милоты");
    }

    static String currentLevel(int level) {
        int tier = tier(level);
        if (ru()) {
            return "Текущий уровень: " + tierName(tier).toLowerCase(Locale.ROOT)
                    + " (" + level + "%)";
        }
        return "Current level: " + tierName(tier) + " (" + level + "%)";
    }

    static String tierHint(int level) {
        switch (tier(level)) {
            case 1:
                return text(
                        "A light touch: a few cute words and a small symbol at the end.",
                        "Лёгкий штрих: немного милых слов и маленький символ в конце.");
            case 2:
                return text(
                        "Light: more cute words, a face and occasional r/l → w.",
                        "Слегка: больше милых слов, смайлик и иногда замена r/l на w.");
            case 3:
                return text(
                        "Medium: balanced UwU words, faces and light stuttering.",
                        "Средне: сбалансированные UwU-слова, смайлики и лёгкое заикание.");
            case 4:
                return text(
                        "Strong: sparkles, kaomoji, frequent distortion and stuttering.",
                        "Сильно: блёстки, каомодзи, частая замена букв и заикание.");
            default:
                return text(
                        "Maximum: full UwU mode with sparkles, emoticons and heavy distortion.",
                        "Максимум: полный UwU-режим с блёстками, эмотиконами и сильным искажением.");
        }
    }

    private static int tier(int level) {
        if (level <= 20) {
            return 1;
        }
        if (level <= 40) {
            return 2;
        }
        if (level <= 60) {
            return 3;
        }
        if (level <= 80) {
            return 4;
        }
        return 5;
    }

    private static String tierName(int tier) {
        switch (tier) {
            case 1:
                return text("Subtle", "Мягко");
            case 2:
                return text("Light", "Слегка");
            case 3:
                return text("Medium", "Средне");
            case 4:
                return text("Strong", "Сильно");
            default:
                return text("Maximum", "Максимум");
        }
    }

    static String permissionHint() {
        return text(
                "Grant the messages.send permission to transform outgoing messages.",
                "Выдайте разрешение messages.send, чтобы преобразовывать исходящие сообщения.");
    }

    static String previewButton() {
        return text("Preview", "Показать пример");
    }

    static String previewSample() {
        return text(
                "Hello! How are you? I love this cute cat, thank you!",
                "Привет! Как дела? Я люблю этого милого котика, спасибо!");
    }

    static String resetButton() {
        return text("Reset", "Сбросить");
    }

    static String resetDone() {
        return text("Cuteness level reset to 50%", "Уровень милоты сброшен на 50%");
    }

    static String aboutSection() {
        return text("About", "О плагине");
    }

    static String howItWorks() {
        return text(
                "Only plain outgoing text is changed. Links, commands, mentions, code and secret chats stay untouched.",
                "Меняется только обычный исходящий текст. Ссылки, команды, упоминания, код и секретные чаты остаются без изменений.");
    }
}
