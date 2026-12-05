package dev.nextgram.changemytheme;

import java.util.Locale;

final class HexColor {

    static Integer parse(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        }
        if (value.length() != 6 && value.length() != 8) {
            return null;
        }
        try {
            long parsed = Long.parseLong(value, 16);
            if (value.length() == 6) {
                parsed |= 0xFF000000L;
            }
            return (int) parsed;
        } catch (NumberFormatException error) {
            return null;
        }
    }

    static String format(int color) {
        int alpha = color >>> 24;
        if (alpha == 0xFF) {
            return String.format(Locale.US, "#%06X", color & 0xFFFFFF);
        }
        return String.format(Locale.US, "#%08X", color);
    }

    private HexColor() {
    }
}
