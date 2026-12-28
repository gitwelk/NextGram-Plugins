package dev.nextgram.messagevault;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

final class VaultIcons {

    enum Type {
        BACK,
        PLAY,
        PAUSE
    }

    private VaultIcons() {
    }

    static Drawable of(Type type, int color, float density) {
        return new VectorDrawable(type, color, density);
    }

    private static final class VectorDrawable extends Drawable {

        private final Type type;
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();
        private final float density;

        VectorDrawable(Type type, int color, float density) {
            this.type = type;
            this.density = density;
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            stroke.setColor(color);
            stroke.setStrokeWidth(Math.max(1.5f, 2f * density));

            fill.setStyle(Paint.Style.FILL);
            fill.setColor(color);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            float w = bounds.width();
            float h = bounds.height();
            float cx = bounds.exactCenterX();
            float cy = bounds.exactCenterY();
            float s = Math.min(w, h) / 24f;

            canvas.save();
            canvas.translate(cx - 12f * s, cy - 12f * s);

            switch (type) {
                case BACK:
                    stroke.setStrokeWidth(Math.max(1.5f, 2f * s));
                    path.reset();
                    path.moveTo(15f * s, 5.5f * s);
                    path.lineTo(8.5f * s, 12f * s);
                    path.lineTo(15f * s, 18.5f * s);
                    canvas.drawPath(path, stroke);
                    break;
                case PLAY:
                    path.reset();
                    path.moveTo(8.5f * s, 5.5f * s);
                    path.lineTo(19f * s, 12f * s);
                    path.lineTo(8.5f * s, 18.5f * s);
                    path.close();
                    canvas.drawPath(path, fill);
                    break;
                case PAUSE:
                    rect.set(7f * s, 5.5f * s, 10.5f * s, 18.5f * s);
                    canvas.drawRoundRect(rect, 1.2f * s, 1.2f * s, fill);
                    rect.set(13.5f * s, 5.5f * s, 17f * s, 18.5f * s);
                    canvas.drawRoundRect(rect, 1.2f * s, 1.2f * s, fill);
                    break;
            }

            canvas.restore();
        }

        @Override
        public void setAlpha(int alpha) {
            stroke.setAlpha(alpha);
            fill.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            stroke.setColorFilter(colorFilter);
            fill.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }

        @Override
        public int getIntrinsicWidth() {
            return Math.round(24 * density);
        }

        @Override
        public int getIntrinsicHeight() {
            return Math.round(24 * density);
        }
    }
}
