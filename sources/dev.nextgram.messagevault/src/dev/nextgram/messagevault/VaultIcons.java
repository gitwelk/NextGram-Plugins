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
        SEARCH,
        CLOSE,
        TRASH,
        PLAY,
        PAUSE,
        FILE,
        ARCHIVE,
        CHAT,
        COPY,
        VIDEO_PLAY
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
            stroke.setStrokeWidth(Math.max(1.5f, 1.8f * density));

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
                case SEARCH:
                    stroke.setStrokeWidth(Math.max(1.5f, 1.9f * s));
                    canvas.drawCircle(10.5f * s, 10.5f * s, 6f * s, stroke);
                    canvas.drawLine(15.2f * s, 15.2f * s, 20f * s, 20f * s, stroke);
                    break;
                case CLOSE:
                    stroke.setStrokeWidth(Math.max(1.5f, 1.9f * s));
                    canvas.drawLine(6.5f * s, 6.5f * s, 17.5f * s, 17.5f * s, stroke);
                    canvas.drawLine(17.5f * s, 6.5f * s, 6.5f * s, 17.5f * s, stroke);
                    break;
                case TRASH:
                    stroke.setStrokeWidth(Math.max(1.4f, 1.7f * s));
                    canvas.drawLine(4.5f * s, 7f * s, 19.5f * s, 7f * s, stroke);
                    path.reset();
                    path.moveTo(9.5f * s, 7f * s);
                    path.lineTo(9.5f * s, 5f * s);
                    path.lineTo(14.5f * s, 5f * s);
                    path.lineTo(14.5f * s, 7f * s);
                    canvas.drawPath(path, stroke);
                    path.reset();
                    path.moveTo(6.5f * s, 7f * s);
                    path.lineTo(7.4f * s, 18.5f * s);
                    path.quadTo(7.5f * s, 20f * s, 9f * s, 20f * s);
                    path.lineTo(15f * s, 20f * s);
                    path.quadTo(16.5f * s, 20f * s, 16.6f * s, 18.5f * s);
                    path.lineTo(17.5f * s, 7f * s);
                    canvas.drawPath(path, stroke);
                    canvas.drawLine(10.3f * s, 10.5f * s, 10.3f * s, 16.2f * s, stroke);
                    canvas.drawLine(13.7f * s, 10.5f * s, 13.7f * s, 16.2f * s, stroke);
                    break;
                case PLAY:
                case VIDEO_PLAY:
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
                case FILE:
                    stroke.setStrokeWidth(Math.max(1.4f, 1.7f * s));
                    path.reset();
                    path.moveTo(7f * s, 3.8f * s);
                    path.lineTo(13.8f * s, 3.8f * s);
                    path.lineTo(18f * s, 8f * s);
                    path.lineTo(18f * s, 19.2f * s);
                    path.quadTo(18f * s, 20.5f * s, 16.7f * s, 20.5f * s);
                    path.lineTo(7f * s, 20.5f * s);
                    path.quadTo(5.7f * s, 20.5f * s, 5.7f * s, 19.2f * s);
                    path.lineTo(5.7f * s, 5.1f * s);
                    path.quadTo(5.7f * s, 3.8f * s, 7f * s, 3.8f * s);
                    path.close();
                    canvas.drawPath(path, stroke);
                    path.reset();
                    path.moveTo(13.5f * s, 4f * s);
                    path.lineTo(13.5f * s, 8.2f * s);
                    path.lineTo(17.8f * s, 8.2f * s);
                    canvas.drawPath(path, stroke);
                    canvas.drawLine(9f * s, 13f * s, 14.8f * s, 13f * s, stroke);
                    canvas.drawLine(9f * s, 16.2f * s, 13f * s, 16.2f * s, stroke);
                    break;
                case ARCHIVE:
                    stroke.setStrokeWidth(Math.max(1.6f, 1.7f * s));
                    rect.set(3.5f * s, 4.5f * s, 20.5f * s, 8.8f * s);
                    canvas.drawRoundRect(rect, 1.5f * s, 1.5f * s, stroke);
                    path.reset();
                    path.moveTo(5.2f * s, 8.8f * s);
                    path.lineTo(5.2f * s, 18.2f * s);
                    path.quadTo(5.2f * s, 19.8f * s, 6.8f * s, 19.8f * s);
                    path.lineTo(17.2f * s, 19.8f * s);
                    path.quadTo(18.8f * s, 19.8f * s, 18.8f * s, 18.2f * s);
                    path.lineTo(18.8f * s, 8.8f * s);
                    canvas.drawPath(path, stroke);
                    canvas.drawLine(9.5f * s, 13.2f * s, 14.5f * s, 13.2f * s, stroke);
                    break;
                case CHAT:
                    stroke.setStrokeWidth(Math.max(1.3f, 1.65f * s));
                    path.reset();
                    path.moveTo(5.5f * s, 5.5f * s);
                    path.lineTo(18.5f * s, 5.5f * s);
                    path.quadTo(20f * s, 5.5f * s, 20f * s, 7f * s);
                    path.lineTo(20f * s, 15f * s);
                    path.quadTo(20f * s, 16.5f * s, 18.5f * s, 16.5f * s);
                    path.lineTo(10f * s, 16.5f * s);
                    path.lineTo(5.5f * s, 20f * s);
                    path.lineTo(5.5f * s, 16.5f * s);
                    path.quadTo(4f * s, 16.5f * s, 4f * s, 15f * s);
                    path.lineTo(4f * s, 7f * s);
                    path.quadTo(4f * s, 5.5f * s, 5.5f * s, 5.5f * s);
                    path.close();
                    canvas.drawPath(path, stroke);
                    break;
                case COPY:
                    stroke.setStrokeWidth(Math.max(1.3f, 1.65f * s));
                    rect.set(8.5f * s, 8.5f * s, 18.5f * s, 19.5f * s);
                    canvas.drawRoundRect(rect, 1.8f * s, 1.8f * s, stroke);
                    path.reset();
                    path.moveTo(6.5f * s, 15.5f * s);
                    path.lineTo(5.8f * s, 15.5f * s);
                    path.quadTo(4.5f * s, 15.5f * s, 4.5f * s, 14.2f * s);
                    path.lineTo(4.5f * s, 5.8f * s);
                    path.quadTo(4.5f * s, 4.5f * s, 5.8f * s, 4.5f * s);
                    path.lineTo(13.8f * s, 4.5f * s);
                    path.quadTo(15f * s, 4.5f * s, 15f * s, 5.8f * s);
                    path.lineTo(15f * s, 6.5f * s);
                    canvas.drawPath(path, stroke);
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
