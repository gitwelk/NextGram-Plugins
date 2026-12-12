package dev.nextgram.sesame;

import java.util.Locale;

final class Strings {

    private Strings() {
    }

    static String title() {
        return "Sesame";
    }

    static String subtitle() {
        return text("Save and forward protected content",
                "Сохранение и пересылка защищённого контента");
    }

    static String saveAction() {
        return text("Save to device", "Сохранить на устройство");
    }

    static String copyAction() {
        return text("Forward without limits", "Переслать без ограничений");
    }

    static String pickChatTitle() {
        return text("Forward to", "Переслать в");
    }

    static String saved() {
        return text("Saved to device", "Сохранено на устройство");
    }

    static String saveFailed() {
        return text("Could not save media", "Не удалось сохранить медиа");
    }

    static String copied() {
        return text("Sending copy", "Отправляем копию");
    }

    static String copyFailed() {
        return text("Could not send content", "Не удалось отправить контент");
    }

    static String sameChat() {
        return text("Choose another chat", "Выберите другой чат");
    }

    static String unavailable() {
        return text("The protected-content permission is not granted",
                "Разрешение на защищённый контент не выдано");
    }

    static String actionsSection() {
        return text("Message actions", "Действия с сообщениями");
    }

    static String saveRow() {
        return text("Save to device", "Сохранить на устройство");
    }

    static String saveHint() {
        return text("Show a save action for photos, videos, files and voice notes",
                "Показывать сохранение для фото, видео, файлов и голосовых");
    }

    static String copyRow() {
        return text("Forward without limits", "Переслать без ограничений");
    }

    static String copyHint() {
        return text("Show a forward action for text and media",
                "Показывать пересылку для текста и медиа");
    }

    static String sendingSection() {
        return text("Sending", "Отправка");
    }

    static String silentRow() {
        return text("Send silently", "Отправлять без звука");
    }

    static String silentHint() {
        return text("Copy without a notification in the destination chat",
                "Копировать без уведомления в чате получателя");
    }

    static String aboutSection() {
        return text("About", "О плагине");
    }

    static String about() {
        return text("Sesame saves media and copies text or media from chats that restrict saving and forwarding.",
                "Sesame сохраняет медиа и копирует текст или медиа из чатов с запретом сохранения и пересылки.");
    }

    static String limits() {
        return text("Secret chats are excluded. Telegram can still reject a send, and the copy has no forward header.",
                "Секретные чаты исключены. Telegram всё равно может отклонить отправку, а у копии нет пометки «переслано».");
    }

    static String reset() {
        return text("Reset settings", "Сбросить настройки");
    }

    static String resetDone() {
        return text("Settings reset", "Настройки сброшены");
    }

    static String text(String english, String russian) {
        return "ru".equals(Locale.getDefault().getLanguage()) ? russian : english;
    }
}
