package dev.nextgram.changemytheme;

import java.util.concurrent.CompletionException;

import dev.nextgram.plugin.v1.Media;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.capabilities.MediaKind;
import dev.nextgram.plugin.v1.capabilities.PickFileRequest;
import dev.nextgram.plugin.v1.host.WallpaperHost;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class ChangeMyThemeSettings extends AbstractSettingsScreen {

    private SettingsContext context;

    @Override
    public CharSequence title() {
        return Strings.title();
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        this.context = context;
        PluginPreferences preferences = context.preferences();
        int preset = ThemeConfig.preset(preferences);
        SettingsSpec.Builder builder = SettingsSpec.builder()
                .section("preset", Strings.sectionPreset())
                .selectorRow(
                        ThemeConfig.KEY_PRESET_LABEL,
                        Strings.preset(),
                        Strings.presetLabel(preset),
                        Strings.presets())
                .buttonRow("reset_colors", Strings.resetColors(), ChangeMyThemeSettings::resetColors)
                .infoRow(Strings.presetHint())
                .section("surfaces", Strings.sectionSurfaces());
        addColors(builder, preferences, ThemeConfig.SURFACES);
        builder.section("chat", Strings.sectionChat());
        addColors(builder, preferences, ThemeConfig.CHAT);
        builder.section("chat_details", Strings.sectionChatDetails());
        addColors(builder, preferences, ThemeConfig.DETAILS);
        builder.section("controls", Strings.sectionControls());
        addColors(builder, preferences, ThemeConfig.CONTROLS);
        return builder
                .section("wallpaper", Strings.sectionWallpaper())
                .buttonRow("wallpaper_pick", Strings.chooseWallpaper(), ChangeMyThemeSettings::pickWallpaper)
                .sliderRow(
                        ThemeConfig.KEY_WALLPAPER_BLUR,
                        Strings.wallpaperBlur(),
                        WallpaperHost.MIN_BLUR,
                        preferences.getInt(ThemeConfig.KEY_WALLPAPER_BLUR, ThemeConfig.DEFAULT_WALLPAPER_BLUR),
                        WallpaperHost.MAX_BLUR)
                .buttonRow("wallpaper_remove", Strings.removeWallpaper(), ChangeMyThemeSettings::removeWallpaper)
                .infoRow(Strings.wallpaperHint())
                .build();
    }

    @Override
    public void onChanged(String key) {
        if (context == null) {
            return;
        }
        PluginPreferences preferences = context.preferences();
        if (ThemeConfig.KEY_PRESET_LABEL.equals(key)) {
            int preset = Strings.presetCode(preferences.getString(
                    ThemeConfig.KEY_PRESET_LABEL, Strings.presetLabel(ThemeConfig.DEFAULT_PRESET)));
            preferences.put(ThemeConfig.KEY_PRESET, preset);
            preferences.apply();
            ThemeConfig.resetColors(preferences);
            ThemeConfig.apply(context.plugin());
            context.ui().showBulletin(Strings.colorsReset());
            return;
        }
        if (ThemeConfig.isColorKey(key)) {
            ThemeConfig.Field field = ThemeConfig.fieldForStorageKey(key);
            if (field == null) {
                return;
            }
            Integer parsed = HexColor.parse(preferences.getString(key, null));
            if (parsed == null) {
                preferences.put(key, HexColor.format(
                        field.defaultColor(ThemeConfig.preset(preferences))));
                preferences.apply();
                ThemeConfig.apply(context.plugin());
                context.ui().showBulletin(Strings.invalidColor());
                return;
            }
            preferences.put(key, HexColor.format(parsed));
            preferences.apply();
            ThemeConfig.apply(context.plugin());
            return;
        }
        if (ThemeConfig.KEY_WALLPAPER_BLUR.equals(key)) {
            applyBlur(context);
        }
    }

    private static void addColors(
            SettingsSpec.Builder builder,
            PluginPreferences preferences,
            Iterable<ThemeConfig.Field> fields
    ) {
        for (ThemeConfig.Field field : fields) {
            builder.textRow(
                    ThemeConfig.COLOR_PREFIX + field.key,
                    ThemeConfig.label(field),
                    ThemeConfig.displayColor(preferences, field));
        }
    }

    private static void resetColors(SettingsContext settings) {
        ThemeConfig.resetColors(settings.preferences());
        ThemeConfig.apply(settings.plugin());
        settings.ui().showBulletin(Strings.colorsReset());
    }

    private static void pickWallpaper(SettingsContext settings) {
        PluginContext plugin = settings.plugin();
        if (!plugin.permissions().isGranted(Permissions.UI_RESOURCES)
                || !plugin.permissions().isGranted(Permissions.MEDIA_READ)) {
            settings.ui().showBulletin(Strings.permissionRequired());
            return;
        }
        PluginPreferences preferences = settings.preferences();
        int blur = ThemeConfig.clampBlur(
                preferences.getInt(ThemeConfig.KEY_WALLPAPER_BLUR, ThemeConfig.DEFAULT_WALLPAPER_BLUR));
        Media media = plugin.media();
        media.pickFile(PickFileRequest.builder()
                        .kind(MediaKind.PHOTO)
                        .maxBytes(16L * 1024 * 1024)
                        .mimeTypes(new String[]{"image/*"})
                        .build())
                .thenCompose(picked -> plugin.require(WallpaperHost.class)
                        .applyFromUri(picked.contentUri(), blur))
                .whenComplete((ignored, error) -> {
                    if (error != null) {
                        reportWallpaperError(plugin, error);
                    } else {
                        preferences.put(ThemeConfig.KEY_WALLPAPER_BLUR, blur);
                        preferences.apply();
                        plugin.ui().showBulletin(Strings.wallpaperApplied());
                    }
                });
    }

    private static void removeWallpaper(SettingsContext settings) {
        if (!settings.plugin().permissions().isGranted(Permissions.UI_RESOURCES)) {
            settings.ui().showBulletin(Strings.permissionRequired());
            return;
        }
        settings.plugin().require(WallpaperHost.class).clear();
        settings.ui().showBulletin(Strings.wallpaperRemoved());
    }

    private static void applyBlur(SettingsContext settings) {
        PluginContext plugin = settings.plugin();
        if (!plugin.permissions().isGranted(Permissions.UI_RESOURCES)) {
            settings.ui().showBulletin(Strings.permissionRequired());
            return;
        }
        WallpaperHost wallpaper = plugin.require(WallpaperHost.class);
        if (!wallpaper.hasStoredWallpaper()) {
            return;
        }
        int blur = ThemeConfig.clampBlur(settings.preferences().getInt(
                ThemeConfig.KEY_WALLPAPER_BLUR, ThemeConfig.DEFAULT_WALLPAPER_BLUR));
        wallpaper.setBlur(blur).whenComplete((ignored, error) -> {
            if (error != null) {
                reportWallpaperError(plugin, error);
            }
        });
    }

    private static void reportWallpaperError(PluginContext plugin, Throwable error) {
        String message = errorMessage(error);
        if (message != null && message.contains("E_CANCELLED")) {
            plugin.ui().showBulletin(Strings.wallpaperCancelled());
            return;
        }
        plugin.logger().warn("wallpaper failed: " + message);
        plugin.ui().showBulletin(Strings.wallpaperFailed());
    }

    private static String errorMessage(Throwable error) {
        Throwable current = error;
        if (current instanceof CompletionException && current.getCause() != null) {
            current = current.getCause();
        }
        return current != null ? current.getMessage() : null;
    }
}
