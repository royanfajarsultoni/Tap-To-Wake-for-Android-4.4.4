package com.royan.taptowake;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Ikon garis (stroke) yang digambar langsung dengan Path, dalam kotak 24x24 unit.
 * Pengganti VectorDrawable, yang belum ada di Android 4.4.
 */
final class Icons {

    static final int BACK = 1;
    static final int HOME = 2;
    static final int RECENT = 3;
    static final int VOL_UP = 4;
    static final int VOL_DOWN = 5;
    static final int POWER = 6;
    static final int TORCH = 7;
    static final int CLOSE = 8;
    static final int TAP = 9;
    static final int WAVE = 10;
    static final int SHIELD = 11;
    static final int LAYERS = 12;
    static final int PULSE = 13;
    static final int BUBBLE = 14;
    static final int NAVBAR = 15;

    private Icons() {
    }

    /** Menggambar ikon berukuran sizePx dengan pusat (cx, cy). Paint harus bergaya STROKE. */
    static void draw(Canvas c, int icon, float cx, float cy, float sizePx, Paint p) {
        float s = sizePx / 24f;
        float oldWidth = p.getStrokeWidth();
        c.save();
        c.translate(cx - sizePx / 2f, cy - sizePx / 2f);
        c.scale(s, s);
        p.setStrokeWidth(oldWidth / s);   // ketebalan tetap dalam piksel
        c.drawPath(path(icon), p);
        c.restore();
        p.setStrokeWidth(oldWidth);
    }

    static Path path(int icon) {
        Path h = new Path();
        switch (icon) {
            case BACK:
                h.moveTo(15, 5); h.lineTo(8, 12); h.lineTo(15, 19);
                break;
            case HOME:
                h.moveTo(4, 11); h.lineTo(12, 4); h.lineTo(20, 11); h.lineTo(20, 20);
                h.lineTo(15, 20); h.lineTo(15, 14); h.lineTo(9, 14); h.lineTo(9, 20);
                h.lineTo(4, 20); h.close();
                break;
            case RECENT:
                h.addRect(4, 4, 15, 15, Path.Direction.CW);
                h.moveTo(9, 20); h.lineTo(20, 20); h.lineTo(20, 9);
                break;
            case VOL_UP:
                speaker(h);
                h.moveTo(17, 12); h.lineTo(21, 12); h.moveTo(19, 10); h.lineTo(19, 14);
                break;
            case VOL_DOWN:
                speaker(h);
                h.moveTo(17, 12); h.lineTo(21, 12);
                break;
            case POWER:
                h.moveTo(12, 3); h.lineTo(12, 11);
                h.addArc(new RectF(4, 5.1f, 20, 21.1f), -44.5f, 269f);
                break;
            case TORCH:
                h.moveTo(8, 3); h.lineTo(16, 3); h.lineTo(16, 7); h.lineTo(14, 10);
                h.lineTo(14, 21); h.lineTo(10, 21); h.lineTo(10, 10); h.lineTo(8, 7); h.close();
                h.moveTo(12, 13); h.lineTo(12, 16);
                break;
            case CLOSE:
                h.moveTo(6, 6); h.lineTo(18, 18); h.moveTo(18, 6); h.lineTo(6, 18);
                break;
            case TAP:
                h.addCircle(12, 12, 3, Path.Direction.CW);
                h.addCircle(12, 12, 8, Path.Direction.CW);
                break;
            case WAVE:
            case PULSE:
                h.moveTo(3, 12); h.lineTo(7, 12); h.lineTo(9.5f, 6); h.lineTo(14, 18);
                h.lineTo(16.5f, 12); h.lineTo(21, 12);
                break;
            case SHIELD:
                h.moveTo(12, 3); h.lineTo(19, 6); h.lineTo(19, 11);
                h.cubicTo(19, 16, 16, 19, 12, 21); h.cubicTo(8, 19, 5, 16, 5, 11);
                h.lineTo(5, 6); h.close();
                break;
            case LAYERS:
                h.moveTo(12, 4); h.lineTo(20, 8); h.lineTo(12, 12); h.lineTo(4, 8); h.close();
                h.moveTo(4, 12); h.lineTo(12, 16); h.lineTo(20, 12);
                h.moveTo(4, 16); h.lineTo(12, 20); h.lineTo(20, 16);
                break;
            case BUBBLE:
                h.addCircle(12, 12, 8, Path.Direction.CW);
                h.addCircle(12, 12, 3, Path.Direction.CW);
                break;
            case NAVBAR:
                h.addRect(3, 15, 21, 20, Path.Direction.CW);
                h.moveTo(7, 17.5f); h.lineTo(8, 17.5f);
                h.moveTo(11.5f, 17.5f); h.lineTo(12.5f, 17.5f);
                h.moveTo(16, 17.5f); h.lineTo(17, 17.5f);
                break;
            default:
                break;
        }
        return h;
    }

    private static void speaker(Path h) {
        h.moveTo(4, 9); h.lineTo(8, 9); h.lineTo(13, 5); h.lineTo(13, 19);
        h.lineTo(8, 15); h.lineTo(4, 15); h.close();
    }
}
