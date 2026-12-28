package dev.nextgram.messagevault;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.snapshots.MessageKind;

final class VaultFormat {

    private static final int[] AVATAR_COLORS = {
            0xFF4A90E2,
            0xFF50B87F,
            0xFFE67E45,
            0xFF9B6EDB,
            0xFFE05C7A,
            0xFF39A9B5,
            0xFF7D93A6,
            0xFFC99A3B
    };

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

    static int avatarColor(long seed) {
        long hash = seed ^ (seed >>> 32);
        int index = (int) (Math.abs(hash) % AVATAR_COLORS.length);
        return AVATAR_COLORS[index];
    }

    static String initials(String title) {
        if (title == null) {
            return "?";
        }
        String trimmed = title.trim();
        if (trimmed.isEmpty()) {
            return "?";
        }
        String[] parts = trimmed.split("\\s+");
        StringBuilder out = new StringBuilder(2);
        for (int i = 0; i < parts.length && out.length() < 2; i++) {
            if (!parts[i].isEmpty()) {
                int cp = parts[i].codePointAt(0);
                out.appendCodePoint(Character.toUpperCase(cp));
            }
        }
        return out.length() > 0 ? out.toString() : "?";
    }

    private static String lower(String value) {
        return value != null ? value.toLowerCase(Locale.US) : "";
    }
}
