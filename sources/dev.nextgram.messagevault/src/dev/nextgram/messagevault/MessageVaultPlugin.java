package dev.nextgram.messagevault;

import java.util.Locale;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.Cancellable;
import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.host.DeletedMessagesHost;
import dev.nextgram.plugin.v1.host.GhostConfig;
import dev.nextgram.plugin.v1.host.GhostIcon;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class MessageVaultPlugin extends AbstractNextGramPlugin {

    static final String TITLE = "Message Vault";
    static final String ENABLED = "enabled";
    static final String OPACITY = "opacity";
    static final String ICON = "icon";
    static final String RETENTION = "retention";
    static final String MAX_MB = "max_mb";

    static final String CROSS = "Cross";
    static final String EYE = "Eye";
    static final String TRASH = "Trash";

    static final String OFF = "Off";
    static final String DAYS_7 = "7 days";
    static final String DAYS_30 = "30 days";
    static final String DAYS_90 = "90 days";
    static final String DAYS_365 = "365 days";

    static final int DEFAULT_OPACITY = 45;
    static final int DEFAULT_RETENTION = 30;
    static final int DEFAULT_MAX_MB = 256;

    private PluginContext context;
    private Cancellable pruneTask;

    @Override
    public void onLoad(PluginContext context) {
        this.context = context;
        context.contributions().addSettingsEntry(SettingsEntry.builder("main")
                .title(LocalizedText.of(TITLE))
                .subtitle(LocalizedText.of(text(
                        "Keep deleted messages and media",
                        "Сохраняет удалённые сообщения и медиа")))
                .icon(IconRef.asset("assets/icon.png"))
                .screen(VaultSettings::new)
                .build());
    }

    @Override
    public void onStart() {
        apply(context);
        if (context != null) {
            pruneTask = context.scheduler().schedulePeriodic(
                    () -> apply(context), 15 * 60_000L, 6 * 60 * 60_000L);
        }
    }

    @Override
    public void onStop() {
        if (pruneTask != null) {
            pruneTask.cancel();
            pruneTask = null;
        }
    }

    @Override
    public void onUnload() {
        onStop();
        context = null;
    }

    static void apply(PluginContext context) {
        if (context == null) {
            return;
        }
        DeletedMessagesHost host;
        try {
            host = context.require(DeletedMessagesHost.class);
        } catch (PermissionDeniedException | LinkageError unavailable) {
            return;
        }
        PluginPreferences prefs = context.storage().global();
        host.configure(GhostConfig.builder()
                .enabled(prefs.getBoolean(ENABLED, true))
                .opacityPercent(bounded(prefs, OPACITY, DEFAULT_OPACITY, GhostConfig.MIN_OPACITY, GhostConfig.MAX_OPACITY))
                .icon(icon(prefs.getString(ICON, CROSS)))
                .retentionDays(retentionDays(prefs.getString(RETENTION, DAYS_30)))
                .maxBytes(maxBytes(prefs.getInt(MAX_MB, DEFAULT_MAX_MB)))
                .build());
    }

    private static int bounded(PluginPreferences prefs, String key, int fallback, int min, int max) {
        int value = prefs.getInt(key, fallback);
        int bounded = Math.max(min, Math.min(max, value));
        if (bounded != value) {
            prefs.put(key, bounded);
        }
        return bounded;
    }

    private static long maxBytes(int megabytes) {
        if (megabytes <= 0) {
            return 0;
        }
        int bounded = Math.min(2048, megabytes);
        return bounded * 1024L * 1024L;
    }

    static GhostIcon icon(String value) {
        if (EYE.equals(value)) {
            return GhostIcon.EYE;
        }
        if (TRASH.equals(value)) {
            return GhostIcon.TRASH;
        }
        return GhostIcon.CROSS;
    }

    static int retentionDays(String value) {
        if (OFF.equals(value)) {
            return 0;
        }
        if (DAYS_7.equals(value)) {
            return 7;
        }
        if (DAYS_90.equals(value)) {
            return 90;
        }
        if (DAYS_365.equals(value)) {
            return 365;
        }
        return DEFAULT_RETENTION;
    }

    static String text(String english, String russian) {
        return "ru".equals(Locale.getDefault().getLanguage()) ? russian : english;
    }
}
