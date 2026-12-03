package com.royan.taptowake;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.view.MotionEvent;
import android.view.View;

/** Komponen gambar kustom tema synthwave (semua digambar dengan Canvas, aman untuk 4.4). */
final class Widgets {

    private Widgets() {
    }

    /** Hanya ikon, tanpa latar. */
    static final class IconView extends View {
        private final Paint p;
        private int icon;
        private final float sizePx;

        IconView(Context c, int icon, int color, float sizeDp) {
            super(c);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            this.icon = icon;
            this.sizePx = UiKit.dp(c, sizeDp);
            p = UiKit.iconPaint(c, color, 2f, 3f);
        }

        void setColor(int color) {
            p.setColor(color);
            p.setShadowLayer(UiKit.dp(getContext(), 3), 0, 0, UiKit.alpha(color, 0xAA));
            invalidate();
        }

        @Override
        protected void onMeasure(int w, int h) {
            int s = (int) sizePx + UiKit.dp(getContext(), 8);
            setMeasuredDimension(resolveSize(s, w), resolveSize(s, h));
        }

        @Override
        protected void onDraw(Canvas c) {
            Icons.draw(c, icon, getWidth() / 2f, getHeight() / 2f, sizePx, p);
        }
    }

    /** Sakelar pil neon dengan kenop beranimasi. */
    static final class NeonSwitch extends View {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint knob = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private float pos;          // 0 = OFF, 1 = ON
        private boolean on;
        private final int accent;

        NeonSwitch(Context c, boolean initial, int accent) {
            super(c);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            this.accent = accent;
            on = initial;
            pos = on ? 1f : 0f;
        }

        boolean isOn() {
            return on;
        }

        void setOn(boolean value, boolean animate) {
            on = value;
            if (!animate) {
                pos = on ? 1f : 0f;
                invalidate();
                return;
            }
            ValueAnimator a = ValueAnimator.ofFloat(pos, on ? 1f : 0f);
            a.setDuration(160);
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator v) {
                    pos = (Float) v.getAnimatedValue();
                    invalidate();
                }
            });
            a.start();
        }

        @Override
        protected void onMeasure(int w, int h) {
            Context c = getContext();
            setMeasuredDimension(UiKit.dp(c, 50), UiKit.dp(c, 30));
        }

        @Override
        protected void onDraw(Canvas c) {
            float pad = UiKit.dp(getContext(), 4);
            float h = getHeight() - pad * 2;
            r.set(pad, pad, getWidth() - pad, pad + h);
            int col = blend(UiKit.OFF, accent, pos);

            track.setStyle(Paint.Style.FILL);
            track.setColor(UiKit.alpha(col, (int) (0x22 + 0x30 * pos)));
            track.clearShadowLayer();
            c.drawRoundRect(r, h / 2, h / 2, track);
            track.setStyle(Paint.Style.STROKE);
            track.setStrokeWidth(UiKit.dp(getContext(), 1.5f));
            track.setColor(col);
            if (pos > 0.5f) track.setShadowLayer(UiKit.dp(getContext(), 5), 0, 0, UiKit.alpha(accent, 0x99));
            c.drawRoundRect(r, h / 2, h / 2, track);

            float kr = h / 2 - UiKit.dp(getContext(), 3);
            float kx = r.left + h / 2 + (r.width() - h) * pos;
            knob.setColor(pos > 0.5f ? accent : UiKit.DIM);
            if (pos > 0.5f) knob.setShadowLayer(UiKit.dp(getContext(), 6), 0, 0, accent);
            else knob.clearShadowLayer();
            c.drawCircle(kx, r.centerY(), kr, knob);
        }
    }

    /** Bar bersegmen (0..100, langkah 5) yang bisa disentuh/digeser. */
    static final class SegmentBar extends View {
        interface OnChange {
            void onChanging(int value);

            void onChanged(int value);
        }

        private static final int SEGMENTS = 20;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private int value;
        private final OnChange cb;

        SegmentBar(Context c, int initial, OnChange cb) {
            super(c);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            value = initial;
            this.cb = cb;
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(MeasureSpec.getSize(w), UiKit.dp(getContext(), 32));
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE || a == MotionEvent.ACTION_UP) {
                getParent().requestDisallowInterceptTouchEvent(a != MotionEvent.ACTION_UP);
                float f = e.getX() / getWidth();
                int seg = (int) Math.ceil(f * SEGMENTS);
                if (seg < 1) seg = 1;
                if (seg > SEGMENTS) seg = SEGMENTS;
                int v = seg * (100 / SEGMENTS);
                if (v != value) {
                    value = v;
                    invalidate();
                    cb.onChanging(v);
                }
                if (a == MotionEvent.ACTION_UP) cb.onChanged(value);
                return true;
            }
            return super.onTouchEvent(e);
        }

        @Override
        protected void onDraw(Canvas c) {
            float gap = UiKit.dp(getContext(), 3);
            float segH = UiKit.dp(getContext(), 10);
            float top = (getHeight() - segH) / 2f;
            float w = (getWidth() - gap * (SEGMENTS - 1)) / SEGMENTS;
            int filled = value / (100 / SEGMENTS);
            for (int i = 0; i < SEGMENTS; i++) {
                float x = i * (w + gap);
                r.set(x, top, x + w, top + segH);
                if (i < filled) {
                    int col = blend(UiKit.ACCENT2_STRONG, UiKit.ACCENT_STRONG, i / (float) (SEGMENTS - 1));
                    p.setColor(col);
                    if (i == filled - 1) p.setShadowLayer(UiKit.dp(getContext(), 7), 0, 0, col);
                    else p.clearShadowLayer();
                } else {
                    p.clearShadowLayer();
                    p.setColor(0xFF241A3D);
                }
                c.drawRoundRect(r, segH / 3, segH / 3, p);
            }
        }
    }

    /** Cincin status: busur gradasi ungu-biru sepanjang jumlah status yang OK, logo power di tengah. */
    static final class StatusRing extends View {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dash = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint icon;
        private final RectF r = new RectF();
        private float fraction = 1f;
        private float shown = 0f;

        StatusRing(Context c) {
            super(c);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            track.setStyle(Paint.Style.STROKE);
            track.setColor(0x26B44CFF);
            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeCap(Paint.Cap.ROUND);
            dash.setStyle(Paint.Style.STROKE);
            dash.setColor(0x806FA2FF);
            dash.setStrokeWidth(UiKit.dp(c, 1));
            dash.setPathEffect(new DashPathEffect(new float[]{UiKit.dp(c, 2), UiKit.dp(c, 4)}, 0));
            icon = UiKit.iconPaint(c, UiKit.TEXT, 2.4f, 4f);
        }

        void setFraction(float f) {
            fraction = f;
            ValueAnimator a = ValueAnimator.ofFloat(shown, f);
            a.setDuration(600);
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator v) {
                    shown = (Float) v.getAnimatedValue();
                    invalidate();
                }
            });
            a.start();
        }

        @Override
        protected void onMeasure(int w, int h) {
            int s = UiKit.dp(getContext(), 88);
            setMeasuredDimension(s, s);
        }

        @Override
        protected void onDraw(Canvas c) {
            Context ctx = getContext();
            float sw = UiKit.dp(ctx, 7);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float rad = cx - sw - UiKit.dp(ctx, 4);
            r.set(cx - rad, cy - rad, cx + rad, cy + rad);
            track.setStrokeWidth(sw);
            c.drawOval(r, track);
            arc.setStrokeWidth(sw);
            arc.setShader(new SweepGradient(cx, cy,
                    new int[]{UiKit.ACCENT_STRONG, UiKit.ACCENT2_STRONG, UiKit.ACCENT_STRONG}, null));
            arc.setShadowLayer(UiKit.dp(ctx, 6), 0, 0, UiKit.alpha(UiKit.ACCENT_STRONG, 0xAA));
            if (shown > 0.01f) c.drawArc(r, -90, 360 * shown, false, arc);
            c.drawCircle(cx, cy, rad - UiKit.dp(ctx, 10), dash);
            icon.setColor(fraction >= 0.99f ? UiKit.TEXT : UiKit.HOT);
            Icons.draw(c, Icons.POWER, cx, cy, UiKit.dp(ctx, 30), icon);
        }
    }

    static int blend(int a, int b, float t) {
        if (t < 0) t = 0;
        if (t > 1) t = 1;
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return 0xFF000000
                | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8)
                | (int) (ab + (bb - ab) * t);
    }

}
