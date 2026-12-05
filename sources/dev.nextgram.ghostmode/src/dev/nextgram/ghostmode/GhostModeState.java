package dev.nextgram.ghostmode;

import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.host.PrivacyHost;

final class GhostModeState {

    static final String KEY_PRESENCE = "presence";
    static final String KEY_PRESENCE_CODE = "presence_code";
    static final String KEY_HIDE_TYPING = "hide_typing";
    static final String KEY_HIDE_READ_RECEIPTS = "hide_read_receipts";
    static final String KEY_HIDE_STORY_VIEWS = "hide_story_views";
    static final String KEY_QUICK_OFFLINE = "quick_offline";
    static final String KEY_SEND_DELAY = "send_delay";

    private final PluginPreferences preferences;
    private final PrivacyHost privacy;

    GhostModeState(PluginPreferences preferences, PrivacyHost privacy) {
        this.preferences = preferences;
        this.privacy = privacy;
    }

    void apply() {
        if (privacy == null) {
            return;
        }
        syncTypingWithPresence();
        privacy.setPresenceMode(presenceMode());
        privacy.setHideTyping(hideTyping());
        privacy.setHideReadReceipts(hideReadReceipts());
        privacy.setHideStoryViews(hideStoryViews());
        privacy.setSendDelaySeconds(sendDelay());
    }

    void onChanged(String key) {
        if (privacy == null || key == null) {
            return;
        }
        switch (key) {
            case KEY_PRESENCE:
                int mode = Strings.presenceCode(
                        preferences.getString(KEY_PRESENCE, Strings.presenceNormal()));
                preferences.put(KEY_PRESENCE_CODE, mode);
                preferences.apply();
                syncTypingWithPresence();
                privacy.setPresenceMode(mode);
                privacy.setHideTyping(hideTyping());
                break;
            case KEY_HIDE_TYPING:
                if (!preferences.getBoolean(KEY_HIDE_TYPING, false)) {
                    syncTypingWithPresence();
                }
                privacy.setHideTyping(hideTyping());
                break;
            case KEY_HIDE_READ_RECEIPTS:
                privacy.setHideReadReceipts(hideReadReceipts());
                break;
            case KEY_HIDE_STORY_VIEWS:
                privacy.setHideStoryViews(hideStoryViews());
                break;
            case KEY_SEND_DELAY:
                int seconds = sendDelay();
                if (preferences.getInt(KEY_SEND_DELAY, 0) != seconds) {
                    preferences.put(KEY_SEND_DELAY, seconds);
                    preferences.apply();
                }
                privacy.setSendDelaySeconds(seconds);
                break;
            default:
                break;
        }
    }

    private void syncTypingWithPresence() {
        if (presenceMode() == PrivacyHost.PRESENCE_INVISIBLE
                && !preferences.getBoolean(KEY_HIDE_TYPING, false)) {
            preferences.put(KEY_HIDE_TYPING, true);
            preferences.apply();
        }
    }

    void applyPresence() {
        if (privacy != null) {
            privacy.setPresenceMode(presenceMode());
        }
    }

    boolean quickOffline() {
        return preferences.getBoolean(KEY_QUICK_OFFLINE, false);
    }

    void goOfflineNow() {
        if (privacy != null) {
            privacy.goOfflineNow();
        }
    }

    void reset() {
        if (privacy == null) {
            return;
        }
        privacy.setPresenceMode(PrivacyHost.PRESENCE_NORMAL);
        privacy.setHideTyping(false);
        privacy.setHideReadReceipts(false);
        privacy.setHideStoryViews(false);
        privacy.setSendDelaySeconds(0);
    }

    boolean isAvailable() {
        return privacy != null;
    }

    boolean hideTyping() {
        return preferences.getBoolean(KEY_HIDE_TYPING, false);
    }

    boolean hideReadReceipts() {
        return preferences.getBoolean(KEY_HIDE_READ_RECEIPTS, false);
    }

    boolean hideStoryViews() {
        return preferences.getBoolean(KEY_HIDE_STORY_VIEWS, false);
    }

    int presenceMode() {
        return preferences.getInt(KEY_PRESENCE_CODE, PrivacyHost.PRESENCE_NORMAL);
    }

    int sendDelay() {
        return Math.max(0, Math.min(
                PrivacyHost.MAX_SEND_DELAY_SECONDS,
                preferences.getInt(KEY_SEND_DELAY, 0)));
    }
}
