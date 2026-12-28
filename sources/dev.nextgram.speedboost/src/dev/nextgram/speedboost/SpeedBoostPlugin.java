package dev.nextgram.speedboost;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.host.TransferSpeedHost;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class SpeedBoostPlugin extends AbstractNextGramPlugin {

    private SpeedBoostState state;

    @Override
    public void onLoad(PluginContext context) {
        TransferSpeedHost transferSpeed = null;
        try {
            transferSpeed = context.require(TransferSpeedHost.class);
        } catch (PermissionDeniedException ignored) {
        }
        state = new SpeedBoostState(context.storage().global(), transferSpeed);
        state.apply();
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("main")
                        .title(LocalizedText.of(Strings.title()))
                        .subtitle(LocalizedText.of(Strings.subtitle()))
                        .icon(IconRef.asset("assets/icon.png"))
                        .screen(() -> new SpeedBoostSettings(state))
                        .build()
        );
    }

    @Override
    public void onUnload() {
        state = null;
    }
}
