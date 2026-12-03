package dev.nextgram.betterblur;

import java.util.Locale;

final class Strings {

    private static boolean ru() {
        return "ru".equals(Locale.getDefault().getLanguage());
    }

    static String title() {
        return "Better Blur";
    }

    static String subtitle(int strength) {
        return ru() ? "Размытие " + format(strength) : "Blur " + format(strength);
    }

    static String section() {
        return ru() ? "Размытие" : "Blur";
    }

    static String strength() {
        return ru() ? "Сила размытия" : "Blur strength";
    }

    static String hint() {
        return ru()
                ? "Значение применяется сразу, но панели обновятся после перезапуска NextGram."
                : "The value applies immediately, but panels refresh after NextGram restarts.";
    }

    static String reset() {
        return ru() ? "Сбросить" : "Reset";
    }

    static String applied(int strength) {
        return ru() ? "Сила размытия: " + format(strength) : "Blur strength: " + format(strength);
    }

    static String format(int strength) {
        return strength + "%";
    }

    private Strings() {
    }
}
