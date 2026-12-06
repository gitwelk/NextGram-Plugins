package dev.nextgram.customfont;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.host.FontHost;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class CustomFontPlugin extends AbstractNextGramPlugin {

    static final String KEY_FONT_NAME = "font_name";

    private static Registration settingsRegistration;

    @Override
    public void onLoad(PluginContext context) {
        refreshEntry(context);
        restore(context);
    }

    static void refreshEntry(PluginContext context) {
        if (settingsRegistration != null) {
            settingsRegistration.close();
        }
        settingsRegistration = context.contributions().addSettingsEntry(
                SettingsEntry.builder("custom-font")
                        .title(LocalizedText.of(Strings.title()))
                        .subtitle(LocalizedText.of(Strings.subtitle(currentFont(context))))
                        .icon(IconRef.asset("assets/icon.png"))
                        .screen(CustomFontSettings::new)
                        .build()
        );
    }

    static String currentFont(PluginContext context) {
        return hasStoredFont(context) ? storedName(context) : "";
    }

    static String storedName(PluginContext context) {
        PluginPreferences preferences = context.storage().global();
        return preferences.getString(KEY_FONT_NAME, "");
    }

    static boolean hasStoredFont(PluginContext context) {
        return context.permissions().isGranted(Permissions.UI_RESOURCES)
                && context.require(FontHost.class).hasStoredFont();
    }

    static void restore(PluginContext context) {
        if (!hasStoredFont(context)) {
            return;
        }
        context.require(FontHost.class).restore().exceptionally(error -> {
            context.logger().warn("font restore failed: " + error.getMessage());
            return null;
        });
    }
}
