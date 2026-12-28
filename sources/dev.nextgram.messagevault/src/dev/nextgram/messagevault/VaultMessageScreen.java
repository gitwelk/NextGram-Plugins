package dev.nextgram.messagevault;

import static dev.nextgram.messagevault.VaultFormat.text;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.android.AndroidHost;
import dev.nextgram.plugin.v1.host.DeletedMessagesHost;
import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.DialogSpec;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

final class VaultMessageScreen extends AbstractSettingsScreen {

    private final GhostMessage message;
    private final String chatTitle;

    VaultMessageScreen(GhostMessage message, String chatTitle) {
        this.message = message;
        this.chatTitle = chatTitle;
    }

    @Override
    public CharSequence title() {
        return chatTitle;
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        SettingsSpec.Builder spec = SettingsSpec.builder()
                .section("details", text("Details", "Информация"))
                .buttonRow("sender",
                        text("Sender", "Отправитель"),
                        VaultFormat.senderLabel(message),
                        null,
                        IconRef.host("msg_folders_private"));

        String kind = VaultFormat.kindLabel(message);
        if (message.hasMedia() && message.mediaSize() > 0) {
            kind = kind + " · " + VaultFormat.formatBytes(message.mediaSize());
        }
        spec.buttonRow("kind",
                        text("Type", "Тип"),
                        kind,
                        null,
                        VaultFormat.hostIcon(message))
                .buttonRow("sent",
                        text("Sent", "Отправлено"),
                        VaultFormat.formatDateTime(message.date() * 1000L),
                        null,
                        IconRef.host("msg_recent"));

        if (message.deletedAt() > 0) {
            spec.buttonRow("deleted",
                    text("Deleted", "Удалено"),
                    VaultFormat.formatDateTime(message.deletedAt()),
                    null,
                    IconRef.host("msg_delete_auto"));
        }
        if (message.mediaName() != null && !message.mediaName().isEmpty()) {
            spec.buttonRow("file",
                    text("File", "Файл"),
                    message.mediaName(),
                    null,
                    IconRef.host("msg_filehq"));
        }

        String content = VaultFormat.messageContentText(message);
        if (content != null && !content.isEmpty()) {
            spec.section("content", text("Message", "Сообщение"))
                    .infoRow(content);
        }

        spec.section("actions", text("Actions", "Действия"));

        if (message.hasMedia()) {
            boolean playable = VaultFormat.isAudio(message) || VaultFormat.isVideo(message);
            spec.buttonRow("media",
                    playable ? text("Play media", "Воспроизвести") : text("Open media", "Открыть медиа"),
                    null,
                    ctx -> VaultMediaViewer.open(ctx, message, chatTitle),
                    VaultFormat.hostIcon(message));
        }

        if (content != null && !content.isEmpty()) {
            spec.buttonRow("copy",
                    text("Copy text", "Копировать текст"),
                    null,
                    ctx -> copyText(ctx, content),
                    IconRef.host("msg_copy"));
        }

        if (message.dialogId() != 0) {
            spec.buttonRow("open_chat",
                    text("Go to chat", "Перейти в чат"),
                    null,
                    ctx -> ctx.openChat(message.dialogId()),
                    IconRef.host("msg_openin"));

            boolean filteredHere = VaultArchiveState.dialogId() == message.dialogId();
            spec.buttonRow("filter_chat",
                    filteredHere
                            ? text("Show all chats", "Показать все чаты")
                            : text("Filter by this chat", "Только из этого чата"),
                    null,
                    ctx -> {
                        if (filteredHere) {
                            VaultArchiveState.clearChatFilter();
                        } else {
                            VaultArchiveState.setChatFilter(message.dialogId(), chatTitle);
                        }
                        ctx.close();
                    },
                    IconRef.host("msg_search"));
        }

        spec.buttonRow("delete",
                text("Delete from vault", "Удалить из хранилища"),
                null,
                this::confirmDelete,
                IconRef.host("msg_delete"));

        return spec.build();
    }

    private void copyText(SettingsContext context, String content) {
        try {
            Context androidContext = context.plugin().require(AndroidHost.class).themedContext();
            ClipboardManager clipboard = (ClipboardManager) androidContext
                    .getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("Message Vault", content));
                context.ui().showToast(text("Copied", "Скопировано"));
            }
        } catch (RuntimeException | LinkageError error) {
            context.ui().showToast(text("Could not copy text", "Не удалось скопировать текст"));
        }
    }

    private void confirmDelete(SettingsContext context) {
        DeletedMessagesHost host;
        try {
            host = context.plugin().require(DeletedMessagesHost.class);
        } catch (PermissionDeniedException | LinkageError unavailable) {
            return;
        }
        context.ui().showDialog(DialogSpec.builder()
                .title(text("Delete message?", "Удалить сообщение?"))
                .message(text("It will be permanently removed from the vault.",
                        "Оно будет навсегда удалено из хранилища."))
                .positive(text("Delete", "Удалить"), () ->
                        host.delete(message.account(), message.dialogId(), message.messageId())
                                .thenRun(() -> context.plugin().scheduler().runOnMain(() -> {
                                    context.ui().showToast(text("Deleted", "Удалено"));
                                    context.close();
                                })))
                .negative(text("Cancel", "Отмена"), null)
                .destructive(true)
                .build());
    }
}
