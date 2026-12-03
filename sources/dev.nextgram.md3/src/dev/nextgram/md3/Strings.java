package dev.nextgram.md3;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import dev.nextgram.plugin.v1.host.AppearanceHost;

final class Strings {

    private static boolean ru() {
        return "ru".equals(Locale.getDefault().getLanguage());
    }

    static String title() {
        return "Material Design 3";
    }

    static String subtitle() {
        return ru() ? "Палитра и формы аватарок" : "Palette and avatar shapes";
    }

    static String sectionAppearance() {
        return ru() ? "Оформление" : "Appearance";
    }

    static String enabled() {
        return ru() ? "Включить MD3" : "Enable MD3";
    }

    static String scheme() {
        return ru() ? "Тема" : "Theme";
    }

    static String accent() {
        return ru() ? "Акцент" : "Accent";
    }

    static String avatarShape() {
        return ru() ? "Форма аватарок" : "Avatar shape";
    }

    static String hint() {
        return ru()
                ? "Палитра применяется сразу. Форма аватарок обновляется при следующей перерисовке."
                : "The palette applies immediately. Avatar shapes refresh on the next redraw.";
    }

    static String reset() {
        return ru() ? "Сбросить" : "Reset";
    }

    static String resetApplied() {
        return ru() ? "Настройки MD3 сброшены" : "MD3 settings reset";
    }

    static String schemeLight() {
        return ru() ? "Светлая" : "Light";
    }

    static String schemeDark() {
        return ru() ? "Тёмная" : "Dark";
    }

    static String schemeAmoled() {
        return ru() ? "AMOLED" : "AMOLED";
    }

    static String accentPurple() {
        return ru() ? "Фиолетовый" : "Purple";
    }

    static String accentBlue() {
        return ru() ? "Синий" : "Blue";
    }

    static String accentGreen() {
        return ru() ? "Зелёный" : "Green";
    }

    static String accentOrange() {
        return ru() ? "Оранжевый" : "Orange";
    }

    static String shapeCircle() {
        return ru() ? "Круг" : "Circle";
    }

    static String shapeSquircle() {
        return ru() ? "Сквиркл" : "Squircle";
    }

    static String shapeRounded() {
        return ru() ? "Скруглённый квадрат" : "Rounded square";
    }

    static String shapeSquare() {
        return ru() ? "Квадрат" : "Square";
    }

    static List<String> schemes() {
        return Arrays.asList(schemeLight(), schemeDark(), schemeAmoled());
    }

    static List<String> accents() {
        return Arrays.asList(accentPurple(), accentBlue(), accentGreen(), accentOrange());
    }

    static List<String> shapes() {
        return Arrays.asList(shapeCircle(), shapeSquircle(), shapeRounded(), shapeSquare());
    }

    static String schemeLabel(int code) {
        if (code == Md3Palette.SCHEME_DARK) {
            return schemeDark();
        }
        if (code == Md3Palette.SCHEME_AMOLED) {
            return schemeAmoled();
        }
        return schemeLight();
    }

    static String accentLabel(int code) {
        if (code == Md3Palette.ACCENT_BLUE) {
            return accentBlue();
        }
        if (code == Md3Palette.ACCENT_GREEN) {
            return accentGreen();
        }
        if (code == Md3Palette.ACCENT_ORANGE) {
            return accentOrange();
        }
        return accentPurple();
    }

    static String shapeLabel(int code) {
        if (code == AppearanceHost.AVATAR_SHAPE_CIRCLE) {
            return shapeCircle();
        }
        if (code == AppearanceHost.AVATAR_SHAPE_ROUNDED) {
            return shapeRounded();
        }
        if (code == AppearanceHost.AVATAR_SHAPE_SQUARE) {
            return shapeSquare();
        }
        return shapeSquircle();
    }

    static int schemeCode(String label) {
        if (schemeDark().equals(label)) {
            return Md3Palette.SCHEME_DARK;
        }
        if (schemeAmoled().equals(label)) {
            return Md3Palette.SCHEME_AMOLED;
        }
        return Md3Palette.SCHEME_LIGHT;
    }

    static int accentCode(String label) {
        if (accentBlue().equals(label)) {
            return Md3Palette.ACCENT_BLUE;
        }
        if (accentGreen().equals(label)) {
            return Md3Palette.ACCENT_GREEN;
        }
        if (accentOrange().equals(label)) {
            return Md3Palette.ACCENT_ORANGE;
        }
        return Md3Palette.ACCENT_PURPLE;
    }

    static int shapeCode(String label) {
        if (shapeCircle().equals(label)) {
            return AppearanceHost.AVATAR_SHAPE_CIRCLE;
        }
        if (shapeRounded().equals(label)) {
            return AppearanceHost.AVATAR_SHAPE_ROUNDED;
        }
        if (shapeSquare().equals(label)) {
            return AppearanceHost.AVATAR_SHAPE_SQUARE;
        }
        return AppearanceHost.AVATAR_SHAPE_SQUIRCLE;
    }

    private Strings() {
    }
}
