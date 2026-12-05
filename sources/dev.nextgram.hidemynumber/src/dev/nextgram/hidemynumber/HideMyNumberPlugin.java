package dev.nextgram.hidemynumber;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class HideMyNumberPlugin extends AbstractNextGramPlugin {

    static final String KEY_ENABLED = "enabled";
    static final String KEY_EFFECT = "effect";
    static final String KEY_EFFECT_CODE = "effect_code";
    static final String KEY_SCOPE = "scope";
    static final String KEY_SCOPE_CODE = "scope_code";
    static final String KEY_REPLACEMENT = "replacement";

    static final boolean DEFAULT_ENABLED = true;
    static final int DEFAULT_EFFECT = AppearanceHost.PHONE_DISPLAY_BLUR;
    static final int DEFAULT_SCOPE = AppearanceHost.PHONE_SCOPE_OWN;
    static final String DEFAULT_REPLACEMENT = "+1 555 0100";

    @Override
    public void onLoad(PluginContext context) {
        apply(context);
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("hide-my-number")
                        .title(LocalizedText.of(Strings.title()))
                        .subtitle(LocalizedText.of(Strings.subtitle()))
                        .icon(IconRef.asset("assets/icon.png"))
                        .screen(HideMyNumberSettings::new)
                        .build()
        );
    }

    static void apply(PluginContext context) {
        PluginPreferences preferences = context.storage().global();
        AppearanceHost host = context.require(AppearanceHost.class);
        if (!preferences.getBoolean(KEY_ENABLED, DEFAULT_ENABLED)) {
            host.resetPhoneDisplay();
            return;
        }
        int effect = preferences.getInt(KEY_EFFECT_CODE, DEFAULT_EFFECT);
        if (effect == AppearanceHost.PHONE_DISPLAY_DEFAULT) {
            host.resetPhoneDisplay();
            return;
        }
        host.setPhoneDisplay(
                effect,
                preferences.getInt(KEY_SCOPE_CODE, DEFAULT_SCOPE),
                preferences.getString(KEY_REPLACEMENT, DEFAULT_REPLACEMENT)
        );
    }
}
