package dev.nextgram.speedboost;

import dev.nextgram.plugin.v1.host.TransferSpeedHost;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class SpeedBoostSettings extends AbstractSettingsScreen {

    private final SpeedBoostState state;

    SpeedBoostSettings(SpeedBoostState state) {
        this.state = state;
    }

    @Override
    public CharSequence title() {
        return Strings.title();
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        SettingsSpec.Builder builder = SettingsSpec.builder()
                .section("download", Strings.downloadSection())
                .switchRow(
                        SpeedBoostState.KEY_DOWNLOAD_ENABLED,
                        Strings.downloadBoost(),
                        Strings.downloadBoostHint(),
                        false,
                        IconRef.host("msg_download"))
                .sliderRow(
                        SpeedBoostState.KEY_DOWNLOAD_LEVEL,
                        Strings.levelTitle(),
                        Strings.downloadLevelHint(),
                        TransferSpeedHost.MIN_LEVEL,
                        SpeedBoostState.DEFAULT_LEVEL,
                        TransferSpeedHost.MAX_LEVEL,
                        null)
                .infoRow(Strings.downloadInfo())
                .section("upload", Strings.uploadSection())
                .switchRow(
                        SpeedBoostState.KEY_UPLOAD_ENABLED,
                        Strings.uploadBoost(),
                        Strings.uploadBoostHint(),
                        false,
                        IconRef.host("msg_send"))
                .sliderRow(
                        SpeedBoostState.KEY_UPLOAD_LEVEL,
                        Strings.levelTitle(),
                        Strings.uploadLevelHint(),
                        TransferSpeedHost.MIN_LEVEL,
                        SpeedBoostState.DEFAULT_LEVEL,
                        TransferSpeedHost.MAX_LEVEL,
                        null)
                .infoRow(Strings.uploadInfo())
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
        settings.refresh();
    }

    @Override
    public void onChanged(String key) {
        state.onChanged(key);
    }
}
