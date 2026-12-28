package dev.nextgram.speedboost;

import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.host.TransferSpeedHost;

final class SpeedBoostState {

    static final String KEY_DOWNLOAD_ENABLED = "download_enabled";
    static final String KEY_DOWNLOAD_LEVEL = "download_level";
    static final String KEY_UPLOAD_ENABLED = "upload_enabled";
    static final String KEY_UPLOAD_LEVEL = "upload_level";
    static final int DEFAULT_LEVEL = TransferSpeedHost.MAX_LEVEL;

    private final PluginPreferences preferences;
    private final TransferSpeedHost transferSpeed;

    SpeedBoostState(PluginPreferences preferences, TransferSpeedHost transferSpeed) {
        this.preferences = preferences;
        this.transferSpeed = transferSpeed;
    }

    void apply() {
        if (transferSpeed == null) {
            return;
        }
        transferSpeed.setDownloadBoostLevel(downloadLevel());
        transferSpeed.setDownloadBoostEnabled(downloadEnabled());
        transferSpeed.setUploadBoostLevel(uploadLevel());
        transferSpeed.setUploadBoostEnabled(uploadEnabled());
    }

    void onChanged(String key) {
        if (transferSpeed == null || key == null) {
            return;
        }
        switch (key) {
            case KEY_DOWNLOAD_ENABLED:
                preferences.apply();
                transferSpeed.setDownloadBoostEnabled(downloadEnabled());
                break;
            case KEY_DOWNLOAD_LEVEL: {
                int level = downloadLevel();
                if (preferences.getInt(KEY_DOWNLOAD_LEVEL, DEFAULT_LEVEL) != level) {
                    preferences.put(KEY_DOWNLOAD_LEVEL, level);
                }
                preferences.apply();
                transferSpeed.setDownloadBoostLevel(level);
                break;
            }
            case KEY_UPLOAD_ENABLED:
                preferences.apply();
                transferSpeed.setUploadBoostEnabled(uploadEnabled());
                break;
            case KEY_UPLOAD_LEVEL: {
                int level = uploadLevel();
                if (preferences.getInt(KEY_UPLOAD_LEVEL, DEFAULT_LEVEL) != level) {
                    preferences.put(KEY_UPLOAD_LEVEL, level);
                }
                preferences.apply();
                transferSpeed.setUploadBoostLevel(level);
                break;
            }
            default:
                break;
        }
    }

    void reset() {
        if (transferSpeed == null) {
            return;
        }
        transferSpeed.setDownloadBoostEnabled(false);
        transferSpeed.setDownloadBoostLevel(DEFAULT_LEVEL);
        transferSpeed.setUploadBoostEnabled(false);
        transferSpeed.setUploadBoostLevel(DEFAULT_LEVEL);
    }

    boolean isAvailable() {
        return transferSpeed != null;
    }

    boolean downloadEnabled() {
        return preferences.getBoolean(KEY_DOWNLOAD_ENABLED, false);
    }

    int downloadLevel() {
        return clamp(preferences.getInt(KEY_DOWNLOAD_LEVEL, DEFAULT_LEVEL));
    }

    boolean uploadEnabled() {
        return preferences.getBoolean(KEY_UPLOAD_ENABLED, false);
    }

    int uploadLevel() {
        return clamp(preferences.getInt(KEY_UPLOAD_LEVEL, DEFAULT_LEVEL));
    }

    private static int clamp(int level) {
        return Math.max(TransferSpeedHost.MIN_LEVEL, Math.min(TransferSpeedHost.MAX_LEVEL, level));
    }
}
