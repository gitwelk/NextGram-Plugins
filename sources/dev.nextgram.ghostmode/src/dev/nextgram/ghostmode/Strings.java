package dev.nextgram.ghostmode;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import dev.nextgram.plugin.v1.host.PrivacyHost;

final class Strings {

    private static boolean ru() {
        return "ru".equals(Locale.getDefault().getLanguage());
    }

    static String title() {
        return "Ghost Mode";
    }

    static String subtitle() {
        return ru() ? "Приватность и отправка" : "Privacy and sending controls";
    }

    static String privacySection() {
        return ru() ? "Приватность" : "Privacy";
    }

    static String presenceSection() {
        return ru() ? "Присутствие" : "Presence";
    }

    static String sendingSection() {
        return ru() ? "Отправка" : "Sending";
    }

    static String resetSection() {
        return ru() ? "Сброс" : "Reset";
    }

    static String presenceTitle() {
        return ru() ? "Статус в сети" : "Presence status";
    }

    static String presenceNormal() {
        return ru() ? "Как в Telegram" : "Same as Telegram";
    }

    static String presenceOffline() {
        return ru() ? "Всегда не в сети" : "Always offline";
    }

    static String presenceOnline() {
        return ru() ? "Всегда в сети" : "Always online";
    }

    static List<String> presenceOptions() {
        return Arrays.asList(presenceNormal(), presenceOffline(), presenceOnline());
    }

    static int presenceCode(String label) {
        if (presenceOffline().equals(label)) {
            return PrivacyHost.PRESENCE_INVISIBLE;
        }
        if (presenceOnline().equals(label)) {
            return PrivacyHost.PRESENCE_ALWAYS_ONLINE;
        }
        return PrivacyHost.PRESENCE_NORMAL;
    }

    static String hideTyping() {
        return ru() ? "Скрыть «печатает»" : "Hide typing";
    }

    static String hideTypingHint() {
        return ru()
                ? "Собеседники не видят, что вы печатаете или отправляете файл"
                : "Contacts do not see when you are typing or uploading";
    }

    static String hideReadReceipts() {
        return ru() ? "Скрыть прочтение" : "Hide read receipts";
    }

    static String hideReadReceiptsHint() {
        return ru()
                ? "Сообщения остаются непрочитанными для отправителей"
                : "Messages stay unread for their senders";
    }

    static String hideStoryViews() {
        return ru() ? "Скрыть просмотры историй" : "Hide story views";
    }

    static String hideStoryViewsHint() {
        return ru()
                ? "Авторы историй не видят ваш просмотр"
                : "Story authors do not see your view";
    }

    static String quickOffline() {
        return ru() ? "Быстрый офлайн" : "Quick offline";
    }

    static String quickOfflineHint() {
        return ru()
                ? "Уходить в офлайн сразу при сворачивании NextGram"
                : "Go offline as soon as NextGram is minimized";
    }

    static String delayTitle() {
        return ru() ? "Задержка отправки, секунды (0–120)" : "Send delay in seconds (0-120)";
    }

    static String delayHint() {
        return ru()
                ? "0 — отправлять сразу. Задержка работает, пока NextGram запущен."
                : "0 sends immediately. The delay works while NextGram is running.";
    }

    static String reset() {
        return ru() ? "Сбросить настройки" : "Restore defaults";
    }

    static String resetDone() {
        return ru() ? "Настройки Ghost Mode сброшены" : "Ghost Mode settings restored";
    }

    static String unavailable() {
        return ru()
                ? "Нет доступа к приватности. Включите разрешение privacy.control и перезапустите NextGram."
                : "Privacy control is not granted. Enable it in the plugin permissions and restart NextGram.";
    }

    private Strings() {
    }
}
