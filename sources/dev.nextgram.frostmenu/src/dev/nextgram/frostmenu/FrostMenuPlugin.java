package dev.nextgram.frostmenu;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;
import dev.nextgram.plugin.v1.ui.menu.MessageMenuAction;
import dev.nextgram.plugin.v1.ui.menu.MessageMenuContext;
import dev.nextgram.plugin.v1.ui.menu.MessageMenuSpec;

public final class FrostMenuPlugin extends AbstractNextGramPlugin {

    static final String KEY_REACTIONS = "show_reactions";
    static final String KEY_BLUR_BACKGROUND = "blur_background";
    static final String KEY_BLUR_STRENGTH = "background_blur_strength";
    static final boolean SUPPORTS_BLUR_STRENGTH = supportsBlurStrength();
    static final String KEY_PRIMARY_PREFIX = "primary_";
    static final String KEY_SECONDARY_PREFIX = "secondary_";

    static final MessageMenuAction[] PRIMARY_DEFAULT = {
            MessageMenuAction.FORWARD,
            MessageMenuAction.PIN,
            MessageMenuAction.SELECT
    };

    static final MessageMenuAction[] SECONDARY_DEFAULT = {
            MessageMenuAction.REPLY,
            MessageMenuAction.DELETE,
            MessageMenuAction.COPY,
            MessageMenuAction.EDIT
    };

    static final MessageMenuAction[] PRIMARY_OPTIONAL = {
            MessageMenuAction.SHARE,
            MessageMenuAction.SAVE_TO_GALLERY,
            MessageMenuAction.SAVE_TO_DOWNLOADS
    };

    @Override
    public void onLoad(PluginContext context) {
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("frost-menu")
                        .title(LocalizedText.of(Strings.title()))
                        .icon(IconRef.asset("assets/icon.png"))
                        .screen(FrostMenuSettings::new)
                        .build()
        );
        context.contributions().addMessageMenuProvider(this::buildMenu);
    }

    private MessageMenuSpec buildMenu(MessageMenuContext context) {
        PluginPreferences preferences = context.plugin().storage().global();
        MessageMenuSpec.Builder builder = MessageMenuSpec.builder()
                .showReactions(preferences.getBoolean(KEY_REACTIONS, true))
                .blurBackground(preferences.getBoolean(KEY_BLUR_BACKGROUND, true));
        if (SUPPORTS_BLUR_STRENGTH) {
            builder.backgroundBlurStrength(preferences.getInt(KEY_BLUR_STRENGTH, MessageMenuSpec.DEFAULT_BACKGROUND_BLUR_STRENGTH));
        }
        for (MessageMenuAction action : PRIMARY_DEFAULT) {
            if (isEnabled(preferences, KEY_PRIMARY_PREFIX, action, true)) {
                builder.primary(action);
            }
        }
        for (MessageMenuAction action : PRIMARY_OPTIONAL) {
            if (isEnabled(preferences, KEY_PRIMARY_PREFIX, action, false)) {
                builder.primary(action);
            }
        }
        for (MessageMenuAction action : SECONDARY_DEFAULT) {
            if (isEnabled(preferences, KEY_SECONDARY_PREFIX, action, true)) {
                builder.secondary(action);
            }
        }
        return builder.build();
    }

    private static boolean supportsBlurStrength() {
        try {
            MessageMenuSpec.builder().backgroundBlurStrength(MessageMenuSpec.DEFAULT_BACKGROUND_BLUR_STRENGTH);
            return true;
        } catch (NoSuchMethodError ignored) {
            return false;
        }
    }

    static boolean isEnabled(PluginPreferences preferences, String prefix, MessageMenuAction action, boolean fallback) {
        return preferences.getBoolean(prefix + action.name().toLowerCase(), fallback);
    }
}
