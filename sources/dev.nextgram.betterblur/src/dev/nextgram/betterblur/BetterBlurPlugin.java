package dev.nextgram.betterblur;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class BetterBlurPlugin extends AbstractNextGramPlugin {

    static final String KEY_STRENGTH = "blur_strength";
    static final int DEFAULT_STRENGTH = AppearanceHost.DEFAULT_BLUR_STRENGTH;

    @Override
    public void onLoad(PluginContext context) {
        int strength = clamp(context.storage().global().getInt(KEY_STRENGTH, DEFAULT_STRENGTH));
        context.require(AppearanceHost.class).setBlurStrength(strength);
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("better-blur")
                        .title(LocalizedText.of(Strings.title()))
                        .subtitle(LocalizedText.of(Strings.subtitle(strength)))
                        .icon(IconRef.asset("assets/icon.png"))
                        .screen(BetterBlurSettings::new)
                        .build()
        );
    }

    static int clamp(int strength) {
        return Math.max(AppearanceHost.MIN_BLUR_STRENGTH,
                Math.min(AppearanceHost.MAX_BLUR_STRENGTH, strength));
    }
}
