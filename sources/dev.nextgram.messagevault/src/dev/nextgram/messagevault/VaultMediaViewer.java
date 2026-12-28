package dev.nextgram.messagevault;

import static dev.nextgram.messagevault.VaultFormat.text;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;

import java.io.File;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.android.AndroidHost;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.host.AppearancePalette;
import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.snapshots.MessageKind;
import dev.nextgram.plugin.v1.ui.SettingsContext;

final class VaultMediaViewer {

    private static final int MAX_PREVIEW_PX = 1600;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private VaultMediaViewer() {
    }

    static void open(SettingsContext context, GhostMessage message, String chatTitle) {
        String path = message.mediaPath();
        if (path == null) {
            return;
        }
        File file = new File(path);
        if (!file.isFile()) {
            context.ui().showToast(text("Media file is no longer available.", "Медиафайл больше недоступен."));
            return;
        }
        Context ctx;
        try {
            ctx = context.plugin().require(AndroidHost.class).themedContext();
        } catch (PermissionDeniedException | LinkageError unavailable) {
            context.ui().showToast(text("Preview is unavailable.", "Предпросмотр недоступен."));
            return;
        }
        if (VaultFormat.isAudio(message)) {
            openAudio(context, ctx, message, chatTitle, path);
            return;
        }
        if (VaultFormat.isVideo(message)) {
            openVideo(context, ctx, message, chatTitle, path);
            return;
        }
        if (VaultFormat.isAnimatedSticker(message)) {
            context.ui().showToast(text(
                    "Animated stickers are saved and displayed in the chat.",
                    "Анимированный стикер сохранён и отображается в чате."));
            return;
        }
        if (!VaultFormat.isImage(message)) {
            context.ui().showToast(text(
                    "This media format cannot be previewed.",
                    "Этот формат медиа нельзя показать."));
            return;
        }
        context.plugin().scheduler().runOnBackground(() -> {
            Bitmap bitmap = decodeSampledBitmap(path, MAX_PREVIEW_PX);
            MAIN.post(() -> {
                if (bitmap == null) {
                    context.ui().showToast(text(
                            "This media format cannot be previewed.",
                            "Этот формат медиа нельзя показать."));
                    return;
                }
                showImageDialog(ctx, message, chatTitle, bitmap);
            });
        });
    }

    private static void showImageDialog(Context ctx, GhostMessage message, String chatTitle, Bitmap bitmap) {
        float d = ctx.getResources().getDisplayMetrics().density;
        Dialog dialog = new Dialog(ctx, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        FrameLayout viewer = new FrameLayout(ctx);
        viewer.setBackgroundColor(Color.BLACK);

        ImageView image = new ImageView(ctx);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImageBitmap(bitmap);
        viewer.addView(image, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));

        LinearLayout header = buildMediaTopBar(ctx, message, chatTitle, d, dialog::dismiss);
        viewer.addView(header, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        String caption = message.caption();
        TextView capView = null;
        if (caption != null && !caption.isEmpty()) {
            capView = new TextView(ctx);
            capView.setText(caption);
            capView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            capView.setTextColor(Color.WHITE);
            capView.setLineSpacing(dp(2, d), 1f);
            capView.setPadding(dp(16, d), dp(14, d), dp(16, d), dp(24, d));
            capView.setBackground(new GradientDrawable(
                    GradientDrawable.Orientation.BOTTOM_TOP,
                    new int[]{0xCC000000, 0x00000000}));
            viewer.addView(capView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        }

        TextView captionRef = capView;
        boolean[] chromeVisible = {true};
        viewer.setOnClickListener(v -> {
            chromeVisible[0] = !chromeVisible[0];
            int visibility = chromeVisible[0] ? View.VISIBLE : View.GONE;
            header.setVisibility(visibility);
            if (captionRef != null) {
                captionRef.setVisibility(visibility);
            }
        });

        dialog.setContentView(viewer);
        configureFullscreenDialog(dialog);
        dialog.setOnDismissListener(ignored -> image.setImageDrawable(null));
        dialog.show();
    }

    private static void openVideo(
            SettingsContext settingsContext,
            Context ctx,
            GhostMessage message,
            String chatTitle,
            String path
    ) {
        float d = ctx.getResources().getDisplayMetrics().density;
        Dialog dialog = new Dialog(ctx, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        FrameLayout viewer = new FrameLayout(ctx);
        viewer.setBackgroundColor(Color.BLACK);

        VideoView video = new VideoView(ctx);
        MediaController controller = new MediaController(ctx);
        controller.setAnchorView(video);
        video.setMediaController(controller);
        video.setVideoPath(path);
        viewer.addView(video, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));

        ProgressBar spinner = new ProgressBar(ctx);
        if (Build.VERSION.SDK_INT >= 21) {
            spinner.setIndeterminateTintList(ColorStateList.valueOf(Color.WHITE));
        }
        viewer.addView(spinner, new FrameLayout.LayoutParams(dp(38, d), dp(38, d), Gravity.CENTER));

        LinearLayout header = buildMediaTopBar(ctx, message, chatTitle, d, dialog::dismiss);
        viewer.addView(header, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        video.setOnPreparedListener(mp -> {
            spinner.setVisibility(View.GONE);
            mp.setLooping(message.kind() == MessageKind.GIF || VaultFormat.isRoundVideo(message));
            video.start();
        });
        video.setOnErrorListener((mp, what, extra) -> {
            spinner.setVisibility(View.GONE);
            settingsContext.ui().showToast(text("Could not play video.", "Не удалось воспроизвести видео."));
            return true;
        });

        dialog.setContentView(viewer);
        configureFullscreenDialog(dialog);
        dialog.setOnDismissListener(ignored -> {
            video.stopPlayback();
            video.suspend();
        });
        dialog.show();
    }

    private static void openAudio(
            SettingsContext settingsContext,
            Context ctx,
            GhostMessage message,
            String chatTitle,
            String path
    ) {
        MediaPlayer player = new MediaPlayer();
        try {
            player.setDataSource(path);
            player.prepare();
        } catch (Exception error) {
            player.release();
            settingsContext.ui().showToast(text("Cannot play this audio file.", "Не удалось воспроизвести аудиофайл."));
            return;
        }

        AppearanceHost appearance = null;
        try {
            appearance = settingsContext.plugin().require(AppearanceHost.class);
        } catch (PermissionDeniedException | LinkageError ignored) {
        }
        int dialogBg = themeColor(appearance, AppearancePalette.DIALOG_BACKGROUND, 0xFF1D2733);
        int textPrimary = themeColor(appearance, AppearancePalette.TEXT_PRIMARY, 0xFFF2F5F8);
        int textSecondary = themeColor(appearance, AppearancePalette.TEXT_SECONDARY, 0xFF8B9BAE);
        int accent = themeColor(appearance, AppearancePalette.ACCENT, 0xFF3E88C8);
        int ripple = withAlpha(textPrimary, 24);
        float d = ctx.getResources().getDisplayMetrics().density;

        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        int totalMs = Math.max(1, player.getDuration());
        LinearLayout sheet = new LinearLayout(ctx);
        sheet.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable sheetBg = new GradientDrawable();
        sheetBg.setColor(dialogBg);
        float r = dp(18, d);
        sheetBg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(sheetBg);
        sheet.setPadding(dp(20, d), dp(10, d), dp(20, d), dp(20, d));

        View handle = new View(ctx);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setCornerRadius(dp(2, d));
        handleBg.setColor(withAlpha(textSecondary, 90));
        handle.setBackground(handleBg);
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(dp(36, d), dp(4, d));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handleLp.bottomMargin = dp(14, d);
        sheet.addView(handle, handleLp);

        TextView title = new TextView(ctx);
        title.setText(VaultFormat.kindLabel(message));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(textPrimary);
        sheet.addView(title);

        TextView subtitle = new TextView(ctx);
        subtitle.setText(chatTitle + " · " + VaultFormat.formatDateTime(message.date() * 1000L));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        subtitle.setTextColor(textSecondary);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(2, d);
        subLp.bottomMargin = dp(16, d);
        sheet.addView(subtitle, subLp);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ImageView playButton = new ImageView(ctx);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(accent);
        playButton.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), circle, circle));
        playButton.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int btnPad = dp(11, d);
        playButton.setPadding(btnPad, btnPad, btnPad, btnPad);
        playButton.setImageDrawable(VaultIcons.of(VaultIcons.Type.PAUSE, Color.WHITE, d));
        row.addView(playButton, new LinearLayout.LayoutParams(dp(46, d), dp(46, d)));

        LinearLayout barCol = new LinearLayout(ctx);
        barCol.setOrientation(LinearLayout.VERTICAL);
        barCol.setPadding(dp(12, d), 0, 0, 0);

        SeekBar seekBar = new SeekBar(ctx);
        seekBar.setMax(totalMs);
        if (Build.VERSION.SDK_INT >= 21) {
            ColorStateList accentTint = ColorStateList.valueOf(accent);
            seekBar.setThumbTintList(accentTint);
            seekBar.setProgressTintList(accentTint);
        }
        barCol.addView(seekBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView timeView = new TextView(ctx);
        timeView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        timeView.setTextColor(textSecondary);
        timeView.setText("0:00 / " + VaultFormat.formatDuration(totalMs));
        timeView.setPadding(dp(10, d), dp(2, d), 0, 0);
        barCol.addView(timeView);

        row.addView(barCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        sheet.addView(row);

        LinearLayout footer = new LinearLayout(ctx);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.END);
        LinearLayout.LayoutParams footLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footLp.topMargin = dp(14, d);

        TextView closeBtn = new TextView(ctx);
        closeBtn.setText(text("Close", "Закрыть"));
        closeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        closeBtn.setTypeface(Typeface.DEFAULT_BOLD);
        closeBtn.setTextColor(accent);
        closeBtn.setPadding(dp(14, d), dp(10, d), dp(14, d), dp(10, d));
        GradientDrawable btnShape = new GradientDrawable();
        btnShape.setCornerRadius(dp(10, d));
        btnShape.setColor(Color.TRANSPARENT);
        closeBtn.setBackground(new RippleDrawable(ColorStateList.valueOf(ripple), btnShape, btnShape));
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        footer.addView(closeBtn);
        sheet.addView(footer, footLp);

        boolean[] released = {false};
        boolean[] dragging = {false};
        Runnable[] ticker = new Runnable[1];
        ticker[0] = () -> {
            if (released[0]) {
                return;
            }
            try {
                if (player.isPlaying() && !dragging[0]) {
                    int pos = player.getCurrentPosition();
                    seekBar.setProgress(pos);
                    timeView.setText(VaultFormat.formatDuration(pos) + " / "
                            + VaultFormat.formatDuration(totalMs));
                }
            } catch (IllegalStateException ignored) {
                return;
            }
            MAIN.postDelayed(ticker[0], 150L);
        };

        playButton.setOnClickListener(v -> {
            if (released[0]) {
                return;
            }
            try {
                if (player.isPlaying()) {
                    player.pause();
                    playButton.setImageDrawable(VaultIcons.of(VaultIcons.Type.PLAY, Color.WHITE, d));
                } else {
                    player.start();
                    playButton.setImageDrawable(VaultIcons.of(VaultIcons.Type.PAUSE, Color.WHITE, d));
                }
            } catch (IllegalStateException ignored) {
            }
        });

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser) {
                    timeView.setText(VaultFormat.formatDuration(progress) + " / "
                            + VaultFormat.formatDuration(totalMs));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
                dragging[0] = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                dragging[0] = false;
                if (!released[0]) {
                    try {
                        player.seekTo(bar.getProgress());
                    } catch (IllegalStateException ignored) {
                    }
                }
            }
        });

        player.setOnCompletionListener(mp -> {
            if (released[0]) {
                return;
            }
            seekBar.setProgress(0);
            timeView.setText("0:00 / " + VaultFormat.formatDuration(totalMs));
            playButton.setImageDrawable(VaultIcons.of(VaultIcons.Type.PLAY, Color.WHITE, d));
        });

        dialog.setContentView(sheet);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setGravity(Gravity.BOTTOM);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.setOnDismissListener(ignored -> {
            released[0] = true;
            MAIN.removeCallbacks(ticker[0]);
            try {
                if (player.isPlaying()) {
                    player.stop();
                }
            } catch (IllegalStateException ignoredState) {
            }
            player.release();
        });
        dialog.show();
        player.start();
        MAIN.post(ticker[0]);
    }

    private static LinearLayout buildMediaTopBar(
            Context ctx,
            GhostMessage message,
            String chatTitle,
            float d,
            Runnable onClose
    ) {
        LinearLayout bar = new LinearLayout(ctx);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(4, d), dp(14, d), dp(8, d), dp(14, d));
        bar.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xBB000000, 0x00000000}));

        ImageView close = new ImageView(ctx);
        close.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int pad = dp(11, d);
        close.setPadding(pad, pad, pad, pad);
        close.setImageDrawable(VaultIcons.of(VaultIcons.Type.BACK, Color.WHITE, d));
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.OVAL);
        mask.setColor(Color.WHITE);
        close.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), null, mask));
        close.setOnClickListener(v -> onClose.run());
        bar.addView(close, new LinearLayout.LayoutParams(dp(48, d), dp(48, d)));

        LinearLayout titles = new LinearLayout(ctx);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(8, d), 0, dp(8, d), 0);

        String sender = message.outgoing()
                ? text("You", "Вы")
                : (!message.senderName().isEmpty() ? message.senderName() : chatTitle);
        TextView name = new TextView(ctx);
        name.setText(sender);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(Color.WHITE);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(name);

        TextView date = new TextView(ctx);
        date.setText(VaultFormat.formatDateTime(message.date() * 1000L)
                + (message.hasMedia() ? " · " + VaultFormat.formatBytes(message.mediaSize()) : ""));
        date.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        date.setTextColor(0xCCFFFFFF);
        titles.addView(date);

        bar.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return bar;
    }

    private static void configureFullscreenDialog(Dialog dialog) {
        Window window = dialog.getWindow();
        if (window == null) {
            return;
        }
        window.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        if (Build.VERSION.SDK_INT >= 21) {
            window.setStatusBarColor(0x88000000);
            window.setNavigationBarColor(0x88000000);
        }
    }

    private static Bitmap decodeSampledBitmap(String path, int maxSide) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }
            int sample = 1;
            int longest = Math.max(bounds.outWidth, bounds.outHeight);
            while (longest / sample > maxSide) {
                sample *= 2;
            }
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            options.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeFile(path, options);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int themeColor(AppearanceHost appearance, String token, int fallback) {
        if (appearance == null) {
            return fallback;
        }
        try {
            return appearance.themeColor(token, fallback);
        } catch (RuntimeException error) {
            return fallback;
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
    }

    private static int dp(float value, float density) {
        return Math.round(value * density);
    }
}
