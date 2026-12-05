package dev.nextgram.ghostmode;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.AppEvent;
import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.host.PrivacyHost;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class GhostModePlugin extends AbstractNextGramPlugin {

    private GhostModeState state;

    @Override
    public void onLoad(PluginContext context) {
        PrivacyHost privacy = null;
        try {
            privacy = context.require(PrivacyHost.class);
        } catch (PermissionDeniedException ignored) {
        }
        state = new GhostModeState(context.storage().global(), privacy);
        state.apply();
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("main")
                        .title(LocalizedText.of(Strings.title()))
                        .subtitle(LocalizedText.of(Strings.subtitle()))
                        .icon(IconRef.asset("assets/icon.png"))
                        .screen(() -> new GhostModeSettings(state))
                        .build()
        );
    }

    @Override
    public void onStart() {
        if (state != null) {
            state.applyPresence();
        }
    }

    @Override
    public void onAccountStart(int account) {
        if (state != null) {
            state.applyPresence();
        }
    }

    @Override
    public void onAppEvent(AppEvent event) {
        if (state == null || event == null) {
            return;
        }
        if (event.type() == AppEvent.Type.RESUME || event.type() == AppEvent.Type.START) {
            state.applyPresence();
        } else if (event.type() == AppEvent.Type.STOP && state.quickOffline()) {
            state.goOfflineNow();
        }
    }

    @Override
    public void onUnload() {
        state = null;
    }
}
