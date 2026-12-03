package dev.nextgram.md3;

import dev.nextgram.plugin.v1.host.AppearancePalette;

final class Md3Palette {

    static final int SCHEME_LIGHT = 0;
    static final int SCHEME_DARK = 1;
    static final int SCHEME_AMOLED = 2;

    static final int ACCENT_PURPLE = 0;
    static final int ACCENT_BLUE = 1;
    static final int ACCENT_GREEN = 2;
    static final int ACCENT_ORANGE = 3;

    private static final Accent[] ACCENTS = {
            new Accent(
                    0xFF6750A4, 0xFFFFFFFF, 0xFFEADDFF, 0xFF21005D,
                    0xFFD0BCFF, 0xFF381E72, 0xFF4F378B, 0xFFEADDFF),
            new Accent(
                    0xFF0061A4, 0xFFFFFFFF, 0xFFD1E4FF, 0xFF001D36,
                    0xFF9ECAFF, 0xFF001D36, 0xFF00497D, 0xFFD1E4FF),
            new Accent(
                    0xFF386A20, 0xFFFFFFFF, 0xFFB8F397, 0xFF042100,
                    0xFF9CD67D, 0xFF042100, 0xFF205107, 0xFFB8F397),
            new Accent(
                    0xFF8B5000, 0xFFFFFFFF, 0xFFFFDCC0, 0xFF2D1600,
                    0xFFFFB870, 0xFF2D1600, 0xFF6D3A00, 0xFFFFDCC0)
    };

    static AppearancePalette build(int scheme, int accent) {
        Accent colors = ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, accent))];
        boolean dark = scheme == SCHEME_DARK || scheme == SCHEME_AMOLED;
        int surface;
        int surfaceLow;
        int surfaceContainer;
        int surfaceHigh;
        int onSurface;
        int onSurfaceVariant;
        int outline;
        int outlineVariant;
        int secondaryContainer;
        int onSecondaryContainer;
        int error;
        int warning;
        int success;
        if (scheme == SCHEME_LIGHT) {
            surface = 0xFFFEF7FF;
            surfaceLow = 0xFFF7F2FA;
            surfaceContainer = 0xFFF3EDF7;
            surfaceHigh = 0xFFECE6F0;
            onSurface = 0xFF1D1B20;
            onSurfaceVariant = 0xFF49454F;
            outline = 0xFF79747E;
            outlineVariant = 0xFFCAC4D0;
            secondaryContainer = 0xFFE8DEF8;
            onSecondaryContainer = 0xFF1D192B;
            error = 0xFFB3261E;
            warning = 0xFF7D5260;
            success = 0xFF386A20;
        } else if (scheme == SCHEME_AMOLED) {
            surface = 0xFF000000;
            surfaceLow = 0xFF0A0A0A;
            surfaceContainer = 0xFF121212;
            surfaceHigh = 0xFF1C1C1C;
            onSurface = 0xFFE6E0E9;
            onSurfaceVariant = 0xFFCAC4D0;
            outline = 0xFF938F99;
            outlineVariant = 0xFF49454F;
            secondaryContainer = 0xFF4A4458;
            onSecondaryContainer = 0xFFE8DEF8;
            error = 0xFFF2B8B5;
            warning = 0xFFEFB8C8;
            success = 0xFF9CD67D;
        } else {
            surface = 0xFF141218;
            surfaceLow = 0xFF1D1B20;
            surfaceContainer = 0xFF211F26;
            surfaceHigh = 0xFF2B2930;
            onSurface = 0xFFE6E0E9;
            onSurfaceVariant = 0xFFCAC4D0;
            outline = 0xFF938F99;
            outlineVariant = 0xFF49454F;
            secondaryContainer = 0xFF4A4458;
            onSecondaryContainer = 0xFFE8DEF8;
            error = 0xFFF2B8B5;
            warning = 0xFFEFB8C8;
            success = 0xFF9CD67D;
        }
        int primary = dark ? colors.darkPrimary : colors.lightPrimary;
        int onPrimary = dark ? colors.darkOnPrimary : colors.lightOnPrimary;
        int primaryContainer = dark ? colors.darkPrimaryContainer : colors.lightPrimaryContainer;
        int onPrimaryContainer = dark ? colors.darkOnPrimaryContainer : colors.lightOnPrimaryContainer;
        return AppearancePalette
                .builder(dark
                        ? (scheme == SCHEME_AMOLED ? AppearancePalette.Base.AMOLED : AppearancePalette.Base.DARK)
                        : AppearancePalette.Base.LIGHT)
                .color(AppearancePalette.WINDOW_BACKGROUND, surface)
                .color(AppearancePalette.WINDOW_BACKGROUND_GRAY, surfaceLow)
                .color(AppearancePalette.ACTION_BAR_BACKGROUND, surface)
                .color(AppearancePalette.ACTION_BAR_TEXT, onSurface)
                .color(AppearancePalette.CHAT_BACKGROUND, surfaceLow)
                .color(AppearancePalette.CHAT_BUBBLE_IN, surfaceHigh)
                .color(AppearancePalette.CHAT_BUBBLE_OUT, primaryContainer)
                .color(AppearancePalette.CHAT_BUBBLE_TEXT_IN, onSurface)
                .color(AppearancePalette.CHAT_BUBBLE_TEXT_OUT, onPrimaryContainer)
                .color(AppearancePalette.CHAT_SERVICE, surfaceContainer)
                .color(AppearancePalette.TEXT_PRIMARY, onSurface)
                .color(AppearancePalette.TEXT_SECONDARY, onSurfaceVariant)
                .color(AppearancePalette.TEXT_DISABLED, outline)
                .color(AppearancePalette.ACCENT, primary)
                .color(AppearancePalette.DIVIDER, outlineVariant)
                .color(AppearancePalette.LINK, primary)
                .color(AppearancePalette.BUTTON_BACKGROUND, primary)
                .color(AppearancePalette.BUTTON_TEXT, onPrimary)
                .color(AppearancePalette.BADGE, error)
                .color(AppearancePalette.DIALOG_BACKGROUND, surfaceHigh)
                .color(AppearancePalette.DIALOG_TEXT, onSurface)
                .color(AppearancePalette.NOTIFICATION_BACKGROUND, surfaceHigh)
                .color(AppearancePalette.SELECTION_BACKGROUND, secondaryContainer)
                .color(AppearancePalette.DANGER, error)
                .color(AppearancePalette.WARNING, warning)
                .color(AppearancePalette.SUCCESS, success)
                .build();
    }

    private static final class Accent {

        final int lightPrimary;
        final int lightOnPrimary;
        final int lightPrimaryContainer;
        final int lightOnPrimaryContainer;
        final int darkPrimary;
        final int darkOnPrimary;
        final int darkPrimaryContainer;
        final int darkOnPrimaryContainer;

        Accent(
                int lightPrimary,
                int lightOnPrimary,
                int lightPrimaryContainer,
                int lightOnPrimaryContainer,
                int darkPrimary,
                int darkOnPrimary,
                int darkPrimaryContainer,
                int darkOnPrimaryContainer
        ) {
            this.lightPrimary = lightPrimary;
            this.lightOnPrimary = lightOnPrimary;
            this.lightPrimaryContainer = lightPrimaryContainer;
            this.lightOnPrimaryContainer = lightOnPrimaryContainer;
            this.darkPrimary = darkPrimary;
            this.darkOnPrimary = darkOnPrimary;
            this.darkPrimaryContainer = darkPrimaryContainer;
            this.darkOnPrimaryContainer = darkOnPrimaryContainer;
        }
    }

    private Md3Palette() {
    }
}
