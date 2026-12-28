package dev.nextgram.messagevault;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;
import dev.nextgram.plugin.v1.snapshots.MessageKind;
import dev.nextgram.plugin.v1.ui.IconRef;

final class VaultFormat {

    private static final int PREVIEW_LIMIT = 120;

    private VaultFormat() {
    }

    static boolean isRussian() {
        return "ru".equals(Locale.getDefault().getLanguage());
    }

    static String text(String english, String russian) {
        return isRussian() ? russian : english;
    }

    static String pluralMessages(int count) {
        if (!isRussian()) {
            return count == 1 ? "1 message" : count + " messages";
        }
        int mod100 = Math.abs(count) % 100;
        int mod10 = mod100 % 10;
        if (mod100 >= 11 && mod100 <= 14) {
            return count + " сообщений";
        }
        if (mod10 == 1) {
            return count + " сообщение";
        }
        if (mod10 >= 2 && mod10 <= 4) {
            return count + " сообщения";
        }
        return count + " сообщений";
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

    static String formatDuration(int milliseconds) {
        int totalSeconds = Math.max(0, milliseconds / 1000);
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format(Locale.US, "%d:%02d", minutes, seconds);
    }

    static String formatTime(long epochSeconds) {
        SimpleDateFormat fmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
        return fmt.format(new Date(epochSeconds * 1000L));
    }

    static String formatDateTime(long epochMillis) {
        SimpleDateFormat fmt = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
        return fmt.format(new Date(epochMillis));
    }

    static String dayKey(long epochSeconds) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(epochSeconds * 1000L);
        return cal.get(Calendar.YEAR) + "-" + cal.get(Calendar.DAY_OF_YEAR);
    }

    static String formatDayHeader(long epochSeconds) {
        Calendar now = Calendar.getInstance();
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(epochSeconds * 1000L);

        if (sameDay(now, target)) {
            return text("Today", "Сегодня");
        }
        now.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(now, target)) {
            return text("Yesterday", "Вчера");
        }
        now.add(Calendar.DAY_OF_YEAR, 1);
        String pattern = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
                ? (isRussian() ? "d MMMM" : "MMMM d")
                : (isRussian() ? "d MMMM yyyy" : "MMMM d, yyyy");
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(target.getTime());
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    static String kindLabel(GhostMessage message) {
        if (isRoundVideo(message)) {
            return text("Video note", "Кружок");
        }
        return kindLabel(message.kind());
    }

    static String kindLabel(MessageKind kind) {
        switch (kind) {
            case PHOTO:
                return text("Photo", "Фото");
            case VIDEO:
                return text("Video", "Видео");
            case GIF:
                return "GIF";
            case STICKER:
                return text("Sticker", "Стикер");
            case VOICE:
                return text("Voice", "Голосовое");
            case FILE:
                return text("File", "Файл");
            case LOCATION:
                return text("Location", "Геопозиция");
            case CONTACT:
                return text("Contact", "Контакт");
            case POLL:
                return text("Poll", "Опрос");
            default:
                return text("Message", "Сообщение");
        }
    }

    static IconRef hostIcon(GhostMessage message) {
        if (isAudio(message)) {
            return IconRef.host("msg_voice_unmuted");
        }
        if (message.kind() == MessageKind.GIF) {
            return IconRef.host("msg_gif");
        }
        if (isVideo(message)) {
            return IconRef.host("msg_video");
        }
        if (message.kind() == MessageKind.STICKER) {
            return IconRef.host("msg_sticker");
        }
        if (message.kind() == MessageKind.PHOTO || isImage(message)) {
            return IconRef.host("msg_photos");
        }
        if (message.kind() == MessageKind.FILE) {
            return IconRef.host("msg_filehq");
        }
        return IconRef.host("msg_message");
    }

    static String messageContentText(GhostMessage message) {
        if (message.text() != null && !message.text().isEmpty()) {
            return message.text();
        }
        if (message.caption() != null && !message.caption().isEmpty()) {
            return message.caption();
        }
        return null;
    }

    static String senderLabel(GhostMessage message) {
        if (message.outgoing()) {
            return text("You", "Вы");
        }
        if (message.senderName() != null && !message.senderName().isEmpty()) {
            return message.senderName();
        }
        return String.valueOf(message.senderId());
    }

    static String previewSubtitle(GhostMessage message, String chatTitle) {
        StringBuilder sb = new StringBuilder();
        sb.append(formatTime(message.date()));

        String sender = message.outgoing() ? text("You", "Вы") : message.senderName();
        if (sender != null && !sender.isEmpty() && (message.outgoing() || !sender.equals(chatTitle))) {
            sb.append(" · ").append(sender).append(": ");
        } else {
            sb.append(" · ");
        }

        String content = messageContentText(message);
        if (message.hasMedia()) {
            if (message.kind() == MessageKind.FILE
                    && message.mediaName() != null
                    && !message.mediaName().isEmpty()) {
                sb.append(message.mediaName());
            } else {
                sb.append(kindLabel(message));
            }
            if (content == null || content.isEmpty()) {
                if (message.mediaSize() > 0) {
                    sb.append(" · ").append(formatBytes(message.mediaSize()));
                }
            } else {
                sb.append(", ").append(flatten(content));
            }
        } else if (content != null && !content.isEmpty()) {
            sb.append(flatten(content));
        } else {
            sb.append(isAnimatedSticker(message)
                    ? text("Animated sticker", "Анимированный стикер")
                    : kindLabel(message));
        }
        return truncate(sb.toString(), PREVIEW_LIMIT);
    }

    static String lookupDialogTitle(PluginContext plugin, int account, long dialogId) {
        if (plugin != null && account >= 0) {
            try {
                DialogSnapshot snapshot = plugin.chats().getDialog(account, dialogId);
                if (snapshot != null && snapshot.title() != null && !snapshot.title().isEmpty()) {
                    return snapshot.title();
                }
            } catch (RuntimeException ignored) {
            }
        }
        return dialogId > 0
                ? text("Private chat", "Личный чат")
                : text("Chat", "Чат");
    }

    static boolean isRoundVideo(GhostMessage message) {
        String name = message.mediaName();
        return name != null && name.toLowerCase(Locale.US).contains("round_video");
    }

    static boolean isAudio(GhostMessage message) {
        String mime = lower(message.mediaMime());
        String path = lower(message.mediaPath());
        return message.kind() == MessageKind.VOICE
                || mime.startsWith("audio/")
                || path.endsWith(".ogg") || path.endsWith(".oga")
                || path.endsWith(".mp3") || path.endsWith(".m4a") || path.endsWith(".wav");
    }

    static boolean isVideo(GhostMessage message) {
        String mime = lower(message.mediaMime());
        String path = lower(message.mediaPath());
        return message.kind() == MessageKind.VIDEO
                || message.kind() == MessageKind.GIF
                || isRoundVideo(message)
                || mime.startsWith("video/")
                || path.endsWith(".mp4") || path.endsWith(".webm");
    }

    static boolean isAnimatedSticker(GhostMessage message) {
        String mime = lower(message.mediaMime());
        String path = lower(message.mediaPath());
        return "application/x-tgsticker".equals(mime) || path.endsWith(".tgs");
    }

    static boolean isImage(GhostMessage message) {
        if (!message.hasMedia() || isVideo(message) || isAudio(message) || isAnimatedSticker(message)) {
            return false;
        }
        String mime = lower(message.mediaMime());
        String path = lower(message.mediaPath());
        return message.kind() == MessageKind.PHOTO
                || message.kind() == MessageKind.STICKER
                || mime.startsWith("image/")
                || path.endsWith(".jpg") || path.endsWith(".jpeg")
                || path.endsWith(".png") || path.endsWith(".webp");
    }

    private static String flatten(String value) {
        return value.replace('\n', ' ').replace('\r', ' ').trim();
    }

    private static String truncate(String value, int max) {
        if (value.length() <= max) {
            return value;
        }
        return value.substring(0, max - 1).trim() + "…";
    }

    private static String lower(String value) {
        return value != null ? value.toLowerCase(Locale.US) : "";
    }
}
