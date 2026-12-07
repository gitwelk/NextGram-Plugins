package dev.nextgram.messagevault;

import static dev.nextgram.messagevault.MessageVaultPlugin.text;

import java.util.Locale;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.android.AndroidHost;
import dev.nextgram.plugin.v1.host.DeletedMessagesHost;
import dev.nextgram.plugin.v1.host.GhostStats;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.DialogSpec;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

final class VaultSettings extends AbstractSettingsScreen {

    private SettingsContext context;

    @Override
    public CharSequence title() {
        return MessageVaultPlugin.TITLE;
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        this.context = context;
        SettingsSpec.Builder spec = SettingsSpec.builder()
                .section("vault", text("Deleted messages", "Удалённые сообщения"));
        DeletedMessagesHost host;
        try {
            host = context.plugin().require(DeletedMessagesHost.class);
        } catch (PermissionDeniedException denied) {
            return spec.infoRow(text(
                    "Grant the Deleted messages permission to keep removed messages.",
                    "Разрешите доступ к удалённым сообщениям, чтобы сохранять их.")).build();
        } catch (LinkageError unsupported) {
            return spec.infoRow(text(
                    "Update NextGram to a build with the deleted message vault.",
                    "Обновите NextGram до сборки с хранилищем удалённых сообщений.")).build();
        }

        PluginPreferences prefs = context.preferences();
        GhostStats stats = host.stats();
        spec.switchRow(MessageVaultPlugin.ENABLED,
                        text("Save deleted messages", "Сохранять удалённые сообщения"), true)
                .sliderRow(MessageVaultPlugin.OPACITY,
                        text("Deleted message opacity", "Прозрачность удалённого сообщения"),
                        20, MessageVaultPlugin.DEFAULT_OPACITY, 100)
                .selectorRow(MessageVaultPlugin.ICON,
                        text("Marker icon", "Иконка-маркер"),
                        MessageVaultPlugin.CROSS,
                        MessageVaultPlugin.CROSS, MessageVaultPlugin.EYE, MessageVaultPlugin.TRASH)
                .selectorRow(MessageVaultPlugin.RETENTION,
                        text("Delete after", "Удалять через"),
                        MessageVaultPlugin.DAYS_30,
                        MessageVaultPlugin.OFF, MessageVaultPlugin.DAYS_7,
                        MessageVaultPlugin.DAYS_30, MessageVaultPlugin.DAYS_90,
                        MessageVaultPlugin.DAYS_365)
                .numberRow(MessageVaultPlugin.MAX_MB,
                        text("Maximum vault size, MB", "Максимальный размер, МБ"),
                        MessageVaultPlugin.DEFAULT_MAX_MB)
                .infoRow(text("0 MB means no size limit. Oldest messages are removed first.",
                        "0 МБ — без ограничения размера. Сначала удаляются самые старые."))
                .infoRow(text(
                        String.format(Locale.US, "Stored: %d messages, %s",
                                stats.count(), formatBytes(stats.bytes())),
                        String.format(Locale.US, "Сохранено: %d сообщений, %s",
                                stats.count(), formatBytes(stats.bytes()))))
                .buttonRow("open", text("Saved deleted messages", "Сохранённые удалённые сообщения"),
                        VaultSettings::openArchive)
                .buttonRow("clear", text("Clear vault", "Очистить хранилище"), VaultSettings::clear)
                .infoRow(text(
                        "Deleted messages stay in the chat with reduced opacity. Media is kept only when it was already downloaded.",
                        "Удалённые сообщения остаются в чате полупрозрачными. Медиа сохраняется, если оно уже было загружено."));
        if (!prefs.getBoolean(MessageVaultPlugin.ENABLED, true)) {
            spec.infoRow(text("Saving is off; existing entries remain until you clear them.",
                    "Сохранение выключено; старые записи остаются до очистки."));
        }
        return spec.build();
    }

    @Override
    public void onChanged(String key) {
        if (context == null) {
            return;
        }
        MessageVaultPlugin.apply(context.plugin());
    }

    private static void openArchive(SettingsContext context) {
        try {
            context.plugin().require(AndroidHost.class).openScreen(new VaultArchiveScreen());
        } catch (PermissionDeniedException | LinkageError unavailable) {
            context.ui().showToast(text(
                    "The archive screen is not available in this build.",
                    "Экран архива недоступен в этой сборке."));
        }
    }

    private static void clear(SettingsContext context) {
        DeletedMessagesHost host;
        try {
            host = context.plugin().require(DeletedMessagesHost.class);
        } catch (PermissionDeniedException | LinkageError unavailable) {
            return;
        }
        context.ui().showDialog(DialogSpec.builder()
                .title(text("Clear vault?", "Очистить хранилище?"))
                .message(text("Every saved deleted message and its media will be removed.",
                        "Все сохранённые удалённые сообщения и медиа будут удалены."))
                .positive(text("Clear", "Очистить"), () -> host.clear().thenRun(() ->
                        context.plugin().scheduler().runOnMain(() ->
                                context.ui().showToast(text("Vault cleared", "Хранилище очищено")))))
                .negative(text("Cancel", "Отмена"), null)
                .destructive(true)
                .build());
    }

    static String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024L * 1024L) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024f);
        }
        if (bytes < 1024L * 1024L * 1024L) {
            return String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f));
        }
        return String.format(Locale.US, "%.2f GB", bytes / (1024f * 1024f * 1024f));
    }
}
