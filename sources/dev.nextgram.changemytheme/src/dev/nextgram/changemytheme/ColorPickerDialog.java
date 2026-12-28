package dev.nextgram.changemytheme;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.android.AndroidHost;
import dev.nextgram.plugin.v1.ui.SettingsContext;

final class ColorPickerDialog {

    private ColorPickerDialog() {
    }

    static void show(SettingsContext settings, ThemeConfig.Field field) {
        Context context;
        try {
            context = settings.plugin().require(AndroidHost.class).themedContext();
        } catch (PermissionDeniedException | LinkageError unavailable) {
            settings.ui().showBulletin(Strings.permissionRequired());
            return;
        }
        new PickerSession(context, settings, field).show();
    }

    private static final class PickerSession {

        private final Context context;
        private final SettingsContext settings;
        private final PluginPreferences preferences;
        private final ThemeConfig.Field field;
        private final float density;
        private final int initialColor;

        private final int dialogBg;
        private final int dialogText;
        private final int secondaryText;
        private final int accentColor;
        private final int dividerColor;
        private final int dangerColor;

        private final float[] hsv = new float[3];
        private int alpha;
        private boolean updatingHex;

        private Dialog dialog;
        private PreviewHolder preview;
        private ColorWheelView wheel;
        private GradientSliderView valueSlider;
        private GradientSliderView alphaSlider;
        private SwatchView swatch;
        private EditText hexInput;
        private GradientDrawable hexBackground;
        private TextView saveButton;

        PickerSession(Context context, SettingsContext settings, ThemeConfig.Field field) {
            this.context = context;
            this.settings = settings;
            this.preferences = settings.preferences();
            this.field = field;
            this.density = context.getResources().getDisplayMetrics().density;
            this.initialColor = ThemeConfig.color(preferences, field);

            Color.colorToHSV(initialColor, hsv);
            this.alpha = initialColor >>> 24;

            dialogBg = savedColor("dialog_background");
            dialogText = savedColor("dialog_text");
            secondaryText = savedColor("text_secondary");
            accentColor = savedColor("accent");
            dividerColor = savedColor("divider");
            dangerColor = savedColor("danger");
        }

        void show() {
            dialog = new Dialog(context);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dialog.setCanceledOnTouchOutside(true);

            ScrollView scroll = new ScrollView(context);
            scroll.setVerticalScrollBarEnabled(false);

            LinearLayout root = new LinearLayout(context);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(dp(20), dp(18), dp(20), dp(14));
            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setColor(dialogBg);
            cardBg.setCornerRadius(dp(20));
            root.setBackground(cardBg);

            TextView titleView = new TextView(context);
            titleView.setText(ThemeConfig.label(field));
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
            titleView.setTypeface(Typeface.DEFAULT_BOLD);
            titleView.setTextColor(dialogText);
            root.addView(titleView, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            preview = buildPreview();
            LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            previewParams.topMargin = dp(14);
            root.addView(preview.container, previewParams);

            wheel = new ColorWheelView(context);
            wheel.setOnChangeListener((hue, saturation) -> {
                hsv[0] = hue;
                hsv[1] = saturation;
                syncUi(true);
            });
            LinearLayout.LayoutParams wheelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            wheelParams.gravity = Gravity.CENTER_HORIZONTAL;
            wheelParams.topMargin = dp(16);
            root.addView(wheel, wheelParams);

            root.addView(buildSliderLabel(Strings.brightness()), labelParams(12));
            valueSlider = new GradientSliderView(context, false);
            valueSlider.setOnProgressListener(progress -> {
                hsv[2] = progress;
                syncUi(true);
            });
            root.addView(valueSlider, sliderParams());

            root.addView(buildSliderLabel(Strings.opacity()), labelParams(10));
            alphaSlider = new GradientSliderView(context, true);
            alphaSlider.setOnProgressListener(progress -> {
                alpha = Math.round(progress * 255f);
                syncUi(true);
            });
            root.addView(alphaSlider, sliderParams());

            LinearLayout hexRow = buildHexRow();
            LinearLayout.LayoutParams hexRowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hexRowParams.topMargin = dp(16);
            root.addView(hexRow, hexRowParams);

            LinearLayout buttons = buildButtons();
            LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            buttonParams.topMargin = dp(18);
            root.addView(buttons, buttonParams);

            scroll.addView(root, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            dialog.setContentView(scroll);

            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                int maxWidth = dp(360);
                int screenWidth = context.getResources().getDisplayMetrics().widthPixels;
                int targetWidth = Math.min(maxWidth, screenWidth - dp(32));
                window.setLayout(targetWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                        | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
            }

            syncUi(true);
            dialog.show();
        }

        private TextView buildSliderLabel(String text) {
            TextView label = new TextView(context);
            label.setText(text);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            label.setTextColor(secondaryText);
            return label;
        }

        private LinearLayout.LayoutParams labelParams(int topDp) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = dp(topDp);
            params.bottomMargin = dp(4);
            return params;
        }

        private LinearLayout.LayoutParams sliderParams() {
            return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(28));
        }

        private LinearLayout buildHexRow() {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            swatch = new SwatchView(context, initialColor);
            swatch.setOnClickListener(v -> {
                Color.colorToHSV(initialColor, hsv);
                alpha = initialColor >>> 24;
                syncUi(true);
            });
            LinearLayout.LayoutParams swatchParams = new LinearLayout.LayoutParams(dp(58), dp(42));
            swatchParams.rightMargin = dp(12);
            row.addView(swatch, swatchParams);

            hexBackground = new GradientDrawable();
            hexBackground.setCornerRadius(dp(12));
            hexBackground.setColor(blend(dialogBg, dialogText, 0.06f));
            hexBackground.setStroke(dp(1), dividerColor);

            hexInput = new EditText(context);
            hexInput.setBackground(hexBackground);
            hexInput.setPadding(dp(14), dp(9), dp(14), dp(9));
            hexInput.setTextColor(dialogText);
            hexInput.setHintTextColor(secondaryText);
            hexInput.setHint("#RRGGBB");
            hexInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
            hexInput.setTypeface(Typeface.MONOSPACE);
            hexInput.setSingleLine(true);
            hexInput.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                    | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            hexInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
            hexInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(9)});
            hexInput.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (updatingHex) {
                        return;
                    }
                    Integer parsed = HexColor.parse(s.toString());
                    if (parsed == null) {
                        setHexValid(false);
                        return;
                    }
                    setHexValid(true);
                    Color.colorToHSV(parsed, hsv);
                    alpha = parsed >>> 24;
                    syncUi(false);
                }
            });
            hexInput.setOnEditorActionListener((v, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    hexInput.clearFocus();
                    return true;
                }
                return false;
            });

            row.addView(hexInput, new LinearLayout.LayoutParams(0, dp(42), 1f));
            return row;
        }

        private LinearLayout buildButtons() {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);

            TextView cancelButton = new TextView(context);
            cancelButton.setText(Strings.cancel());
            cancelButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            cancelButton.setTypeface(Typeface.DEFAULT_BOLD);
            cancelButton.setTextColor(accentColor);
            cancelButton.setGravity(Gravity.CENTER);
            cancelButton.setPadding(dp(16), dp(10), dp(16), dp(10));
            cancelButton.setBackground(ripple(Color.TRANSPARENT, withAlpha(accentColor, 28), dp(10)));
            cancelButton.setOnClickListener(v -> dialog.dismiss());
            LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cancelParams.rightMargin = dp(8);
            row.addView(cancelButton, cancelParams);

            saveButton = new TextView(context);
            saveButton.setText(Strings.save());
            saveButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            saveButton.setTypeface(Typeface.DEFAULT_BOLD);
            saveButton.setTextColor(contrastText(accentColor));
            saveButton.setGravity(Gravity.CENTER);
            saveButton.setPadding(dp(18), dp(10), dp(18), dp(10));
            saveButton.setBackground(ripple(accentColor, withAlpha(Color.WHITE, 48), dp(10)));
            saveButton.setOnClickListener(v -> save());
            row.addView(saveButton, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return row;
        }

        private void save() {
            Integer parsed = HexColor.parse(hexInput.getText().toString());
            if (parsed == null) {
                setHexValid(false);
                settings.ui().showBulletin(Strings.invalidColor());
                return;
            }
            preferences.put(ThemeConfig.COLOR_PREFIX + field.key, HexColor.format(parsed));
            preferences.apply();
            ThemeConfig.apply(settings.plugin());
            settings.refresh();
            dialog.dismiss();
        }

        private void setHexValid(boolean valid) {
            hexBackground.setStroke(dp(valid ? 1 : 1.5f), valid ? dividerColor : dangerColor);
            if (saveButton != null) {
                saveButton.setAlpha(valid ? 1f : 0.55f);
            }
        }

        private int currentColor() {
            return Color.HSVToColor(alpha, hsv);
        }

        private void syncUi(boolean updateHexText) {
            int color = currentColor();
            wheel.setHsv(hsv[0], hsv[1], hsv[2]);

            int fullValueColor = Color.HSVToColor(new float[]{hsv[0], hsv[1], 1f});
            valueSlider.setColors(Color.BLACK, fullValueColor);
            valueSlider.setProgress(hsv[2]);
            valueSlider.setThumbColor(Color.HSVToColor(hsv));

            int opaqueColor = Color.HSVToColor(hsv);
            alphaSlider.setColors(opaqueColor & 0x00FFFFFF, opaqueColor);
            alphaSlider.setProgress(alpha / 255f);
            alphaSlider.setThumbColor(color);

            swatch.setCurrentColor(color);
            preview.update(color);

            if (updateHexText) {
                updatingHex = true;
                String formatted = HexColor.format(color);
                hexInput.setText(formatted);
                hexInput.setSelection(formatted.length());
                setHexValid(true);
                updatingHex = false;
            }
        }

        private PreviewHolder buildPreview() {
            String key = field.key;
            FrameLayout outer = new FrameLayout(context);
            outer.setBackground(new CheckerboardDrawable(dp(6), dp(14)));

            if (isIncomingBubbleField(key)) {
                return buildBubblePreview(outer, false);
            }
            if (isOutgoingBubbleField(key)) {
                return buildBubblePreview(outer, true);
            }
            if ("chat_background".equals(key)) {
                return buildChatBackgroundPreview(outer);
            }
            if ("chat_service".equals(key)) {
                return buildServicePreview(outer);
            }
            if ("action_bar_background".equals(key) || "action_bar_text".equals(key)) {
                return buildHeaderPreview(outer);
            }
            if ("button_background".equals(key) || "button_text".equals(key)) {
                return buildButtonPreview(outer);
            }
            if ("badge".equals(key)) {
                return buildBadgePreview(outer);
            }
            if ("dialog_background".equals(key) || "dialog_text".equals(key)) {
                return buildDialogPreview(outer);
            }
            return buildSurfaceTextPreview(outer);
        }

        private PreviewHolder buildBubblePreview(FrameLayout outer, boolean outgoing) {
            int chatBg = savedColor("chat_background");
            int baseBubble = savedColor(outgoing ? "bubble_out" : "bubble_in");
            int baseText = savedColor(outgoing ? "bubble_text_out" : "bubble_text_in");
            int baseTime = savedColor(outgoing ? "time_out" : "time_in");
            int baseReplyLine = savedColor(outgoing ? "reply_line_out" : "reply_line_in");
            int baseReplyName = savedColor(outgoing ? "reply_name_out" : "reply_name_in");
            int baseForwarded = savedColor(outgoing ? "forwarded_out" : "forwarded_in");

            FrameLayout stage = new FrameLayout(context);
            stage.setBackground(roundedRect(chatBg, dp(14)));
            stage.setPadding(dp(12), dp(12), dp(12), dp(12));

            LinearLayout bubble = new LinearLayout(context);
            bubble.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable bubbleBg = roundedRect(baseBubble, dp(14));
            bubble.setBackground(bubbleBg);
            bubble.setPadding(dp(12), dp(8), dp(12), dp(8));

            boolean showForwarded = field.key.startsWith("forwarded_");
            boolean showReply = field.key.startsWith("reply_");

            TextView forwardedView = null;
            if (showForwarded) {
                forwardedView = textView(Strings.previewForwarded(), 12.5f, baseForwarded, true);
                LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                fp.bottomMargin = dp(3);
                bubble.addView(forwardedView, fp);
            }

            View replyLineView = null;
            TextView replyNameView = null;
            if (showReply) {
                LinearLayout replyRow = new LinearLayout(context);
                replyRow.setOrientation(LinearLayout.HORIZONTAL);
                replyRow.setPadding(0, dp(2), 0, dp(4));

                replyLineView = new View(context);
                replyLineView.setBackground(roundedRect(baseReplyLine, dp(2)));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(3), ViewGroup.LayoutParams.MATCH_PARENT);
                lp.rightMargin = dp(7);
                replyRow.addView(replyLineView, lp);

                LinearLayout replyTexts = new LinearLayout(context);
                replyTexts.setOrientation(LinearLayout.VERTICAL);
                replyNameView = textView(Strings.previewReplyAuthor(), 12.5f, baseReplyName, true);
                TextView replyBody = textView(Strings.previewReplyText(), 12.5f, withAlpha(baseText, 200), false);
                replyTexts.addView(replyNameView);
                replyTexts.addView(replyBody);
                replyRow.addView(replyTexts);
                bubble.addView(replyRow);
            }

            TextView messageView = textView(Strings.previewSampleText(), 14.5f, baseText, false);
            bubble.addView(messageView);

            TextView timeView = textView("12:34", 11.5f, baseTime, false);
            timeView.setGravity(Gravity.END);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tp.topMargin = dp(2);
            bubble.addView(timeView, tp);

            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    outgoing ? Gravity.END : Gravity.START);
            stage.addView(bubble, bp);
            outer.addView(stage, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            View finalReplyLine = replyLineView;
            TextView finalReplyName = replyNameView;
            TextView finalForwarded = forwardedView;
            return new PreviewHolder(outer, color -> {
                switch (field.key) {
                    case "bubble_in":
                    case "bubble_out":
                    case "selected_in":
                    case "selected_out":
                        bubbleBg.setColor(color);
                        break;
                    case "bubble_text_in":
                    case "bubble_text_out":
                        messageView.setTextColor(color);
                        break;
                    case "time_in":
                    case "time_out":
                        timeView.setTextColor(color);
                        break;
                    case "reply_line_in":
                    case "reply_line_out":
                        if (finalReplyLine != null) {
                            finalReplyLine.setBackground(roundedRect(color, dp(2)));
                        }
                        break;
                    case "reply_name_in":
                    case "reply_name_out":
                        if (finalReplyName != null) {
                            finalReplyName.setTextColor(color);
                        }
                        break;
                    case "forwarded_in":
                    case "forwarded_out":
                        if (finalForwarded != null) {
                            finalForwarded.setTextColor(color);
                        }
                        break;
                    default:
                        break;
                }
            });
        }

        private PreviewHolder buildChatBackgroundPreview(FrameLayout outer) {
            GradientDrawable stageBg = roundedRect(savedColor("chat_background"), dp(14));
            LinearLayout stage = new LinearLayout(context);
            stage.setOrientation(LinearLayout.VERTICAL);
            stage.setBackground(stageBg);
            stage.setPadding(dp(12), dp(10), dp(12), dp(10));

            TextView incoming = textView(Strings.previewSampleText(), 13f, savedColor("bubble_text_in"), false);
            incoming.setBackground(roundedRect(savedColor("bubble_in"), dp(12)));
            incoming.setPadding(dp(10), dp(6), dp(10), dp(6));
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ip.gravity = Gravity.START;
            ip.bottomMargin = dp(6);
            stage.addView(incoming, ip);

            TextView outgoing = textView(Strings.previewOutgoingText(), 13f, savedColor("bubble_text_out"), false);
            outgoing.setBackground(roundedRect(savedColor("bubble_out"), dp(12)));
            outgoing.setPadding(dp(10), dp(6), dp(10), dp(6));
            LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            op.gravity = Gravity.END;
            stage.addView(outgoing, op);

            outer.addView(stage);
            return new PreviewHolder(outer, stageBg::setColor);
        }

        private PreviewHolder buildServicePreview(FrameLayout outer) {
            FrameLayout stage = new FrameLayout(context);
            stage.setBackground(roundedRect(savedColor("chat_background"), dp(14)));
            stage.setPadding(dp(12), dp(16), dp(12), dp(16));

            TextView pill = textView(Strings.previewService(), 13f, savedColor("text_primary"), true);
            GradientDrawable pillBg = roundedRect(savedColor("chat_service"), dp(14));
            pill.setBackground(pillBg);
            pill.setPadding(dp(14), dp(6), dp(14), dp(6));
            stage.addView(pill, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
            outer.addView(stage);
            return new PreviewHolder(outer, color -> {
                pillBg.setColor(color);
                pill.setTextColor(contrastText(blend(savedColor("chat_background"), color, (color >>> 24) / 255f)));
            });
        }

        private PreviewHolder buildHeaderPreview(FrameLayout outer) {
            GradientDrawable barBg = roundedRect(savedColor("action_bar_background"), dp(14));
            LinearLayout bar = new LinearLayout(context);
            bar.setOrientation(LinearLayout.VERTICAL);
            bar.setBackground(barBg);
            bar.setPadding(dp(16), dp(12), dp(16), dp(12));

            int textColor = savedColor("action_bar_text");
            TextView title = textView(Strings.previewHeader(), 16.5f, textColor, true);
            TextView sub = textView(Strings.previewHeaderSub(), 12.5f, withAlpha(textColor, 185), false);
            bar.addView(title);
            bar.addView(sub);
            outer.addView(bar);

            return new PreviewHolder(outer, color -> {
                if ("action_bar_background".equals(field.key)) {
                    barBg.setColor(color);
                } else {
                    title.setTextColor(color);
                    sub.setTextColor(withAlpha(color, Math.round((color >>> 24) * 0.72f)));
                }
            });
        }

        private PreviewHolder buildButtonPreview(FrameLayout outer) {
            FrameLayout stage = new FrameLayout(context);
            stage.setBackground(roundedRect(savedColor("window_background"), dp(14)));
            stage.setPadding(dp(16), dp(14), dp(16), dp(14));

            GradientDrawable btnBg = roundedRect(savedColor("button_background"), dp(10));
            TextView btn = textView(Strings.previewButton(), 15f, savedColor("button_text"), true);
            btn.setBackground(btnBg);
            btn.setPadding(dp(24), dp(10), dp(24), dp(10));
            stage.addView(btn, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
            outer.addView(stage);

            return new PreviewHolder(outer, color -> {
                if ("button_background".equals(field.key)) {
                    btnBg.setColor(color);
                } else {
                    btn.setTextColor(color);
                }
            });
        }

        private PreviewHolder buildBadgePreview(FrameLayout outer) {
            LinearLayout stage = new LinearLayout(context);
            stage.setOrientation(LinearLayout.HORIZONTAL);
            stage.setGravity(Gravity.CENTER_VERTICAL);
            stage.setBackground(roundedRect(savedColor("window_background"), dp(14)));
            stage.setPadding(dp(16), dp(14), dp(16), dp(14));

            TextView label = textView(Strings.previewChats(), 15.5f, savedColor("text_primary"), true);
            stage.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            GradientDrawable badgeBg = roundedRect(savedColor("badge"), dp(12));
            TextView badge = textView("12", 13f, Color.WHITE, true);
            badge.setBackground(badgeBg);
            badge.setPadding(dp(9), dp(3), dp(9), dp(3));
            stage.addView(badge);
            outer.addView(stage);

            return new PreviewHolder(outer, color -> {
                badgeBg.setColor(color);
                badge.setTextColor(contrastText(blend(savedColor("window_background"), color, (color >>> 24) / 255f)));
            });
        }

        private PreviewHolder buildDialogPreview(FrameLayout outer) {
            GradientDrawable cardBg = roundedRect(savedColor("dialog_background"), dp(14));
            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(cardBg);
            card.setPadding(dp(16), dp(12), dp(16), dp(12));

            TextView title = textView(Strings.previewDialogTitle(), 15.5f, savedColor("dialog_text"), true);
            TextView body = textView(Strings.previewDialogBody(), 13.5f, withAlpha(savedColor("dialog_text"), 210), false);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bp.topMargin = dp(2);
            card.addView(title);
            card.addView(body, bp);
            outer.addView(card);

            return new PreviewHolder(outer, color -> {
                if ("dialog_background".equals(field.key)) {
                    cardBg.setColor(color);
                } else {
                    title.setTextColor(color);
                    body.setTextColor(withAlpha(color, Math.round((color >>> 24) * 0.82f)));
                }
            });
        }

        private PreviewHolder buildSurfaceTextPreview(FrameLayout outer) {
            int bg = "window_background_gray".equals(field.key)
                    ? savedColor("window_background_gray")
                    : savedColor("window_background");
            GradientDrawable stageBg = roundedRect(bg, dp(14));
            LinearLayout stage = new LinearLayout(context);
            stage.setOrientation(LinearLayout.VERTICAL);
            stage.setBackground(stageBg);
            stage.setPadding(dp(16), dp(12), dp(16), dp(12));

            TextView primary = textView(previewPrimaryText(field.key), 15f, savedColor("text_primary"),
                    "accent".equals(field.key));
            TextView secondary = textView(Strings.previewSecondaryText(), 12.5f, savedColor("text_secondary"), false);
            View divider = new View(context);
            divider.setBackgroundColor(savedColor("divider"));

            stage.addView(primary);
            if ("divider".equals(field.key)) {
                LinearLayout.LayoutParams dpLine = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(2));
                dpLine.topMargin = dp(8);
                dpLine.bottomMargin = dp(8);
                stage.addView(divider, dpLine);
            } else {
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                sp.topMargin = dp(3);
                stage.addView(secondary, sp);
            }
            if ("divider".equals(field.key)) {
                stage.addView(secondary);
            }

            if ("selection_background".equals(field.key)) {
                primary.setPadding(dp(8), dp(4), dp(8), dp(4));
                primary.setBackground(roundedRect(savedColor("selection_background"), dp(6)));
            }

            outer.addView(stage);

            return new PreviewHolder(outer, color -> {
                switch (field.key) {
                    case "window_background":
                    case "window_background_gray":
                        stageBg.setColor(color);
                        break;
                    case "divider":
                        divider.setBackgroundColor(color);
                        break;
                    case "selection_background":
                        primary.setBackground(roundedRect(color, dp(6)));
                        break;
                    case "text_secondary":
                        secondary.setTextColor(color);
                        break;
                    default:
                        primary.setTextColor(color);
                        break;
                }
            });
        }

        private String previewPrimaryText(String key) {
            switch (key) {
                case "link":
                    return Strings.previewLink();
                case "text_disabled":
                    return Strings.previewDisabled();
                case "danger":
                    return Strings.previewStatusDanger();
                case "warning":
                    return Strings.previewStatusWarning();
                case "success":
                    return Strings.previewStatusSuccess();
                case "selection_background":
                    return Strings.previewSelection();
                default:
                    return Strings.previewSampleText();
            }
        }

        private TextView textView(String text, float sp, int color, boolean bold) {
            TextView view = new TextView(context);
            view.setText(text);
            view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
            view.setTextColor(color);
            if (bold) {
                view.setTypeface(Typeface.DEFAULT_BOLD);
            }
            return view;
        }

        private int savedColor(String fieldKey) {
            for (ThemeConfig.Field item : ThemeConfig.ALL) {
                if (item.key.equals(fieldKey)) {
                    return ThemeConfig.color(preferences, item);
                }
            }
            return 0xFF7C9BFF;
        }

        private static boolean isIncomingBubbleField(String key) {
            return "bubble_in".equals(key)
                    || "bubble_text_in".equals(key)
                    || "time_in".equals(key)
                    || "selected_in".equals(key)
                    || "reply_line_in".equals(key)
                    || "reply_name_in".equals(key)
                    || "forwarded_in".equals(key);
        }

        private static boolean isOutgoingBubbleField(String key) {
            return "bubble_out".equals(key)
                    || "bubble_text_out".equals(key)
                    || "time_out".equals(key)
                    || "selected_out".equals(key)
                    || "reply_line_out".equals(key)
                    || "reply_name_out".equals(key)
                    || "forwarded_out".equals(key);
        }

        private int dp(float value) {
            return Math.round(value * density);
        }
    }

    private interface ColorConsumer {
        void accept(int color);
    }

    private static final class PreviewHolder {
        final View container;
        private final ColorConsumer updater;

        PreviewHolder(View container, ColorConsumer updater) {
            this.container = container;
            this.updater = updater;
        }

        void update(int color) {
            updater.accept(color);
        }
    }

    private static final class GradientSliderView extends View {

        interface OnProgressListener {
            void onProgress(float progress);
        }

        private final float density;
        private final float trackHeight;
        private final float thumbRadius;
        private final boolean checkerboard;

        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint checkerLight = new Paint();
        private final Paint checkerDark = new Paint();
        private final Paint thumbShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbBackdrop = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF trackRect = new RectF();
        private final android.graphics.Path clipPath = new android.graphics.Path();

        private int startColor = Color.BLACK;
        private int endColor = Color.WHITE;
        private float progress = 1f;
        private int thumbColor = Color.WHITE;
        private OnProgressListener listener;

        GradientSliderView(Context context, boolean checkerboard) {
            super(context);
            this.checkerboard = checkerboard;
            density = context.getResources().getDisplayMetrics().density;
            trackHeight = 14f * density;
            thumbRadius = 10f * density;

            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(1f * density);
            borderPaint.setColor(0x28000000);

            checkerLight.setColor(0xFFFFFFFF);
            checkerDark.setColor(0xFFD5DAE3);

            thumbShadow.setStyle(Paint.Style.STROKE);
            thumbShadow.setStrokeWidth(4f * density);
            thumbShadow.setColor(0x40000000);

            thumbStroke.setStyle(Paint.Style.STROKE);
            thumbStroke.setStrokeWidth(2.5f * density);
            thumbStroke.setColor(Color.WHITE);

            thumbFill.setStyle(Paint.Style.FILL);
            thumbBackdrop.setStyle(Paint.Style.FILL);
            thumbBackdrop.setColor(Color.WHITE);
        }

        void setOnProgressListener(OnProgressListener listener) {
            this.listener = listener;
        }

        void setColors(int startColor, int endColor) {
            if (this.startColor != startColor || this.endColor != endColor) {
                this.startColor = startColor;
                this.endColor = endColor;
                updateShader();
                invalidate();
            }
        }

        void setProgress(float progress) {
            this.progress = Math.max(0f, Math.min(1f, progress));
            invalidate();
        }

        void setThumbColor(int color) {
            this.thumbColor = color;
            invalidate();
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            float left = thumbRadius;
            float right = Math.max(left + 1f, w - thumbRadius);
            float top = (h - trackHeight) * 0.5f;
            float bottom = top + trackHeight;
            trackRect.set(left, top, right, bottom);
            clipPath.reset();
            clipPath.addRoundRect(trackRect, trackHeight * 0.5f, trackHeight * 0.5f,
                    android.graphics.Path.Direction.CW);
            updateShader();
        }

        private void updateShader() {
            if (trackRect.width() <= 0f) {
                return;
            }
            trackPaint.setShader(new LinearGradient(
                    trackRect.left, trackRect.top, trackRect.right, trackRect.top,
                    startColor, endColor, Shader.TileMode.CLAMP));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (trackRect.width() <= 0f) {
                return;
            }
            float corner = trackHeight * 0.5f;
            if (checkerboard) {
                canvas.save();
                canvas.clipPath(clipPath);
                drawChecker(canvas, trackRect, 5f * density, checkerLight, checkerDark);
                canvas.restore();
            }
            canvas.drawRoundRect(trackRect, corner, corner, trackPaint);
            canvas.drawRoundRect(trackRect, corner, corner, borderPaint);

            float cx = trackRect.left + progress * trackRect.width();
            float cy = trackRect.centerY();
            thumbFill.setColor(thumbColor);
            canvas.drawCircle(cx, cy, thumbRadius, thumbShadow);
            if (checkerboard && (thumbColor >>> 24) < 255) {
                canvas.drawCircle(cx, cy, thumbRadius, thumbBackdrop);
            }
            canvas.drawCircle(cx, cy, thumbRadius, thumbFill);
            canvas.drawCircle(cx, cy, thumbRadius, thumbStroke);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                updateFromTouch(event.getX());
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE) {
                updateFromTouch(event.getX());
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }
                if (action == MotionEvent.ACTION_UP) {
                    performClick();
                }
                return true;
            }
            return super.onTouchEvent(event);
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }

        private void updateFromTouch(float x) {
            float width = trackRect.width();
            if (width <= 0f) {
                return;
            }
            float next = Math.max(0f, Math.min(1f, (x - trackRect.left) / width));
            progress = next;
            invalidate();
            if (listener != null) {
                listener.onProgress(next);
            }
        }
    }

    private static final class SwatchView extends View {

        private final float density;
        private final int initialColor;
        private int currentColor;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint checkerLight = new Paint();
        private final Paint checkerDark = new Paint();
        private final RectF bounds = new RectF();
        private final android.graphics.Path clipPath = new android.graphics.Path();

        SwatchView(Context context, int initialColor) {
            super(context);
            this.density = context.getResources().getDisplayMetrics().density;
            this.initialColor = initialColor;
            this.currentColor = initialColor;
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(1f * density);
            borderPaint.setColor(0x30000000);
            checkerLight.setColor(0xFFFFFFFF);
            checkerDark.setColor(0xFFD5DAE3);
        }

        void setCurrentColor(int color) {
            this.currentColor = color;
            invalidate();
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            float inset = 0.5f * density;
            bounds.set(inset, inset, w - inset, h - inset);
            clipPath.reset();
            clipPath.addRoundRect(bounds, 10f * density, 10f * density, android.graphics.Path.Direction.CW);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float mid = bounds.centerX();
            canvas.save();
            canvas.clipPath(clipPath);
            drawChecker(canvas, bounds, 6f * density, checkerLight, checkerDark);
            paint.setColor(initialColor);
            canvas.drawRect(bounds.left, bounds.top, mid, bounds.bottom, paint);
            paint.setColor(currentColor);
            canvas.drawRect(mid, bounds.top, bounds.right, bounds.bottom, paint);
            canvas.restore();
            canvas.drawRoundRect(bounds, 10f * density, 10f * density, borderPaint);
        }
    }

    private static final class CheckerboardDrawable extends android.graphics.drawable.Drawable {

        private final float cellSize;
        private final float cornerRadius;
        private final Paint light = new Paint();
        private final Paint dark = new Paint();
        private final android.graphics.Path clip = new android.graphics.Path();
        private final RectF rect = new RectF();

        CheckerboardDrawable(float cellSize, float cornerRadius) {
            this.cellSize = cellSize;
            this.cornerRadius = cornerRadius;
            light.setColor(0xFFFFFFFF);
            dark.setColor(0xFFD5DAE3);
        }

        @Override
        protected void onBoundsChange(android.graphics.Rect bounds) {
            super.onBoundsChange(bounds);
            rect.set(bounds);
            clip.reset();
            clip.addRoundRect(rect, cornerRadius, cornerRadius, android.graphics.Path.Direction.CW);
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.save();
            canvas.clipPath(clip);
            drawChecker(canvas, rect, cellSize, light, dark);
            canvas.restore();
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.OPAQUE;
        }
    }

    private static void drawChecker(Canvas canvas, RectF rect, float cell, Paint light, Paint dark) {
        canvas.drawRect(rect, light);
        int rows = (int) Math.ceil(rect.height() / cell);
        int cols = (int) Math.ceil(rect.width() / cell);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (((r + c) & 1) == 1) {
                    float left = rect.left + c * cell;
                    float top = rect.top + r * cell;
                    canvas.drawRect(left, top, left + cell, top + cell, dark);
                }
            }
        }
    }

    private static GradientDrawable roundedRect(int color, float radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private static android.graphics.drawable.Drawable ripple(int fill, int rippleColor, float radius) {
        GradientDrawable content = roundedRect(fill, radius);
        GradientDrawable mask = roundedRect(Color.WHITE, radius);
        if (Build.VERSION.SDK_INT >= 21) {
            return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
        }
        return content;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
    }

    private static int blend(int base, int overlay, float amount) {
        float bounded = Math.max(0f, Math.min(1f, amount));
        int red = Math.round(((base >> 16) & 0xFF) * (1f - bounded) + ((overlay >> 16) & 0xFF) * bounded);
        int green = Math.round(((base >> 8) & 0xFF) * (1f - bounded) + ((overlay >> 8) & 0xFF) * bounded);
        int blue = Math.round((base & 0xFF) * (1f - bounded) + (overlay & 0xFF) * bounded);
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    private static int contrastText(int background) {
        double r = ((background >> 16) & 0xFF) / 255.0;
        double g = ((background >> 8) & 0xFF) / 255.0;
        double b = (background & 0xFF) / 255.0;
        double luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        return luminance > 0.56 ? 0xFF12161E : Color.WHITE;
    }
}
