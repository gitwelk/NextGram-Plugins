package dev.nextgram.frostmenu;

import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;
import dev.nextgram.plugin.v1.ui.menu.MessageMenuAction;
import dev.nextgram.plugin.v1.ui.menu.MessageMenuSpec;

public final class FrostMenuSettings extends AbstractSettingsScreen {

    @Override
    public CharSequence title() {
        return Strings.title();
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        try {
            return build(context.preferences(), true);
        } catch (NoSuchMethodError ignored) {
            return build(context.preferences(), false);
        }
    }

    private SettingsSpec build(PluginPreferences preferences, boolean showIcons) {
        SettingsSpec.Builder builder = SettingsSpec.builder();
        builder.section("primary", Strings.sectionPrimary());
        addActions(builder, preferences, FrostMenuPlugin.KEY_PRIMARY_PREFIX,
                FrostMenuPlugin.PRIMARY_DEFAULT, true, showIcons);
        addActions(builder, preferences, FrostMenuPlugin.KEY_PRIMARY_PREFIX,
                FrostMenuPlugin.PRIMARY_OPTIONAL, false, showIcons);
        builder.section("secondary", Strings.sectionSecondary());
        addActions(builder, preferences, FrostMenuPlugin.KEY_SECONDARY_PREFIX,
                FrostMenuPlugin.SECONDARY_DEFAULT, true, showIcons);
        builder.section("appearance", Strings.sectionAppearance());
        if (showIcons) {
            builder.screenRow("appearance_settings", Strings.sectionAppearance(), AppearanceSettings::new, IconRef.host("msg_palette"));
        } else {
            builder.switchRow(FrostMenuPlugin.KEY_BLUR_BACKGROUND, Strings.blurBackground(), true);
            builder.switchRow(FrostMenuPlugin.KEY_REACTIONS, Strings.reactions(), Strings.reactionsHint(), true);
        }
        builder.infoRow(Strings.info());
        if (showIcons) {
            builder.buttonRow("reset", Strings.reset(), FrostMenuSettings::reset, IconRef.host("msg_reset"));
        } else {
            builder.buttonRow("reset", Strings.reset(), FrostMenuSettings::reset);
        }
        return builder.build();
    }

    private static void addActions(
            SettingsSpec.Builder builder,
            PluginPreferences preferences,
            String prefix,
            MessageMenuAction[] actions,
            boolean defaultValue,
            boolean showIcons
    ) {
        for (MessageMenuAction action : actions) {
            String key = Strings.key(prefix, action);
            String title = Strings.action(action);
            boolean enabled = FrostMenuPlugin.isEnabled(preferences, prefix, action, defaultValue);
            if (showIcons) {
                builder.switchRow(key, title, enabled, actionIcon(action));
            } else {
                builder.switchRow(key, title, enabled);
            }
        }
    }

    private static IconRef actionIcon(MessageMenuAction action) {
        return IconRef.host(switch (action) {
            case REPLY -> "menu_reply";
            case COPY -> "msg_copy";
            case EDIT -> "msg_edit";
            case DELETE -> "msg_delete";
            case FORWARD -> "msg_forward";
            case PIN -> "msg_pin";
            case UNPIN -> "msg_unpin";
            case SELECT -> "msg_select";
            case SHARE -> "msg_share";
            case SAVE_TO_GALLERY -> "msg_gallery";
            case SAVE_TO_DOWNLOADS -> "msg_download";
        });
    }

    private static final class AppearanceSettings extends AbstractSettingsScreen {
        @Override
        public CharSequence title() {
            return Strings.sectionAppearance();
        }

        @Override
        public SettingsSpec build(SettingsContext context) {
            SettingsSpec.Builder builder = SettingsSpec.builder()
                    .switchRow(FrostMenuPlugin.KEY_BLUR_BACKGROUND, Strings.blurBackground(), true, IconRef.host("msg_photo_blur"));
            if (FrostMenuPlugin.SUPPORTS_BLUR_STRENGTH) {
                builder.sliderRow(FrostMenuPlugin.KEY_BLUR_STRENGTH, Strings.blurStrength(), 0,
                                MessageMenuSpec.DEFAULT_BACKGROUND_BLUR_STRENGTH, 100, IconRef.host("msg_photo_blur"))
                        .infoRow(Strings.blurHint());
            }
            return builder.switchRow(FrostMenuPlugin.KEY_REACTIONS, Strings.reactions(), Strings.reactionsHint(), true,
                    IconRef.host("msg_reactions")).build();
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
        preferences.remove(FrostMenuPlugin.KEY_BLUR_STRENGTH);
        preferences.apply();
        context.ui().showBulletin(Strings.resetDone());
    }
}
