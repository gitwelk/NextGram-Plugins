package dev.nextgram.sesame;

import java.util.Collections;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.capabilities.CopyRequest;
import dev.nextgram.plugin.v1.host.ProtectedContentHost;
import dev.nextgram.plugin.v1.host.SavedMedia;
import dev.nextgram.plugin.v1.snapshots.MessageKind;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.MessageAction;
import dev.nextgram.plugin.v1.ui.MessageActionContext;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class SesamePlugin extends AbstractNextGramPlugin {

    static final String UNLOCK_ENABLED = "unlock_enabled";
    static final String SAVE_ENABLED = "save_enabled";
    static final String COPY_ENABLED = "copy_enabled";
    static final String SILENT = "silent";

    static final boolean DEFAULT_UNLOCK_ENABLED = true;

    private PluginContext context;
    private ProtectedContentHost host;

    @Override
    public void onLoad(PluginContext context) {
        this.context = context;
        try {
            host = context.require(ProtectedContentHost.class);
        } catch (PermissionDeniedException | LinkageError unavailable) {
            host = null;
        }
        context.contributions().addSettingsEntry(SettingsEntry.builder("main")
                .title(LocalizedText.of(Strings.title()))
                .subtitle(LocalizedText.of(Strings.subtitle()))
                .icon(IconRef.asset("assets/icon.png"))
                .screen(SesameSettings::new)
                .build());
        apply(context);
        if (host == null) {
            return;
        }
        try {
            context.contributions().addMessageAction(MessageAction.builder("save")
                    .title(LocalizedText.of(Strings.saveAction()))
                    .icon(IconRef.host("msg_gallery"))
                    .permission(Permissions.PROTECTED_CONTENT)
                    .visible(message -> visible(message, true))
                    .handler(this::save)
                    .build());
            context.contributions().addMessageAction(MessageAction.builder("copy")
                    .title(LocalizedText.of(Strings.copyAction()))
                    .icon(IconRef.host("msg_forward"))
                    .permission(Permissions.PROTECTED_CONTENT)
                    .visible(message -> visible(message, false))
                    .handler(this::copy)
                    .build());
        } catch (PermissionDeniedException | LinkageError unavailable) {
            host = null;
        }
    }

    @Override
    public void onStart() {
        apply(context);
    }

    @Override
    public void onUnload() {
        context = null;
        host = null;
    }

    static void apply(PluginContext context) {
        if (context == null) {
            return;
        }
        try {
            ProtectedContentHost protectedContent = context.require(ProtectedContentHost.class);
            boolean unlock = context.storage().global().getBoolean(UNLOCK_ENABLED, DEFAULT_UNLOCK_ENABLED);
            protectedContent.setUnlockEnabled(unlock);
        } catch (PermissionDeniedException | LinkageError unavailable) {
        }
    }

    private boolean visible(MessageSnapshot message, boolean saveOnly) {
        if (host == null || context == null || message == null || message.secret()) {
            return false;
        }
        if (message.messageId() <= 0 || !enabled(saveOnly ? SAVE_ENABLED : COPY_ENABLED)) {
            return false;
        }
        if (!hasContent(message.kind(), saveOnly)) {
            return false;
        }
        try {
            return host.isProtectedMessage(
                    message.account(), message.dialogId(), message.messageId());
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    private void save(MessageActionContext action, MessageSnapshot message) {
        if (host == null || message == null) {
            action.ui().showToast(Strings.unavailable());
            return;
        }
        CompletableFuture<SavedMedia> save;
        try {
            save = host.saveMedia(message.account(), message.dialogId(), message.messageId());
        } catch (RuntimeException unavailable) {
            action.ui().showToast(Strings.unavailable());
            return;
        }
        save.whenComplete((saved, error) -> runOnMain(() -> {
            if (error != null) {
                action.ui().showToast(Strings.saveFailed());
            } else {
                action.ui().showBulletin(Strings.saved());
            }
        }));
    }

    private void copy(MessageActionContext action, MessageSnapshot message) {
        if (host == null || message == null) {
            action.ui().showToast(Strings.unavailable());
            return;
        }
        boolean silent = action.plugin().storage().global().getBoolean(SILENT, false);
        CompletableFuture<Long> destination;
        try {
            destination = action.ui().pickChat(message.account(), Strings.pickChatTitle());
        } catch (RuntimeException unavailable) {
            action.ui().showToast(Strings.unavailable());
            return;
        }
        destination
                .thenCompose(selected -> {
                    if (selected == null || selected == 0) {
                        return CompletableFuture.completedFuture(Collections.emptyList());
                    }
                    if (selected == message.dialogId()) {
                        action.plugin().scheduler().runOnMain(() -> action.ui().showToast(Strings.sameChat()));
                        return CompletableFuture.completedFuture(Collections.emptyList());
                    }
                    return host.copyMessages(CopyRequest.builder()
                            .account(message.account())
                            .fromDialogId(message.dialogId())
                            .toDialogId(selected)
                            .messageIds(new int[]{message.messageId()})
                            .silent(silent)
                            .build());
                })
                .whenComplete((sent, error) -> action.plugin().scheduler().runOnMain(() -> {
                    if (error != null) {
                        action.ui().showToast(Strings.copyFailed());
                    } else if (sent != null && !sent.isEmpty()) {
                        action.ui().showBulletin(Strings.copied());
                    }
                }));
    }

    private boolean enabled(String key) {
        return context != null && context.storage().global().getBoolean(key, true);
    }

    private void runOnMain(Runnable task) {
        PluginContext current = context;
        if (current != null) {
            current.scheduler().runOnMain(task);
        }
    }

    private static boolean hasContent(MessageKind kind, boolean saveOnly) {
        switch (kind) {
            case PHOTO:
            case VIDEO:
            case FILE:
            case VOICE:
            case STICKER:
            case GIF:
                return true;
            case TEXT:
            case LOCATION:
                return !saveOnly;
            default:
                return false;
        }
    }
}
