package dev.nextgram.frostmenu;

import java.util.Locale;

final class Strings {

    private static boolean ru() {
        return "ru".equals(Locale.getDefault().getLanguage());
    }

    static String title() {
        return "Frost Menu";
    }

    static String sectionPrimary() {
        return ru() ? "Верхний блок" : "Primary block";
    }

    static String sectionSecondary() {
        return ru() ? "Нижняя панель" : "Icon pill";
    }

    static String sectionAppearance() {
        return ru() ? "Оформление" : "Appearance";
    }

    static String action(dev.nextgram.plugin.v1.ui.menu.MessageMenuAction action) {
        if (ru()) {
            switch (action) {
                case REPLY:
                    return "Ответить";
                case COPY:
                    return "Копировать";
                case EDIT:
                    return "Изменить";
                case DELETE:
                    return "Удалить";
                case FORWARD:
                    return "Переслать";
                case PIN:
                    return "Закрепить";
                case UNPIN:
                    return "Открепить";
                case SELECT:
                    return "Выбрать";
                case SHARE:
                    return "Поделиться";
                case SAVE_TO_GALLERY:
                    return "Сохранить в галерею";
                case SAVE_TO_DOWNLOADS:
                    return "Сохранить в загрузки";
            }
        }
        switch (action) {
            case REPLY:
                return "Reply";
            case COPY:
                return "Copy";
            case EDIT:
                return "Edit";
            case DELETE:
                return "Delete";
            case FORWARD:
                return "Forward";
            case PIN:
                return "Pin";
            case UNPIN:
                return "Unpin";
            case SELECT:
                return "Select";
            case SHARE:
                return "Share";
            case SAVE_TO_GALLERY:
                return "Save to gallery";
            case SAVE_TO_DOWNLOADS:
                return "Save to downloads";
            default:
                return action.name();
        }
    }

    static String blurBackground() {
        return ru() ? "Размывать фон чата" : "Blur chat background";
    }

    static String blurStrength() {
        return ru() ? "Сила размытия фона" : "Background blur strength";
    }

    static String blurHint() {
        return ru()
                ? "Ползунок меняет размытие чата за меню и не влияет на стекло панелей."
                : "The slider adjusts the chat behind the menu without changing the glass panels.";
    }

    static String reactions() {
        return ru() ? "Показывать реакции" : "Show reactions";
    }

    static String reactionsHint() {
        return ru()
                ? "Панель реакций остаётся над меню, как в Telegram."
                : "The reactions bar stays above the menu, like in Telegram.";
    }

    static String info() {
        return ru()
                ? "Действия, которых нет для выбранного сообщения, скрываются автоматически."
                : "Actions that are unavailable for the message are hidden automatically.";
    }

    static String reset() {
        return ru() ? "Сбросить настройки" : "Reset settings";
    }

    static String resetDone() {
        return ru() ? "Настройки Frost Menu сброшены" : "Frost Menu settings reset";
    }

    static String key(String prefix, dev.nextgram.plugin.v1.ui.menu.MessageMenuAction action) {
        return prefix + action.name().toLowerCase();
    }

    private Strings() {
    }
}
