package dev.nextgram.hidemynumber;

import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class HideMyNumberSettings extends AbstractSettingsScreen {

    private SettingsContext context;

    @Override
    public CharSequence title() {
        return Strings.title();
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        this.context = context;
        PluginPreferences preferences = context.preferences();
        int effect = preferences.getInt(
                HideMyNumberPlugin.KEY_EFFECT_CODE,
                HideMyNumberPlugin.DEFAULT_EFFECT);
        return SettingsSpec.builder()
                .section("privacy", Strings.section())
                .switchRow(
                        HideMyNumberPlugin.KEY_ENABLED,
                        Strings.enabled(),
                        HideMyNumberPlugin.DEFAULT_ENABLED)
                .selectorRow(
                        HideMyNumberPlugin.KEY_EFFECT,
                        Strings.effect(),
                        Strings.effectLabel(effect),
                        Strings.effects())
                .textRow(
                        HideMyNumberPlugin.KEY_REPLACEMENT,
                        Strings.replacement(),
                        preferences.getString(
                                HideMyNumberPlugin.KEY_REPLACEMENT,
                                HideMyNumberPlugin.DEFAULT_REPLACEMENT))
                .selectorRow(
                        HideMyNumberPlugin.KEY_SCOPE,
                        Strings.scope(effect),
                        Strings.scopeLabel(preferences.getInt(
                                HideMyNumberPlugin.KEY_SCOPE_CODE,
                                HideMyNumberPlugin.DEFAULT_SCOPE)),
                        Strings.scopes())
                .infoRow(Strings.hint())
                .buttonRow("reset", Strings.reset(), HideMyNumberSettings::reset)
                .build();
    }

    @Override
    public void onChanged(String key) {
        if (context == null) {
            return;
        }
        PluginPreferences preferences = context.preferences();
        if (HideMyNumberPlugin.KEY_EFFECT.equals(key)) {
            preferences.put(HideMyNumberPlugin.KEY_EFFECT_CODE, Strings.effectCode(preferences.getString(
                    HideMyNumberPlugin.KEY_EFFECT, Strings.effectLabel(HideMyNumberPlugin.DEFAULT_EFFECT))));
            preferences.apply();
        } else if (HideMyNumberPlugin.KEY_SCOPE.equals(key)) {
            preferences.put(HideMyNumberPlugin.KEY_SCOPE_CODE, Strings.scopeCode(preferences.getString(
                    HideMyNumberPlugin.KEY_SCOPE, Strings.scopeLabel(HideMyNumberPlugin.DEFAULT_SCOPE))));
            preferences.apply();
        }
        HideMyNumberPlugin.apply(context.plugin());
        HideMyNumberPlugin.registerSettingsEntry(context.plugin());
    }

    private static void reset(SettingsContext settings) {
        PluginPreferences preferences = settings.preferences();
        preferences.put(HideMyNumberPlugin.KEY_ENABLED, HideMyNumberPlugin.DEFAULT_ENABLED);
        preferences.put(HideMyNumberPlugin.KEY_EFFECT_CODE, HideMyNumberPlugin.DEFAULT_EFFECT);
        preferences.put(HideMyNumberPlugin.KEY_SCOPE_CODE, HideMyNumberPlugin.DEFAULT_SCOPE);
        preferences.put(HideMyNumberPlugin.KEY_REPLACEMENT, HideMyNumberPlugin.DEFAULT_REPLACEMENT);
        preferences.remove(HideMyNumberPlugin.KEY_EFFECT);
        preferences.remove(HideMyNumberPlugin.KEY_SCOPE);
        preferences.apply();
        HideMyNumberPlugin.apply(settings.plugin());
        HideMyNumberPlugin.registerSettingsEntry(settings.plugin());
        settings.ui().showBulletin(Strings.resetDone());
    }
}
