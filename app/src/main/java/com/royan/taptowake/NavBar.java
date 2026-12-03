package com.royan.taptowake;

import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Bilah navigasi tipis yang menempel di bawah layar: BACK / HOME / RECENT.
 * Opsional, karena ia menutupi sedikit bagian bawah aplikasi yang sedang dibuka.
 */
final class NavBar {

    private final Context ctx;
    private final WindowManager wm;
    private final float density;
    private LinearLayout bar;

    NavBar(Context ctx) {
        this.ctx = ctx;
        this.wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
        this.density = ctx.getResources().getDisplayMetrics().density;
    }

    private int dp(int v) {
        return (int) (v * density + 0.5f);
    }

    private TextView key(String text, View.OnClickListener click) {
        TextView t = new TextView(ctx);
        t.setText(text);
        t.setTextColor(UiKit.CYAN);
        t.setTextSize(13f);
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        t.setClickable(true);
        t.setOnClickListener(click);
        return t;
    }

    void show() {
        if (bar != null) return;
        bar = new LinearLayout(ctx);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(0xE6070B10);

        bar.addView(key("<  BACK", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavService.back(ctx);
            }
        }));
        bar.addView(key("O  HOME", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavService.home(ctx);
            }
        }));
        TextView recent = key("[]  RECENT", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavService.recents(ctx);
            }
        });
        recent.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                NavService.clearBackground(ctx);
                return true;
            }
        });
        bar.addView(recent);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, dp(40),
                WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.BOTTOM;
        try {
            wm.addView(bar, lp);
            Diag.log("OVERLAY bilah nav tampil");
        } catch (Exception ex) {
            Diag.log("OVERLAY bilah nav GAGAL: " + ex.getClass().getSimpleName() + " " + ex.getMessage());
            bar = null;   // izin jendela melayang ditolak
        }
    }

    void hide() {
        if (bar == null) return;
        try {
            wm.removeView(bar);
        } catch (Exception ignored) {
        }
        bar = null;
    }
}
