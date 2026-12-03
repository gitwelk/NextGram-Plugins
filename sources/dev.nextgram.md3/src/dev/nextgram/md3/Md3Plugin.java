package dev.nextgram.md3;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class Md3Plugin extends AbstractNextGramPlugin {

    private PluginContext context;

    static final String KEY_ENABLED = "enabled";
    static final String KEY_SCHEME_LABEL = "scheme_label";
    static final String KEY_ACCENT_LABEL = "accent_label";
    static final String KEY_AVATAR_SHAPE_LABEL = "avatar_shape_label";
    static final String KEY_SCHEME = "scheme";
    static final String KEY_ACCENT = "accent";
    static final String KEY_AVATAR_SHAPE = "avatar_shape";

    static final boolean DEFAULT_ENABLED = true;
    static final int DEFAULT_SCHEME = Md3Palette.SCHEME_LIGHT;
    static final int DEFAULT_ACCENT = Md3Palette.ACCENT_PURPLE;
    static final int DEFAULT_AVATAR_SHAPE = AppearanceHost.AVATAR_SHAPE_SQUIRCLE;

    @Override
    public void onLoad(PluginContext context) {
        this.context = context;
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("material-design-3")
                        .title(LocalizedText.of(Strings.title()))
                        .subtitle(LocalizedText.of(Strings.subtitle()))
                        .icon(IconRef.asset("assets/icon.png"))
                        .screen(Md3Settings::new)
                        .build()
        );
    }

    @Override
    public void onStart() {
        if (context != null) {
            apply(context);
        }
    }

    @Override
    public void onUnload() {
        context = null;
    }

    static void apply(PluginContext context) {
        PluginPreferences prefs = context.storage().global();
        AppearanceHost appearance = context.require(AppearanceHost.class);
        if (!prefs.getBoolean(KEY_ENABLED, DEFAULT_ENABLED)) {
            appearance.resetAvatarShape();
            appearance.resetPalette();
            return;
        }
        appearance.setAvatarShape(prefs.getInt(KEY_AVATAR_SHAPE, DEFAULT_AVATAR_SHAPE));
        appearance.applyPalette(Md3Palette.build(
                prefs.getInt(KEY_SCHEME, DEFAULT_SCHEME),
                prefs.getInt(KEY_ACCENT, DEFAULT_ACCENT)));
    }
}
