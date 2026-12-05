package dev.nextgram.changemytheme;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.host.WallpaperHost;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class ChangeMyThemePlugin extends AbstractNextGramPlugin {

    @Override
    public void onLoad(PluginContext context) {
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("change-my-theme")
                        .title(LocalizedText.of(Strings.title()))
                        .subtitle(LocalizedText.of(Strings.subtitle()))
                        .icon(IconRef.asset("assets/icon.png"))
                        .screen(ChangeMyThemeSettings::new)
                        .build()
        );
        ThemeConfig.apply(context);
        restoreWallpaper(context);
    }

    private static void restoreWallpaper(PluginContext context) {
        if (!context.permissions().isGranted(Permissions.UI_RESOURCES)) {
            return;
        }
        PluginPreferences preferences = context.storage().global();
        WallpaperHost wallpaper = context.require(WallpaperHost.class);
        if (!wallpaper.hasStoredWallpaper()) {
            return;
        }
        int blur = ThemeConfig.clampBlur(preferences.getInt(
                ThemeConfig.KEY_WALLPAPER_BLUR, ThemeConfig.DEFAULT_WALLPAPER_BLUR));
        wallpaper.restore(blur).exceptionally(error -> {
            context.logger().warn("wallpaper restore failed: " + error.getMessage());
            return null;
        });
    }
}
