package com.royan.taptowake;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Tema "Synthwave": ungu neon + biru listrik di atas latar indigo gelap, sudut membulat. */
final class UiKit {

    static final int BG = 0xFF0B0716;
    static final int PANEL = 0xFF120B22;
    static final int PANEL_DEEP = 0xFF0B0716;
    static final int ACCENT = 0xFFC27BFF;     // ungu neon (utama)
    static final int ACCENT_STRONG = 0xFFB44CFF;
    static final int ACCENT2 = 0xFF6FA2FF;    // biru listrik (pendamping)
    static final int ACCENT2_STRONG = 0xFF3D8BFF;
    static final int HOT = 0xFFFF6FD8;        // pink-ungu untuk aksi "bahaya" (kunci, nonaktifkan)
    static final int TEXT = 0xFFEDE6FF;
    static final int DIM = 0xFFA99BC9;
    static final int OFF = 0xFF3A2C5C;
    static final int LINE = 0x55B44CFF;

    private static Typeface body;
    private static Typeface bodyBold;
    private static Typeface display;

    private UiKit() {
    }

    static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    static int alpha(int color, int a) {
        return (color & 0x00FFFFFF) | (a << 24);
    }

    // ---------------------------------------------------------------- font

    private static Typeface load(Context c, String file, Typeface fallback) {
        try {
            return Typeface.createFromAsset(c.getAssets(), "fonts/" + file);
        } catch (Exception e) {
            return fallback;
        }
    }

    static Typeface body(Context c) {
        if (body == null) body = load(c, "Rajdhani-SemiBold.ttf", Typeface.DEFAULT);
        return body;
    }

    static Typeface bodyBold(Context c) {
        if (bodyBold == null) bodyBold = load(c, "Rajdhani-Bold.ttf", Typeface.DEFAULT_BOLD);
        return bodyBold;
    }

    static Typeface display(Context c) {
        if (display == null) display = load(c, "Orbitron-Bold.ttf", Typeface.DEFAULT_BOLD);
        return display;
    }

    // ------------------------------------------------------------ drawable

    /** Latar: grid ungu-biru sangat tipis + cahaya ungu lembut di atas. */
    static final class GridBackground extends Drawable {
        private final Paint fill = new Paint();
        private final Paint lineV = new Paint();
        private final Paint lineH = new Paint();
        private final Paint glow = new Paint();
        private final float cell;
        private final float glowR;

        GridBackground(Context c) {
            cell = dp(c, 26);
            glowR = dp(c, 320);
            fill.setColor(BG);
            lineV.setColor(0x103D8BFF);
            lineH.setColor(0x12B44CFF);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            canvas.drawRect(b, fill);
            for (float x = b.left; x <= b.right; x += cell) {
                canvas.drawLine(x, b.top, x, b.bottom, lineV);
            }
            for (float y = b.top; y <= b.bottom; y += cell) {
                canvas.drawLine(b.left, y, b.right, y, lineH);
            }
            glow.setShader(new RadialGradient(b.exactCenterX(), b.top, glowR,
                    0x30B44CFF, 0x00B44CFF, Shader.TileMode.CLAMP));
            canvas.drawRect(b.left, b.top, b.right, b.top + glowR, glow);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }

    static GradientDrawable rounded(int fill, int stroke, float strokePx, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radiusPx);
        if (strokePx > 0) g.setStroke((int) strokePx, stroke);
        return g;
    }

    /** Garis pemisah gradasi biru → ungu. */
    static View gradientLine(Context c, int heightDp, int topDp) {
        View v = new View(c);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{ACCENT2_STRONG, ACCENT_STRONG, alpha(ACCENT_STRONG, 0)});
        setBg(v, g);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(c, heightDp));
        p.topMargin = dp(c, topDp);
        v.setLayoutParams(p);
        return v;
    }

    // ------------------------------------------------------------- widget

    @SuppressWarnings("deprecation")
    static void setBg(View v, Drawable d) {
        v.setBackgroundDrawable(d);
    }

    static TextView label(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(bold ? bodyBold(c) : body(c));
        return t;
    }

    static TextView mono(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.MONOSPACE);
        return t;
    }

    static LinearLayout.LayoutParams matchWrap(Context c, int topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(c, topDp);
        return p;
    }

    /** Kartu membulat bertajuk, mis. "WAKE_TRIGGER". */
    static LinearLayout card(Context c, String title) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        setBg(l, rounded(PANEL, LINE, dp(c, 1), dp(c, 16)));
        l.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 14));
        l.setLayoutParams(matchWrap(c, 12));
        TextView t = new TextView(c);
        t.setText(title);
        t.setTextSize(11f);
        t.setTextColor(ACCENT);
        t.setTypeface(display(c));
        l.addView(t);
        l.addView(gradientLine(c, 1, 8));
        return l;
    }

    /** Kotak dalam kartu (mis. uji sensor). */
    static LinearLayout inset(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        setBg(l, rounded(PANEL_DEEP, 0x333D8BFF, dp(c, 1), dp(c, 12)));
        l.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
        l.setLayoutParams(matchWrap(c, 10));
        return l;
    }

    static TextView button(Context c, String text, int accent, View.OnClickListener click) {
        TextView t = label(c, text, 15f, accent, true);
        t.setGravity(Gravity.CENTER);
        StateListDrawable sl = new StateListDrawable();
        sl.addState(new int[]{android.R.attr.state_pressed},
                rounded(alpha(accent, 0x44), accent, dp(c, 1.5f), dp(c, 14)));
        sl.addState(new int[]{}, rounded(alpha(accent, 0x14), alpha(accent, 0xB0), dp(c, 1.5f), dp(c, 14)));
        setBg(t, sl);
        t.setPadding(dp(c, 14), dp(c, 11), dp(c, 14), dp(c, 11));
        t.setLayoutParams(matchWrap(c, 10));
        t.setClickable(true);
        t.setOnClickListener(click);
        return t;
    }

    /** Paint garis bercahaya untuk ikon. Pemanggil wajib setLayerType(SOFTWARE) agar glow tampil. */
    static Paint iconPaint(Context c, int color, float strokeDp, float glowDp) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(dp(c, strokeDp));
        p.setColor(color);
        if (glowDp > 0) p.setShadowLayer(dp(c, glowDp), 0, 0, alpha(color, 0xAA));
        return p;
    }

    static LinearGradient purpleBlue(float x0, float y0, float x1, float y1) {
        return new LinearGradient(x0, y0, x1, y1, ACCENT2_STRONG, ACCENT_STRONG, Shader.TileMode.CLAMP);
    }
}
