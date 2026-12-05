package dev.nextgram.changemytheme;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.host.AppearancePalette;
import dev.nextgram.plugin.v1.host.AppearanceTheme;

final class ThemeConfig {

    static final int PRESET_LIGHT = 0;
    static final int PRESET_DARK = 1;
    static final int PRESET_AMOLED = 2;
    static final int PRESET_MIDNIGHT = 3;
    static final int DEFAULT_PRESET = PRESET_MIDNIGHT;

    static final String KEY_PRESET = "preset";
    static final String KEY_PRESET_LABEL = "preset_label";
    static final String KEY_WALLPAPER_BLUR = "wallpaper_blur";
    static final String COLOR_PREFIX = "color_";

    static final int DEFAULT_WALLPAPER_BLUR = 25;

    static final List<Field> SURFACES = new ArrayList<>();
    static final List<Field> CHAT = new ArrayList<>();
    static final List<Field> DETAILS = new ArrayList<>();
    static final List<Field> CONTROLS = new ArrayList<>();
    static final List<Field> ALL = new ArrayList<>();

    static {
        add(SURFACES, Field.semantic("window_background", AppearancePalette.WINDOW_BACKGROUND));
        add(SURFACES, Field.semantic("window_background_gray", AppearancePalette.WINDOW_BACKGROUND_GRAY));
        add(SURFACES, Field.semantic("action_bar_background", AppearancePalette.ACTION_BAR_BACKGROUND));
        add(SURFACES, Field.semantic("action_bar_text", AppearancePalette.ACTION_BAR_TEXT));
        add(SURFACES, Field.semantic("divider", AppearancePalette.DIVIDER));
        add(SURFACES, Field.semantic("dialog_background", AppearancePalette.DIALOG_BACKGROUND));
        add(SURFACES, Field.semantic("dialog_text", AppearancePalette.DIALOG_TEXT));
        add(SURFACES, Field.semantic("selection_background", AppearancePalette.SELECTION_BACKGROUND));

        add(CHAT, Field.semantic("chat_background", AppearancePalette.CHAT_BACKGROUND));
        add(CHAT, Field.semantic("bubble_in", AppearancePalette.CHAT_BUBBLE_IN));
        add(CHAT, Field.semantic("bubble_out", AppearancePalette.CHAT_BUBBLE_OUT));
        add(CHAT, Field.semantic("bubble_text_in", AppearancePalette.CHAT_BUBBLE_TEXT_IN));
        add(CHAT, Field.semantic("bubble_text_out", AppearancePalette.CHAT_BUBBLE_TEXT_OUT));
        add(CHAT, Field.semantic("chat_service", AppearancePalette.CHAT_SERVICE));

        add(DETAILS, Field.raw("time_in", "chat_inTimeText", AppearancePalette.TEXT_SECONDARY));
        add(DETAILS, Field.raw("time_out", "chat_outTimeText", AppearancePalette.TEXT_SECONDARY));
        add(DETAILS, Field.rawBlend("selected_in", "chat_inBubbleSelected",
                AppearancePalette.CHAT_BUBBLE_IN, AppearancePalette.ACCENT, 0.18f));
        add(DETAILS, Field.rawBlend("selected_out", "chat_outBubbleSelected",
                AppearancePalette.CHAT_BUBBLE_OUT, AppearancePalette.ACCENT, 0.18f));
        add(DETAILS, Field.raw("reply_line_in", "chat_inReplyLine", AppearancePalette.ACCENT));
        add(DETAILS, Field.raw("reply_line_out", "chat_outReplyLine", AppearancePalette.ACCENT));
        add(DETAILS, Field.raw("reply_name_in", "chat_inReplyNameText", AppearancePalette.ACCENT));
        add(DETAILS, Field.raw("reply_name_out", "chat_outReplyNameText", AppearancePalette.ACCENT));
        add(DETAILS, Field.raw("forwarded_in", "chat_inForwardedNameText", AppearancePalette.ACCENT));
        add(DETAILS, Field.raw("forwarded_out", "chat_outForwardedNameText", AppearancePalette.ACCENT));

        add(CONTROLS, Field.semantic("text_primary", AppearancePalette.TEXT_PRIMARY));
        add(CONTROLS, Field.semantic("text_secondary", AppearancePalette.TEXT_SECONDARY));
        add(CONTROLS, Field.semantic("text_disabled", AppearancePalette.TEXT_DISABLED));
        add(CONTROLS, Field.semantic("accent", AppearancePalette.ACCENT));
        add(CONTROLS, Field.semantic("link", AppearancePalette.LINK));
        add(CONTROLS, Field.semantic("button_background", AppearancePalette.BUTTON_BACKGROUND));
        add(CONTROLS, Field.semantic("button_text", AppearancePalette.BUTTON_TEXT));
        add(CONTROLS, Field.semantic("badge", AppearancePalette.BADGE));
        add(CONTROLS, Field.semantic("danger", AppearancePalette.DANGER));
        add(CONTROLS, Field.semantic("warning", AppearancePalette.WARNING));
        add(CONTROLS, Field.semantic("success", AppearancePalette.SUCCESS));
    }

    static int preset(PluginPreferences preferences) {
        return clampPreset(preferences.getInt(KEY_PRESET, DEFAULT_PRESET));
    }

    static int color(PluginPreferences preferences, Field field) {
        Integer parsed = HexColor.parse(preferences.getString(COLOR_PREFIX + field.key, null));
        return parsed != null ? parsed : field.defaultColor(preset(preferences));
    }

    static String displayColor(PluginPreferences preferences, Field field) {
        Integer parsed = HexColor.parse(preferences.getString(COLOR_PREFIX + field.key, null));
        return HexColor.format(parsed != null ? parsed : field.defaultColor(preset(preferences)));
    }

    static AppearanceTheme theme(PluginPreferences preferences) {
        AppearanceTheme.Builder builder = AppearanceTheme.builder(palette(preset(preferences)).base);
        for (Field field : ALL) {
            int color = color(preferences, field);
            if (field.token != null) {
                builder.color(field.token, color);
            } else {
                builder.rawColor(field.raw, color);
            }
        }
        return builder.build();
    }

    static void apply(PluginContext context) {
        if (!context.permissions().isGranted(Permissions.UI_APPEARANCE)) {
            return;
        }
        PluginPreferences preferences = context.storage().global();
        context.require(AppearanceHost.class)
                .applyTheme(theme(preferences))
                .exceptionally(error -> {
                    context.logger().warn("theme apply failed: " + error.getMessage());
                    return null;
                });
    }

    static void resetColors(PluginPreferences preferences) {
        for (Field field : ALL) {
            preferences.remove(COLOR_PREFIX + field.key);
        }
        preferences.apply();
    }

    static boolean isColorKey(String key) {
        return key != null && key.startsWith(COLOR_PREFIX);
    }

    static Field fieldForStorageKey(String key) {
        if (key == null || !key.startsWith(COLOR_PREFIX)) {
            return null;
        }
        String suffix = key.substring(COLOR_PREFIX.length());
        for (Field field : ALL) {
            if (field.key.equals(suffix)) {
                return field;
            }
        }
        return null;
    }

    static int clampBlur(int blur) {
        return Math.max(1, Math.min(100, blur));
    }

    static int clampPreset(int preset) {
        return Math.max(PRESET_LIGHT, Math.min(PRESET_MIDNIGHT, preset));
    }

    static String label(Field field) {
        return Strings.label(field.key);
    }

    private static void add(List<Field> target, Field field) {
        target.add(field);
        ALL.add(field);
    }

    private static Palette palette(int preset) {
        switch (preset) {
            case PRESET_LIGHT:
                return LIGHT;
            case PRESET_DARK:
                return DARK;
            case PRESET_AMOLED:
                return AMOLED;
            case PRESET_MIDNIGHT:
            default:
                return MIDNIGHT;
        }
    }

    private static final Palette LIGHT = new Palette(AppearanceTheme.Base.LIGHT)
            .color(AppearancePalette.WINDOW_BACKGROUND, 0xFFF5F7FB)
            .color(AppearancePalette.WINDOW_BACKGROUND_GRAY, 0xFFECEEF5)
            .color(AppearancePalette.ACTION_BAR_BACKGROUND, 0xFFF5F7FB)
            .color(AppearancePalette.ACTION_BAR_TEXT, 0xFF121C2B)
            .color(AppearancePalette.CHAT_BACKGROUND, 0xFFE8EDF5)
            .color(AppearancePalette.CHAT_BUBBLE_IN, 0xFFFFFFFF)
            .color(AppearancePalette.CHAT_BUBBLE_OUT, 0xFFD7E6FF)
            .color(AppearancePalette.CHAT_BUBBLE_TEXT_IN, 0xFF121C2B)
            .color(AppearancePalette.CHAT_BUBBLE_TEXT_OUT, 0xFF0A1A33)
            .color(AppearancePalette.CHAT_SERVICE, 0xFFDDE4EF)
            .color(AppearancePalette.TEXT_PRIMARY, 0xFF121C2B)
            .color(AppearancePalette.TEXT_SECONDARY, 0xFF5C6B7F)
            .color(AppearancePalette.TEXT_DISABLED, 0xFF9AA7B8)
            .color(AppearancePalette.ACCENT, 0xFF2F6FED)
            .color(AppearancePalette.DIVIDER, 0xFFD5DCE7)
            .color(AppearancePalette.LINK, 0xFF2F6FED)
            .color(AppearancePalette.BUTTON_BACKGROUND, 0xFF2F6FED)
            .color(AppearancePalette.BUTTON_TEXT, 0xFFFFFFFF)
            .color(AppearancePalette.BADGE, 0xFFE5484D)
            .color(AppearancePalette.DIALOG_BACKGROUND, 0xFFFFFFFF)
            .color(AppearancePalette.DIALOG_TEXT, 0xFF121C2B)
            .color(AppearancePalette.SELECTION_BACKGROUND, 0xFFCFE0FF)
            .color(AppearancePalette.DANGER, 0xFFD93036)
            .color(AppearancePalette.WARNING, 0xFFB26A00)
            .color(AppearancePalette.SUCCESS, 0xFF2F7D32);

    private static final Palette DARK = new Palette(AppearanceTheme.Base.DARK)
            .color(AppearancePalette.WINDOW_BACKGROUND, 0xFF141821)
            .color(AppearancePalette.WINDOW_BACKGROUND_GRAY, 0xFF0F131B)
            .color(AppearancePalette.ACTION_BAR_BACKGROUND, 0xFF141821)
            .color(AppearancePalette.ACTION_BAR_TEXT, 0xFFF2F5FA)
            .color(AppearancePalette.CHAT_BACKGROUND, 0xFF0C1119)
            .color(AppearancePalette.CHAT_BUBBLE_IN, 0xFF1B2230)
            .color(AppearancePalette.CHAT_BUBBLE_OUT, 0xFF2F5FD0)
            .color(AppearancePalette.CHAT_BUBBLE_TEXT_IN, 0xFFF2F5FA)
            .color(AppearancePalette.CHAT_BUBBLE_TEXT_OUT, 0xFFFFFFFF)
            .color(AppearancePalette.CHAT_SERVICE, 0xFF222B3A)
            .color(AppearancePalette.TEXT_PRIMARY, 0xFFF2F5FA)
            .color(AppearancePalette.TEXT_SECONDARY, 0xFF93A1B5)
            .color(AppearancePalette.TEXT_DISABLED, 0xFF5C687A)
            .color(AppearancePalette.ACCENT, 0xFF7FA4FF)
            .color(AppearancePalette.DIVIDER, 0xFF263040)
            .color(AppearancePalette.LINK, 0xFF7FA4FF)
            .color(AppearancePalette.BUTTON_BACKGROUND, 0xFF3D6FE0)
            .color(AppearancePalette.BUTTON_TEXT, 0xFFFFFFFF)
            .color(AppearancePalette.BADGE, 0xFFFF5C5C)
            .color(AppearancePalette.DIALOG_BACKGROUND, 0xFF1A2130)
            .color(AppearancePalette.DIALOG_TEXT, 0xFFF2F5FA)
            .color(AppearancePalette.SELECTION_BACKGROUND, 0xFF2B3A57)
            .color(AppearancePalette.DANGER, 0xFFFF6B6B)
            .color(AppearancePalette.WARNING, 0xFFFFC857)
            .color(AppearancePalette.SUCCESS, 0xFF63D68B);

    private static final Palette AMOLED = new Palette(AppearanceTheme.Base.AMOLED)
            .color(AppearancePalette.WINDOW_BACKGROUND, 0xFF000000)
            .color(AppearancePalette.WINDOW_BACKGROUND_GRAY, 0xFF07090D)
            .color(AppearancePalette.ACTION_BAR_BACKGROUND, 0xFF000000)
            .color(AppearancePalette.ACTION_BAR_TEXT, 0xFFF5F7FA)
            .color(AppearancePalette.CHAT_BACKGROUND, 0xFF000000)
            .color(AppearancePalette.CHAT_BUBBLE_IN, 0xFF12151C)
            .color(AppearancePalette.CHAT_BUBBLE_OUT, 0xFF1F3E8A)
            .color(AppearancePalette.CHAT_BUBBLE_TEXT_IN, 0xFFF5F7FA)
            .color(AppearancePalette.CHAT_BUBBLE_TEXT_OUT, 0xFFFFFFFF)
            .color(AppearancePalette.CHAT_SERVICE, 0xFF161B24)
            .color(AppearancePalette.TEXT_PRIMARY, 0xFFF5F7FA)
            .color(AppearancePalette.TEXT_SECONDARY, 0xFF9AA7B8)
            .color(AppearancePalette.TEXT_DISABLED, 0xFF5C687A)
            .color(AppearancePalette.ACCENT, 0xFF6E96FF)
            .color(AppearancePalette.DIVIDER, 0xFF1C232E)
            .color(AppearancePalette.LINK, 0xFF6E96FF)
            .color(AppearancePalette.BUTTON_BACKGROUND, 0xFF3563D9)
            .color(AppearancePalette.BUTTON_TEXT, 0xFFFFFFFF)
            .color(AppearancePalette.BADGE, 0xFFFF5C7A)
            .color(AppearancePalette.DIALOG_BACKGROUND, 0xFF10141C)
            .color(AppearancePalette.DIALOG_TEXT, 0xFFF5F7FA)
            .color(AppearancePalette.SELECTION_BACKGROUND, 0xFF24304A)
            .color(AppearancePalette.DANGER, 0xFFFF6B6B)
            .color(AppearancePalette.WARNING, 0xFFFFC857)
            .color(AppearancePalette.SUCCESS, 0xFF63D68B);

    private static final Palette MIDNIGHT = new Palette(AppearanceTheme.Base.DARK)
            .color(AppearancePalette.WINDOW_BACKGROUND, 0xFF0B1020)
            .color(AppearancePalette.WINDOW_BACKGROUND_GRAY, 0xFF080C18)
            .color(AppearancePalette.ACTION_BAR_BACKGROUND, 0xFF101730)
            .color(AppearancePalette.ACTION_BAR_TEXT, 0xFFEAEFFF)
            .color(AppearancePalette.CHAT_BACKGROUND, 0xFF060A16)
            .color(AppearancePalette.CHAT_BUBBLE_IN, 0xFF151E38)
            .color(AppearancePalette.CHAT_BUBBLE_OUT, 0xFF2E5BD7)
            .color(AppearancePalette.CHAT_BUBBLE_TEXT_IN, 0xFFEAEFFF)
            .color(AppearancePalette.CHAT_BUBBLE_TEXT_OUT, 0xFFFFFFFF)
            .color(AppearancePalette.CHAT_SERVICE, 0xFF1A2440)
            .color(AppearancePalette.TEXT_PRIMARY, 0xFFEAEFFF)
            .color(AppearancePalette.TEXT_SECONDARY, 0xFF8FA0C7)
            .color(AppearancePalette.TEXT_DISABLED, 0xFF5C688A)
            .color(AppearancePalette.ACCENT, 0xFF7C9BFF)
            .color(AppearancePalette.DIVIDER, 0xFF232D4C)
            .color(AppearancePalette.LINK, 0xFF8CA8FF)
            .color(AppearancePalette.BUTTON_BACKGROUND, 0xFF4C6EF5)
            .color(AppearancePalette.BUTTON_TEXT, 0xFFFFFFFF)
            .color(AppearancePalette.BADGE, 0xFFFF5C8A)
            .color(AppearancePalette.DIALOG_BACKGROUND, 0xFF131B33)
            .color(AppearancePalette.DIALOG_TEXT, 0xFFEAEFFF)
            .color(AppearancePalette.SELECTION_BACKGROUND, 0xFF2A3A66)
            .color(AppearancePalette.DANGER, 0xFFFF6B81)
            .color(AppearancePalette.WARNING, 0xFFFFC46B)
            .color(AppearancePalette.SUCCESS, 0xFF5BE59A);

    static final class Palette {

        final AppearanceTheme.Base base;
        final Map<String, Integer> colors = new LinkedHashMap<>();

        Palette(AppearanceTheme.Base base) {
            this.base = base;
        }

        Palette color(String token, int color) {
            colors.put(token, color);
            return this;
        }

        int color(String token) {
            Integer color = colors.get(token);
            return color != null ? color : 0xFFFF00FF;
        }
    }

    static final class Field {

        final String key;
        final String token;
        final String raw;
        final String fallbackToken;
        final String blendToken;
        final float blend;

        private Field(
                String key,
                String token,
                String raw,
                String fallbackToken,
                String blendToken,
                float blend
        ) {
            this.key = key;
            this.token = token;
            this.raw = raw;
            this.fallbackToken = fallbackToken;
            this.blendToken = blendToken;
            this.blend = blend;
        }

        static Field semantic(String key, String token) {
            return new Field(key, token, null, null, null, 0f);
        }

        static Field raw(String key, String raw, String fallbackToken) {
            return new Field(key, null, raw, fallbackToken, null, 0f);
        }

        static Field rawBlend(String key, String raw, String fallbackToken, String blendToken, float blend) {
            return new Field(key, null, raw, fallbackToken, blendToken, blend);
        }

        int defaultColor(int preset) {
            Palette palette = ThemeConfig.palette(preset);
            if (token != null) {
                return palette.color(token);
            }
            int base = palette.color(fallbackToken);
            return blendToken != null ? blend(base, palette.color(blendToken), blend) : base;
        }
    }

    private static int blend(int base, int overlay, float amount) {
        float bounded = Math.max(0f, Math.min(1f, amount));
        int alpha = base >>> 24;
        int red = Math.round(((base >> 16) & 0xFF) * (1f - bounded) + ((overlay >> 16) & 0xFF) * bounded);
        int green = Math.round(((base >> 8) & 0xFF) * (1f - bounded) + ((overlay >> 8) & 0xFF) * bounded);
        int blue = Math.round((base & 0xFF) * (1f - bounded) + (overlay & 0xFF) * bounded);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    private ThemeConfig() {
    }
}
