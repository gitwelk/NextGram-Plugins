package dev.nextgram.frostmenu;

import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;
import dev.nextgram.plugin.v1.ui.menu.MessageMenuAction;

public final class FrostMenuSettings extends AbstractSettingsScreen {

    @Override
    public CharSequence title() {
        return Strings.title();
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        PluginPreferences preferences = context.preferences();
        SettingsSpec.Builder builder = SettingsSpec.builder();
        builder.section("primary", Strings.sectionPrimary());
        addActions(builder, preferences, FrostMenuPlugin.KEY_PRIMARY_PREFIX,
                FrostMenuPlugin.PRIMARY_DEFAULT, true);
        addActions(builder, preferences, FrostMenuPlugin.KEY_PRIMARY_PREFIX,
                FrostMenuPlugin.PRIMARY_OPTIONAL, false);
        builder.section("secondary", Strings.sectionSecondary());
        addActions(builder, preferences, FrostMenuPlugin.KEY_SECONDARY_PREFIX,
                FrostMenuPlugin.SECONDARY_DEFAULT, true);
        builder.section("appearance", Strings.sectionAppearance());
        builder.switchRow(FrostMenuPlugin.KEY_BLUR_BACKGROUND, Strings.blurBackground(), true);
        builder.infoRow(Strings.blurHint());
        builder.switchRow(FrostMenuPlugin.KEY_REACTIONS, Strings.reactions(), true);
        builder.infoRow(Strings.reactionsHint());
        builder.infoRow(Strings.info());
        builder.buttonRow("reset", Strings.reset(), FrostMenuSettings::reset);
        return builder.build();
    }

    private static void addActions(
            SettingsSpec.Builder builder,
            PluginPreferences preferences,
            String prefix,
            MessageMenuAction[] actions,
            boolean defaultValue
    ) {
        for (MessageMenuAction action : actions) {
            builder.switchRow(
                    Strings.key(prefix, action),
                    Strings.action(action),
                    FrostMenuPlugin.isEnabled(preferences, prefix, action, defaultValue)
            );
        }
    }

    private static void reset(SettingsContext context) {
        PluginPreferences preferences = context.preferences();
        for (MessageMenuAction action : FrostMenuPlugin.PRIMARY_DEFAULT) {
            preferences.remove(Strings.key(FrostMenuPlugin.KEY_PRIMARY_PREFIX, action));
        }
        for (MessageMenuAction action : FrostMenuPlugin.PRIMARY_OPTIONAL) {
            preferences.remove(Strings.key(FrostMenuPlugin.KEY_PRIMARY_PREFIX, action));
        }
        for (MessageMenuAction action : FrostMenuPlugin.SECONDARY_DEFAULT) {
            preferences.remove(Strings.key(FrostMenuPlugin.KEY_SECONDARY_PREFIX, action));
        }
        preferences.remove(FrostMenuPlugin.KEY_REACTIONS);
        preferences.remove(FrostMenuPlugin.KEY_BLUR_BACKGROUND);
        preferences.apply();
        context.ui().showBulletin(Strings.resetDone());
    }
}
