package dev.nextgram.md3;

import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class Md3Settings extends AbstractSettingsScreen {

    private SettingsContext context;

    @Override
    public CharSequence title() {
        return Strings.title();
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        this.context = context;
        PluginPreferences prefs = context.preferences();
        return SettingsSpec.builder()
                .section("appearance", Strings.sectionAppearance())
                .switchRow(Md3Plugin.KEY_ENABLED, Strings.enabled(), Md3Plugin.DEFAULT_ENABLED)
                .selectorRow(
                        Md3Plugin.KEY_SCHEME_LABEL,
                        Strings.scheme(),
                        Strings.schemeLabel(prefs.getInt(Md3Plugin.KEY_SCHEME, Md3Plugin.DEFAULT_SCHEME)),
                        Strings.schemes())
                .selectorRow(
                        Md3Plugin.KEY_ACCENT_LABEL,
                        Strings.accent(),
                        Strings.accentLabel(prefs.getInt(Md3Plugin.KEY_ACCENT, Md3Plugin.DEFAULT_ACCENT)),
                        Strings.accents())
                .selectorRow(
                        Md3Plugin.KEY_AVATAR_SHAPE_LABEL,
                        Strings.avatarShape(),
                        Strings.shapeLabel(prefs.getInt(
                                Md3Plugin.KEY_AVATAR_SHAPE, Md3Plugin.DEFAULT_AVATAR_SHAPE)),
                        Strings.shapes())
                .infoRow(Strings.hint())
                .buttonRow("reset", Strings.reset(), Md3Settings::reset)
                .build();
    }

    @Override
    public void onChanged(String key) {
        if (context == null) {
            return;
        }
        PluginPreferences prefs = context.preferences();
        if (Md3Plugin.KEY_SCHEME_LABEL.equals(key)) {
            prefs.put(Md3Plugin.KEY_SCHEME,
                    Strings.schemeCode(prefs.getString(Md3Plugin.KEY_SCHEME_LABEL, "")));
            prefs.apply();
        } else if (Md3Plugin.KEY_ACCENT_LABEL.equals(key)) {
            prefs.put(Md3Plugin.KEY_ACCENT,
                    Strings.accentCode(prefs.getString(Md3Plugin.KEY_ACCENT_LABEL, "")));
            prefs.apply();
        } else if (Md3Plugin.KEY_AVATAR_SHAPE_LABEL.equals(key)) {
            prefs.put(Md3Plugin.KEY_AVATAR_SHAPE,
                    Strings.shapeCode(prefs.getString(Md3Plugin.KEY_AVATAR_SHAPE_LABEL, "")));
            prefs.apply();
        }
        Md3Plugin.apply(context.plugin());
    }

    private static void reset(SettingsContext settings) {
        PluginPreferences prefs = settings.preferences();
        prefs.put(Md3Plugin.KEY_ENABLED, Md3Plugin.DEFAULT_ENABLED);
        prefs.put(Md3Plugin.KEY_SCHEME, Md3Plugin.DEFAULT_SCHEME);
        prefs.put(Md3Plugin.KEY_ACCENT, Md3Plugin.DEFAULT_ACCENT);
        prefs.put(Md3Plugin.KEY_AVATAR_SHAPE, Md3Plugin.DEFAULT_AVATAR_SHAPE);
        prefs.remove(Md3Plugin.KEY_SCHEME_LABEL);
        prefs.remove(Md3Plugin.KEY_ACCENT_LABEL);
        prefs.remove(Md3Plugin.KEY_AVATAR_SHAPE_LABEL);
        prefs.apply();
        Md3Plugin.apply(settings.plugin());
        settings.ui().showBulletin(Strings.resetApplied());
    }
}
