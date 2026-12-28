package dev.nextgram.changemytheme;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.view.MotionEvent;
import android.view.View;

final class ColorWheelView extends View {

    interface OnChangeListener {
        void onChange(float hue, float saturation);
    }

    private static final int[] HUE_COLORS = new int[]{
            0xFFFF0000,
            0xFFFFFF00,
            0xFF00FF00,
            0xFF00FFFF,
            0xFF0000FF,
            0xFFFF00FF,
            0xFFFF0000
    };

    private final Paint huePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint saturationPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final float density;
    private final float thumbRadius;
    private final float[] hsv = new float[]{0f, 0f, 1f};

    private float centerX;
    private float centerY;
    private float radius;
    private OnChangeListener listener;

    ColorWheelView(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        thumbRadius = 11f * density;

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(1f * density);
        ringPaint.setColor(0x28000000);

        thumbShadowPaint.setStyle(Paint.Style.STROKE);
        thumbShadowPaint.setStrokeWidth(4.5f * density);
        thumbShadowPaint.setColor(0x44000000);

        thumbStrokePaint.setStyle(Paint.Style.STROKE);
        thumbStrokePaint.setStrokeWidth(2.5f * density);
        thumbStrokePaint.setColor(Color.WHITE);

        thumbFillPaint.setStyle(Paint.Style.FILL);
    }

    void setOnChangeListener(OnChangeListener listener) {
        this.listener = listener;
    }

    void setHsv(float hue, float saturation, float value) {
        hsv[0] = normalizeHue(hue);
        hsv[1] = clamp01(saturation);
        hsv[2] = clamp01(value);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desired = Math.round(220f * density);
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int heightMode = MeasureSpec.getMode(heightMeasureSpec);
        int heightSize = MeasureSpec.getSize(heightMeasureSpec);

        int width = widthMode == MeasureSpec.UNSPECIFIED ? desired : Math.min(widthSize, desired);
        int height = heightMode == MeasureSpec.UNSPECIFIED ? desired : Math.min(heightSize, desired);
        int size = Math.max(Math.round(140f * density), Math.min(width, height));
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        centerX = w * 0.5f;
        centerY = h * 0.5f;
        radius = Math.max(1f, Math.min(w, h) * 0.5f - thumbRadius - 2f * density);
        huePaint.setShader(new SweepGradient(centerX, centerY, HUE_COLORS, null));
        saturationPaint.setShader(new RadialGradient(
                centerX, centerY, radius,
                0xFFFFFFFF, 0x00FFFFFF,
                Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (radius <= 0f) {
            return;
        }
        canvas.drawCircle(centerX, centerY, radius, huePaint);
        canvas.drawCircle(centerX, centerY, radius, saturationPaint);

        int darkness = Math.round((1f - hsv[2]) * 255f);
        if (darkness > 0) {
            valuePaint.setColor(darkness << 24);
            canvas.drawCircle(centerX, centerY, radius, valuePaint);
        }

        canvas.drawCircle(centerX, centerY, radius, ringPaint);

        double angle = Math.toRadians(hsv[0]);
        float distance = hsv[1] * radius;
        float tx = centerX + (float) (Math.cos(angle) * distance);
        float ty = centerY + (float) (Math.sin(angle) * distance);

        thumbFillPaint.setColor(Color.HSVToColor(hsv));
        canvas.drawCircle(tx, ty, thumbRadius, thumbShadowPaint);
        canvas.drawCircle(tx, ty, thumbRadius, thumbFillPaint);
        canvas.drawCircle(tx, ty, thumbRadius, thumbStrokePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            updateFromTouch(event.getX(), event.getY());
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            updateFromTouch(event.getX(), event.getY());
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

    private void updateFromTouch(float x, float y) {
        float dx = x - centerX;
        float dy = y - centerY;
        float distance = (float) Math.hypot(dx, dy);
        float saturation = clamp01(distance / radius);
        float hue = normalizeHue((float) Math.toDegrees(Math.atan2(dy, dx)));
        hsv[0] = hue;
        hsv[1] = saturation;
        invalidate();
        if (listener != null) {
            listener.onChange(hsv[0], hsv[1]);
        }
    }

    private static float normalizeHue(float hue) {
        float value = hue % 360f;
        return value < 0f ? value + 360f : value;
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
