package dev.nextgram.messagevault;

import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.snapshots.MessageKind;

final class VaultArchiveState {

    static final int INITIAL_LIMIT = 50;
    static final int PAGE_STEP = 50;

    enum Filter {
        ALL,
        TEXT,
        MEDIA,
        VOICE,
        FILES,
        STICKERS;

        String label() {
            switch (this) {
                case TEXT:
                    return VaultFormat.text("Text", "Текст");
                case MEDIA:
                    return VaultFormat.text("Media", "Медиа");
                case VOICE:
                    return VaultFormat.text("Voice", "Голосовые");
                case FILES:
                    return VaultFormat.text("Files", "Файлы");
                case STICKERS:
                    return VaultFormat.text("Stickers", "Стикеры");
                default:
                    return VaultFormat.text("All", "Все");
            }
        }

        boolean matches(GhostMessage message) {
            switch (this) {
                case TEXT:
                    return !message.hasMedia()
                            && message.kind() != MessageKind.STICKER
                            && message.kind() != MessageKind.VOICE
                            && message.kind() != MessageKind.PHOTO
                            && message.kind() != MessageKind.VIDEO
                            && message.kind() != MessageKind.GIF;
                case MEDIA:
                    return message.kind() == MessageKind.PHOTO
                            || message.kind() == MessageKind.VIDEO
                            || message.kind() == MessageKind.GIF
                            || VaultFormat.isRoundVideo(message)
                            || VaultFormat.isVideo(message);
                case VOICE:
                    return message.kind() == MessageKind.VOICE || VaultFormat.isAudio(message);
                case FILES:
                    return message.kind() == MessageKind.FILE
                            && !VaultFormat.isAudio(message)
                            && !VaultFormat.isVideo(message)
                            && !VaultFormat.isImage(message);
                case STICKERS:
                    return message.kind() == MessageKind.STICKER;
                default:
                    return true;
            }
        }
    }

    private static String query = "";
    private static Filter filter = Filter.ALL;
    private static long dialogId;
    private static String dialogTitle = "";
    private static int limit = INITIAL_LIMIT;

    private VaultArchiveState() {
    }

    static String query() {
        return query;
    }

    static void setQuery(String value) {
        query = value != null ? value.trim() : "";
        limit = INITIAL_LIMIT;
    }

    static Filter filter() {
        return filter;
    }

    static void setFilter(Filter value) {
        filter = value != null ? value : Filter.ALL;
        limit = INITIAL_LIMIT;
    }

    static long dialogId() {
        return dialogId;
    }

    static String dialogTitle() {
        return dialogTitle;
    }

    static void setChatFilter(long id, String title) {
        dialogId = id;
        dialogTitle = id != 0 && title != null ? title : "";
        limit = INITIAL_LIMIT;
    }

    static void clearChatFilter() {
        dialogId = 0;
        dialogTitle = "";
        limit = INITIAL_LIMIT;
    }

    static int limit() {
        return limit;
    }

    static void expandLimit() {
        limit += PAGE_STEP;
    }

    static boolean hasActiveFilters() {
        return filter != Filter.ALL || dialogId != 0 || !query.isEmpty();
    }

    static void resetFilters() {
        query = "";
        filter = Filter.ALL;
        dialogId = 0;
        dialogTitle = "";
        limit = INITIAL_LIMIT;
    }
}
