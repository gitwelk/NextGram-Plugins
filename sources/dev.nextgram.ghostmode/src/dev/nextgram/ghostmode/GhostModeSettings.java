package dev.nextgram.ghostmode;

import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class GhostModeSettings extends AbstractSettingsScreen {

    private final GhostModeState state;

    GhostModeSettings(GhostModeState state) {
        this.state = state;
    }

    @Override
    public CharSequence title() {
        return Strings.title();
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        SettingsSpec.Builder builder = SettingsSpec.builder()
                .section("privacy", Strings.privacySection())
                .selectorRow(
                        GhostModeState.KEY_PRESENCE,
                        Strings.presenceTitle(),
                        Strings.presenceNormal(),
                        Strings.presenceOptions(),
                        IconRef.host("msg_online"))
                .switchRow(
                        GhostModeState.KEY_HIDE_TYPING,
                        Strings.hideTyping(),
                        Strings.hideTypingHint(),
                        false,
                        IconRef.host("msg_message"))
                .switchRow(
                        GhostModeState.KEY_HIDE_READ_RECEIPTS,
                        Strings.hideReadReceipts(),
                        Strings.hideReadReceiptsHint(),
                        false,
                        IconRef.host("msg_markread"))
                .switchRow(
                        GhostModeState.KEY_HIDE_STORY_VIEWS,
                        Strings.hideStoryViews(),
                        Strings.hideStoryViewsHint(),
                        false,
                        IconRef.host("msg_stories_myhide"))
                .section("presence", Strings.presenceSection())
                .switchRow(
                        GhostModeState.KEY_QUICK_OFFLINE,
                        Strings.quickOffline(),
                        Strings.quickOfflineHint(),
                        false,
                        IconRef.host("msg_markunread"))
                .section("sending", Strings.sendingSection())
                .numberRow(
                        GhostModeState.KEY_SEND_DELAY,
                        Strings.delayTitle(),
                        0,
                        IconRef.host("msg_mini_autodelete_timer"))
                .infoRow(Strings.delayHint())
                .section("reset", Strings.resetSection())
                .buttonRow(
                        "reset",
                        Strings.reset(),
                        this::reset,
                        IconRef.host("msg_delete"));
        if (!state.isAvailable()) {
            builder.infoRow(Strings.unavailable());
        }
        return builder.build();
    }

    private void reset(SettingsContext settings) {
        settings.preferences().clear();
        settings.preferences().apply();
        state.reset();
        settings.ui().showBulletin(Strings.resetDone());
    }

    @Override
    public void onChanged(String key) {
        state.onChanged(key);
    }
}
