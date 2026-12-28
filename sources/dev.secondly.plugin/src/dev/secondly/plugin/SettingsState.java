package dev.secondly.plugin;

import dev.nextgram.plugin.v1.PluginPreferences;

/** Live plugin switches shared between the settings screen and the formatter wrapper. */
final class SettingsState {
    static final String KEY_MESSAGE_SECONDS = "message_seconds";
    static final String KEY_ONLINE_SECONDS = "online_seconds";
    static final boolean DEFAULT_MESSAGE_SECONDS = true;
    static final boolean DEFAULT_ONLINE_SECONDS = false;

    private volatile boolean messageSeconds = DEFAULT_MESSAGE_SECONDS;
    private volatile boolean onlineSeconds = DEFAULT_ONLINE_SECONDS;

    void load(PluginPreferences preferences) {
        if (preferences == null) return;
        messageSeconds = preferences.getBoolean(KEY_MESSAGE_SECONDS, DEFAULT_MESSAGE_SECONDS);
        onlineSeconds = preferences.getBoolean(KEY_ONLINE_SECONDS, DEFAULT_ONLINE_SECONDS);
    }

    boolean messageSeconds() {
        return messageSeconds;
    }

    boolean onlineSeconds() {
        return onlineSeconds;
    }
}
