package dev.nextgram.uwu;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class UwuPlugin extends AbstractNextGramPlugin {

    static final String KEY_LEVEL = "cuteness";
    static final int MIN_LEVEL = 1;
    static final int MAX_LEVEL = 100;
    static final int DEFAULT_LEVEL = 50;

    private Registration outgoing;

    @Override
    public void onLoad(PluginContext context) {
        final PluginPreferences preferences = context.storage().global();
        if (context.permissions().isGranted(Permissions.MESSAGES_SEND)) {
            try {
                outgoing = context.interceptors().addOutgoingMessageInterceptor(message -> {
                    String original = message.text();
                    if (original == null || original.isEmpty()) {
                        return;
                    }
                    int level = clamp(preferences.getInt(KEY_LEVEL, DEFAULT_LEVEL));
                    CuteTransformer.Result result = CuteTransformer.transform(
                            original, message.entities(), level);
                    if (result == null) {
                        return;
                    }
                    message.setText(result.text());
                    message.setEntities(result.entities());
                });
            } catch (PermissionDeniedException | LinkageError ignored) {
                outgoing = null;
            }
        }

        try {
            context.contributions().addSettingsEntry(
                    SettingsEntry.builder("uwu")
                            .title(LocalizedText.of(Strings.title()))
                            .subtitle(LocalizedText.of(Strings.subtitle()))
                            .icon(IconRef.asset("assets/icon.png"))
                            .screen(UwuSettings::new)
                            .build()
            );
        } catch (PermissionDeniedException | LinkageError ignored) {
        }
    }

    @Override
    public void onUnload() {
        closeOutgoing();
    }

    @Override
    public void onPermissionRevoked(String permission) {
        if (Permissions.MESSAGES_SEND.equals(permission)) {
            closeOutgoing();
        }
    }

    private void closeOutgoing() {
        Registration registration = outgoing;
        outgoing = null;
        if (registration != null) {
            registration.close();
        }
    }

    static int clamp(int level) {
        return Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level));
    }
}
