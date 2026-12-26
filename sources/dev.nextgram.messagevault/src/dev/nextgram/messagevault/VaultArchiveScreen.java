package dev.nextgram.messagevault;

import android.app.AlertDialog;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.android.ScreenContext;
import dev.nextgram.plugin.v1.host.AppearancePalette;
import dev.nextgram.plugin.v1.host.DeletedMessagesHost;
import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;
import dev.nextgram.plugin.v1.snapshots.MessageKind;

public final class VaultArchiveScreen implements dev.nextgram.plugin.v1.android.PluginScreen {

    private static final int PAGE_SIZE = 100;

    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
    private ScreenContext context;
    private PluginContext plugin;
    private DeletedMessagesHost host;
    private LinearLayout list;
    private int account = -1;

    @Override
    public View onCreateView(ScreenContext context) {
        this.context = context;
        this.plugin = context.plugin();
        try {
            this.host = plugin.require(DeletedMessagesHost.class);
        } catch (PermissionDeniedException | LinkageError unavailable) {
            return messageView(MessageVaultPlugin.text(
                    "The deleted message vault is unavailable.",
                    "Хранилище удалённых сообщений недоступно."));
        }
        this.account = context.account() >= 0
                ? context.account()
                : plugin.accounts().current();

        ScrollView scroll = new ScrollView(context.context());
        scroll.setBackgroundColor(color(AppearancePalette.WINDOW_BACKGROUND, 0xFF000000));
        list = new LinearLayout(context.context());
        list.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(16);
        list.setPadding(padding, padding, padding, padding);
        scroll.addView(list, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        populate();
        return scroll;
    }

    private void populate() {
        if (context == null || list == null) {
            return;
        }
        list.removeAllViews();
        TextView title = new TextView(context.context());
        title.setText(MessageVaultPlugin.text(
                "Saved deleted messages", "Сохранённые удалённые сообщения"));
        title.setTextSize(22);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setTextColor(color(AppearancePalette.TEXT_PRIMARY, 0xFFFFFFFF));
        list.addView(title);

        if (account < 0) {
            list.addView(info(MessageVaultPlugin.text(
                    "No active account.", "Нет активного аккаунта.")));
            return;
        }

        List<GhostMessage> messages = host.list(account, 0, 0, PAGE_SIZE);
        list.addView(info(MessageVaultPlugin.text(
                messages.size() + " messages in the vault",
                messages.size() + " сообщений в хранилище")));
        if (messages.isEmpty()) {
            list.addView(info(MessageVaultPlugin.text(
                    "Deleted messages will appear here.",
                    "Удалённые сообщения появятся здесь.")));
            return;
        }
        for (GhostMessage message : messages) {
            list.addView(row(message));
        }
    }

    private View row(GhostMessage message) {
        LinearLayout card = new LinearLayout(context.context());
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(12);
        card.setPadding(0, pad, 0, pad);

        TextView header = new TextView(context.context());
        header.setText(headline(message));
        header.setTextSize(14);
        header.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        header.setTextColor(color(AppearancePalette.TEXT_PRIMARY, 0xFFFFFFFF));
        card.addView(header);

        TextView body = new TextView(context.context());
        body.setText(body(message));
        body.setTextSize(15);
        body.setTextColor(color(AppearancePalette.TEXT_PRIMARY, 0xFFFFFFFF));
        body.setPadding(0, dp(4), 0, dp(6));
        card.addView(body);

        LinearLayout actions = new LinearLayout(context.context());
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END);
        if (message.hasMedia()) {
            Button open = button(MessageVaultPlugin.text("Open media", "Открыть медиа"));
            open.setOnClickListener(view -> openMedia(message));
            actions.addView(open);
        }
        Button delete = button(MessageVaultPlugin.text("Delete", "Удалить"));
        delete.setTextColor(color(AppearancePalette.DANGER, 0xFFE53935));
        delete.setOnClickListener(view -> delete(message));
        actions.addView(delete);
        card.addView(actions);

        View divider = new View(context.context());
        divider.setBackgroundColor(color(AppearancePalette.DIVIDER, 0x33888888));
        card.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.5f))));
        return card;
    }

    private CharSequence headline(GhostMessage message) {
        String sender = message.outgoing()
                ? MessageVaultPlugin.text("You", "Вы")
                : message.senderName();
        if (sender == null || sender.isEmpty()) {
            sender = String.valueOf(message.senderId());
        }
        String dialog = dialogTitle(message.dialogId());
        String kind = kindLabel(message);
        return dialog + " · " + sender + " · " + kind + " · "
                + dateFormat.format(new Date(message.date() * 1000L));
    }

    private String dialogTitle(long dialogId) {
        try {
            DialogSnapshot snapshot = plugin.chats().getDialog(account, dialogId);
            if (snapshot != null && snapshot.title() != null && !snapshot.title().isEmpty()) {
                return snapshot.title();
            }
        } catch (RuntimeException ignored) {
        }
        return dialogId > 0 ? "Private chat" : "Chat";
    }

    private String body(GhostMessage message) {
        if (message.text() != null && !message.text().isEmpty()) {
            return message.text();
        }
        if (message.caption() != null && !message.caption().isEmpty()) {
            return message.caption();
        }
        return "[" + kindLabel(message) + "]";
    }

    private static String kindLabel(GhostMessage message) {
        String name = message.mediaName();
        if (name != null && name.toLowerCase(Locale.US).contains("round_video")) {
            return MessageVaultPlugin.text("Video note", "Кружок");
        }
        return kindLabel(message.kind());
    }

    private static String kindLabel(MessageKind kind) {
        switch (kind) {
            case PHOTO:
                return MessageVaultPlugin.text("Photo", "Фото");
            case VIDEO:
                return MessageVaultPlugin.text("Video", "Видео");
            case GIF:
                return "GIF";
            case STICKER:
                return MessageVaultPlugin.text("Sticker", "Стикер");
            case VOICE:
                return MessageVaultPlugin.text("Voice", "Голосовое");
            case FILE:
                return MessageVaultPlugin.text("File", "Файл");
            case LOCATION:
                return MessageVaultPlugin.text("Location", "Геопозиция");
            case CONTACT:
                return MessageVaultPlugin.text("Contact", "Контакт");
            case POLL:
                return MessageVaultPlugin.text("Poll", "Опрос");
            default:
                return MessageVaultPlugin.text("Message", "Сообщение");
        }
    }

    private void openMedia(GhostMessage message) {
        String path = message.mediaPath();
        if (path == null) {
            return;
        }
        String mime = message.mediaMime() != null ? message.mediaMime().toLowerCase(Locale.US) : "";
        String lower = path.toLowerCase(Locale.US);
        if (message.kind() == MessageKind.VOICE || mime.startsWith("audio/")
                || lower.endsWith(".ogg") || lower.endsWith(".oga") || lower.endsWith(".mp3")
                || lower.endsWith(".m4a")) {
            openAudio(path);
            return;
        }
        if (message.kind() == MessageKind.VIDEO || message.kind() == MessageKind.GIF
                || mime.startsWith("video/") || lower.endsWith(".mp4") || lower.endsWith(".webm")) {
            openVideo(path);
            return;
        }
        if ("application/x-tgsticker".equals(mime) || lower.endsWith(".tgs")) {
            toast(MessageVaultPlugin.text(
                    "Animated stickers are saved and shown in the chat.",
                    "Анимированный стикер сохранён и отображается в чате."));
            return;
        }
        android.graphics.Bitmap bitmap = BitmapFactory.decodeFile(path);
        if (bitmap == null) {
            toast(MessageVaultPlugin.text(
                    "This media format cannot be previewed.",
                    "Этот формат медиа нельзя показать."));
            return;
        }
        ImageView image = new ImageView(context.context());
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImageBitmap(bitmap);
        int pad = dp(8);
        FrameLayout frame = new FrameLayout(context.context());
        frame.setPadding(pad, pad, pad, pad);
        frame.addView(image, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(360)));
        new AlertDialog.Builder(context.context())
                .setView(frame)
                .setPositiveButton(MessageVaultPlugin.text("Close", "Закрыть"), null)
                .show();
    }

    private void openVideo(String path) {
        VideoView video = new VideoView(context.context());
        MediaController controller = new MediaController(context.context());
        controller.setAnchorView(video);
        video.setMediaController(controller);
        video.setVideoPath(path);
        FrameLayout frame = new FrameLayout(context.context());
        frame.addView(video, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(320)));
        AlertDialog dialog = new AlertDialog.Builder(context.context())
                .setView(frame)
                .setPositiveButton(MessageVaultPlugin.text("Close", "Закрыть"), null)
                .create();
        dialog.setOnDismissListener(ignored -> {
            video.stopPlayback();
            video.suspend();
        });
        dialog.show();
        video.start();
    }

    private void openAudio(String path) {
        MediaPlayer player = new MediaPlayer();
        try {
            player.setDataSource(path);
            player.prepare();
        } catch (Exception error) {
            player.release();
            toast(MessageVaultPlugin.text(
                    "Cannot play this audio file.",
                    "Не удалось воспроизвести аудиофайл."));
            return;
        }
        TextView status = info(MessageVaultPlugin.text("Playing voice message…", "Воспроизведение голосового…"));
        status.setGravity(Gravity.CENTER);
        int pad = dp(16);
        status.setPadding(pad, pad, pad, pad);
        AlertDialog dialog = new AlertDialog.Builder(context.context())
                .setView(status)
                .setPositiveButton(MessageVaultPlugin.text("Close", "Закрыть"), null)
                .create();
        player.setOnCompletionListener(mp -> status.setText(
                MessageVaultPlugin.text("Playback finished.", "Воспроизведение завершено.")));
        dialog.setOnDismissListener(ignored -> {
            try {
                if (player.isPlaying()) {
                    player.stop();
                }
            } catch (IllegalStateException ignoredError) {
            }
            player.release();
        });
        dialog.show();
        player.start();
    }

    private void delete(GhostMessage message) {
        host.delete(message.account(), message.dialogId(), message.messageId())
                .thenRun(() -> plugin.scheduler().runOnMain(() -> {
                    toast(MessageVaultPlugin.text("Deleted", "Удалено"));
                    populate();
                }));
    }

    private Button button(String text) {
        Button button = new Button(context.context());
        button.setText(text);
        button.setTextSize(13);
        button.setAllCaps(false);
        button.setTextColor(color(AppearancePalette.ACCENT, 0xFF3E88C8));
        button.setBackgroundColor(Color.TRANSPARENT);
        int pad = dp(8);
        button.setPadding(pad, 0, pad, 0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        return button;
    }

    private TextView info(String text) {
        TextView view = new TextView(context.context());
        view.setText(text);
        view.setTextSize(14);
        view.setTextColor(color(AppearancePalette.TEXT_SECONDARY, 0xFF888888));
        view.setPadding(0, dp(6), 0, dp(6));
        return view;
    }

    private TextView messageView(String text) {
        TextView view = new TextView(context.context());
        view.setText(text);
        view.setTextSize(16);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(24), dp(24), dp(24), dp(24));
        return view;
    }

    private int color(String token, int fallback) {
        try {
            return context.appearance().themeColor(token, fallback);
        } catch (RuntimeException error) {
            return fallback;
        }
    }

    private int dp(float value) {
        return Math.round(value * context.density());
    }

    private void toast(CharSequence text) {
        Toast.makeText(context.context(), text, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onResume() {
    }

    @Override
    public void onPause() {
    }

    @Override
    public void onDestroyView() {
        context = null;
        plugin = null;
        host = null;
        list = null;
    }

    @Override
    public boolean onBackPressed() {
        return false;
    }

    @Override
    public void onThemeChanged() {
        if (context != null) {
            populate();
        }
    }
}
