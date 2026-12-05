package dev.nextgram.hidemynumber;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import dev.nextgram.plugin.v1.host.AppearanceHost;

final class Strings {

    private static boolean ru() {
        return "ru".equals(Locale.getDefault().getLanguage());
    }

    static String title() {
        return "Hide My Number";
    }

    static String state(boolean enabled) {
        if (enabled) {
            return ru() ? "Вкл" : "On";
        }
        return ru() ? "Выкл" : "Off";
    }

    static String section() {
        return ru() ? "Приватность" : "Privacy";
    }

    static String enabled() {
        return ru() ? "Включить" : "Enable";
    }

    static String effect() {
        return ru() ? "Эффект" : "Effect";
    }

    static String scope(int effectCode) {
        if (effectCode == AppearanceHost.PHONE_DISPLAY_REPLACE) {
            return ru() ? "Где заменять" : "Where to replace";
        }
        return ru() ? "Где скрывать" : "Where to hide";
    }

    static String replacement() {
        return ru() ? "Номер для показа" : "Number to show";
    }

    static String effectReplace() {
        return ru() ? "Заменить номер" : "Replace number";
    }

    static String effectBlur() {
        return ru() ? "Сильное размытие" : "Strong blur";
    }

    static String effectSpoiler() {
        return ru() ? "Спойлер" : "Spoiler";
    }

    static String effectHide() {
        return ru() ? "Скрыть строку" : "Hide phone row";
    }

    static String scopeOwn() {
        return ru() ? "Мой номер" : "My number";
    }

    static String scopeOthers() {
        return ru() ? "Другие профили" : "Other profiles";
    }

    static String scopeAll() {
        return ru() ? "Везде" : "Everywhere";
    }

    static String hint() {
        return ru()
                ? "Настоящий номер не меняется. Маскируется только отображение в профиле и настройках. Сильное размытие делает номер нечитаемым, спойлер прячет его до нажатия."
                : "The real number is not changed. Only the profile and settings display is masked. Strong blur makes the number unreadable; spoiler hides it until tapped.";
    }

    static String reset() {
        return ru() ? "Сбросить" : "Reset";
    }

    static String resetDone() {
        return ru() ? "Настройки Hide My Number сброшены" : "Hide My Number settings reset";
    }

    static List<String> effects() {
        return Arrays.asList(effectReplace(), effectBlur(), effectSpoiler(), effectHide());
    }

    static List<String> scopes() {
        return Arrays.asList(scopeOwn(), scopeOthers(), scopeAll());
    }

    static String effectLabel(int code) {
        if (code == AppearanceHost.PHONE_DISPLAY_REPLACE) {
            return effectReplace();
        }
        if (code == AppearanceHost.PHONE_DISPLAY_SPOILER) {
            return effectSpoiler();
        }
        if (code == AppearanceHost.PHONE_DISPLAY_HIDE) {
            return effectHide();
        }
        return effectBlur();
    }

    static String scopeLabel(int code) {
        if (code == AppearanceHost.PHONE_SCOPE_OTHERS) {
            return scopeOthers();
        }
        if (code == AppearanceHost.PHONE_SCOPE_ALL) {
            return scopeAll();
        }
        return scopeOwn();
    }

    static int effectCode(String label) {
        if (effectReplace().equals(label)) {
            return AppearanceHost.PHONE_DISPLAY_REPLACE;
        }
        if (effectSpoiler().equals(label)) {
            return AppearanceHost.PHONE_DISPLAY_SPOILER;
        }
        if (effectHide().equals(label)) {
            return AppearanceHost.PHONE_DISPLAY_HIDE;
        }
        return AppearanceHost.PHONE_DISPLAY_BLUR;
    }

    static int scopeCode(String label) {
        if (scopeOthers().equals(label)) {
            return AppearanceHost.PHONE_SCOPE_OTHERS;
        }
        if (scopeAll().equals(label)) {
            return AppearanceHost.PHONE_SCOPE_ALL;
        }
        return AppearanceHost.PHONE_SCOPE_OWN;
    }

    private Strings() {
    }
}
