package dev.nextgram.messagevault;

import static dev.nextgram.messagevault.VaultFormat.text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.host.DeletedMessagesHost;
import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.host.GhostStats;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.DialogSpec;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

final class VaultArchiveScreen extends AbstractSettingsScreen {

    private static final int BATCH_SIZE = 100;
    private static final int MAX_SCAN_ROWS = 1000;

    @Override
    public CharSequence title() {
        return text("Deleted messages", "Удалённые сообщения");
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        SettingsSpec.Builder spec = SettingsSpec.builder();
        PluginContext plugin = context.plugin();
        DeletedMessagesHost host;
        try {
            host = plugin.require(DeletedMessagesHost.class);
        } catch (PermissionDeniedException | LinkageError unavailable) {
            return spec.infoRow(text(
                    "The deleted message vault is unavailable.",
                    "Хранилище удалённых сообщений недоступно.")).build();
        }

        int account;
        try {
            account = plugin.accounts().current();
        } catch (PermissionDeniedException | LinkageError unavailable) {
            return spec.infoRow(text(
                    "Grant the Accounts list permission to browse deleted messages.",
                    "Разрешите доступ к списку аккаунтов, чтобы просматривать удалённые сообщения.")).build();
        }
        if (account < 0) {
            return spec.infoRow(text(
                    "Open a Telegram account and try again.",
                    "Откройте аккаунт Telegram и попробуйте снова.")).build();
        }

        GhostStats stats = safeStats(host);
        String query = VaultArchiveState.query();
        VaultArchiveState.Filter filter = VaultArchiveState.filter();
        long dialogId = VaultArchiveState.dialogId();
        String dialogTitle = VaultArchiveState.dialogTitle();

        spec.section("filters", text("Filters", "Фильтры"))
                .buttonRow("search",
                        text("Search", "Поиск"),
                        query.isEmpty() ? text("All messages", "Все сообщения") : query,
                        VaultArchiveScreen::openSearch,
                        IconRef.host("msg_search"))
                .buttonRow("category",
                        text("Type", "Тип"),
                        filter.label(),
                        VaultArchiveScreen::openCategoryPicker,
                        IconRef.host("msg_folders"))
                .buttonRow("chat",
                        text("Chat", "Чат"),
                        dialogId == 0 ? text("All chats", "Все чаты") : dialogTitle,
                        ctx -> openChatFilter(ctx, account),
                        IconRef.host("msg_discuss"));

        if (VaultArchiveState.hasActiveFilters()) {
            spec.buttonRow("reset",
                    text("Reset filters", "Сбросить фильтры"),
                    null,
                    ctx -> {
                        VaultArchiveState.resetFilters();
                        ctx.refresh();
                    },
                    IconRef.host("msg_clear"));
        }

        FetchResult result = fetchMessages(host, account, query, filter, dialogId, VaultArchiveState.limit());
        Map<Long, String> titles = new HashMap<>();

        if (result.messages.isEmpty()) {
            spec.section("messages", text("Messages", "Сообщения"))
                    .infoRow(VaultArchiveState.hasActiveFilters()
                            ? text("Nothing found. Try a different filter or search query.",
                                    "Ничего не найдено. Попробуйте другой фильтр или поисковый запрос.")
                            : text("No deleted messages yet. Deleted messages and already downloaded media will appear here automatically.",
                                    "Здесь пока пусто. Удалённые сообщения и уже загруженные медиа появятся здесь автоматически."));
        } else {
            String currentDayKey = null;
            for (GhostMessage message : result.messages) {
                String dayKey = VaultFormat.dayKey(message.date());
                if (!dayKey.equals(currentDayKey)) {
                    spec.section("day_" + dayKey, VaultFormat.formatDayHeader(message.date()));
                    currentDayKey = dayKey;
                }
                long msgDialogId = message.dialogId();
                String chatTitle = titles.get(msgDialogId);
                if (chatTitle == null) {
                    chatTitle = VaultFormat.lookupDialogTitle(plugin, account, msgDialogId);
                    titles.put(msgDialogId, chatTitle);
                }
                String finalTitle = chatTitle;
                String key = "msg_" + msgDialogId + "_" + message.messageId();
                spec.screenRow(key,
                        chatTitle,
                        VaultFormat.previewSubtitle(message, chatTitle),
                        () -> new VaultMessageScreen(message, finalTitle),
                        VaultFormat.hostIcon(message));
            }
        }

        if (result.hasMore || !result.messages.isEmpty() || (stats != null && stats.count() > 0)) {
            spec.section("manage", text("Vault", "Хранилище"));
            if (result.hasMore) {
                spec.buttonRow("load_more",
                        text("Load more", "Загрузить ещё"),
                        null,
                        ctx -> {
                            VaultArchiveState.expandLimit();
                            ctx.refresh();
                        },
                        IconRef.host("msg_download"));
            }
            if (!result.messages.isEmpty() || (stats != null && stats.count() > 0)) {
                spec.buttonRow("clear",
                        text("Clear vault", "Очистить хранилище"),
                        null,
                        ctx -> confirmClear(ctx, host),
                        IconRef.host("msg_delete"));
            }
        }

        if (stats != null) {
            String footer = VaultArchiveState.hasActiveFilters()
                    ? text("Shown: ", "Показано: ") + VaultFormat.pluralMessages(result.messages.size())
                    : text("Stored: ", "Сохранено: ") + VaultFormat.pluralMessages(stats.count())
                            + " · " + VaultFormat.formatBytes(stats.bytes());
            spec.infoRow(footer);
        }

        return spec.build();
    }

    private static FetchResult fetchMessages(
            DeletedMessagesHost host,
            int account,
            String query,
            VaultArchiveState.Filter filter,
            long dialogId,
            int targetLimit
    ) {
        List<GhostMessage> matched = new ArrayList<>();
        int offset = 0;
        int scanned = 0;
        boolean hasMore = false;

        while (matched.size() < targetLimit && scanned < MAX_SCAN_ROWS) {
            List<GhostMessage> batch;
            try {
                batch = query.isEmpty()
                        ? host.list(account, dialogId, offset, BATCH_SIZE)
                        : host.search(account, query, offset, BATCH_SIZE);
            } catch (RuntimeException error) {
                batch = Collections.emptyList();
            }
            if (batch.isEmpty()) {
                hasMore = false;
                break;
            }
            offset += batch.size();
            scanned += batch.size();
            for (GhostMessage message : batch) {
                if (dialogId != 0 && message.dialogId() != dialogId) {
                    continue;
                }
                if (filter.matches(message)) {
                    matched.add(message);
                    if (matched.size() >= targetLimit) {
                        hasMore = true;
                        break;
                    }
                }
            }
            if (batch.size() < BATCH_SIZE) {
                break;
            }
            if (matched.size() < targetLimit && scanned >= MAX_SCAN_ROWS) {
                hasMore = true;
            }
        }
        return new FetchResult(matched, hasMore);
    }

    private static GhostStats safeStats(DeletedMessagesHost host) {
        try {
            return host.stats();
        } catch (RuntimeException error) {
            return null;
        }
    }

    private static void openSearch(SettingsContext context) {
        context.ui().showInputDialog(
                text("Search messages", "Поиск сообщений"),
                text("Enter text or leave empty to show all messages.",
                        "Введите текст или оставьте поле пустым, чтобы показать все сообщения."),
                VaultArchiveState.query(),
                text("Search…", "Поиск…"),
                text("Search", "Найти"),
                text("Cancel", "Отмена")
        ).thenAccept(value -> {
            if (value == null) {
                return;
            }
            VaultArchiveState.setQuery(value);
            context.refresh();
        });
    }

    private static void openCategoryPicker(SettingsContext context) {
        VaultArchiveState.Filter[] filters = VaultArchiveState.Filter.values();
        List<CharSequence> labels = new ArrayList<>(filters.length);
        int selected = 0;
        VaultArchiveState.Filter current = VaultArchiveState.filter();
        for (int i = 0; i < filters.length; i++) {
            labels.add(filters[i].label());
            if (filters[i] == current) {
                selected = i;
            }
        }
        context.ui().showSingleChoiceDialog(
                text("Message type", "Тип сообщений"),
                labels,
                selected
        ).thenAccept(index -> {
            if (index < 0 || index >= filters.length) {
                return;
            }
            VaultArchiveState.setFilter(filters[index]);
            context.refresh();
        });
    }

    private static void openChatFilter(SettingsContext context, int account) {
        if (VaultArchiveState.dialogId() != 0) {
            List<CharSequence> actions = Arrays.asList(
                    text("Choose another chat", "Выбрать другой чат"),
                    text("Show all chats", "Показать все чаты"));
            context.ui().showSingleChoiceDialog(
                    text("Chat filter", "Фильтр по чату"),
                    actions,
                    0
            ).thenAccept(index -> {
                if (index == 0) {
                    pickChat(context, account);
                } else if (index == 1) {
                    VaultArchiveState.clearChatFilter();
                    context.refresh();
                }
            });
            return;
        }
        pickChat(context, account);
    }

    private static void pickChat(SettingsContext context, int account) {
        context.ui().pickChat(account, text("Select chat", "Выберите чат"))
                .thenAccept(dialogId -> {
                    if (dialogId == null || dialogId == 0) {
                        return;
                    }
                    String title = VaultFormat.lookupDialogTitle(context.plugin(), account, dialogId);
                    VaultArchiveState.setChatFilter(dialogId, title);
                    context.refresh();
                });
    }

    private static void confirmClear(SettingsContext context, DeletedMessagesHost host) {
        context.ui().showDialog(DialogSpec.builder()
                .title(text("Clear vault?", "Очистить хранилище?"))
                .message(text("Every saved deleted message and its media will be removed.",
                        "Все сохранённые удалённые сообщения и медиа будут удалены."))
                .positive(text("Clear", "Очистить"), () -> host.clear().thenRun(() ->
                        context.plugin().scheduler().runOnMain(() -> {
                            VaultArchiveState.resetFilters();
                            context.ui().showToast(text("Vault cleared", "Хранилище очищено"));
                            context.refresh();
                        })))
                .negative(text("Cancel", "Отмена"), null)
                .destructive(true)
                .build());
    }

    private static final class FetchResult {
        final List<GhostMessage> messages;
        final boolean hasMore;

        FetchResult(List<GhostMessage> messages, boolean hasMore) {
            this.messages = messages;
            this.hasMore = hasMore;
        }
    }
}
