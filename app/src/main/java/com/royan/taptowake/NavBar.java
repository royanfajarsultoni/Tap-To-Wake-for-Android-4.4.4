package com.royan.taptowake;

import android.content.Context;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;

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

    private View key(int icon, View.OnClickListener click) {
        android.widget.FrameLayout f = new android.widget.FrameLayout(ctx);
        android.graphics.drawable.StateListDrawable sl = new android.graphics.drawable.StateListDrawable();
        sl.addState(new int[]{android.R.attr.state_pressed},
                new android.graphics.drawable.ColorDrawable(0x33B44CFF));
        sl.addState(new int[]{}, new android.graphics.drawable.ColorDrawable(0x00000000));
        UiKit.setBg(f, sl);
        Widgets.IconView iv = new Widgets.IconView(ctx, icon, UiKit.ACCENT, 20);
        f.addView(iv, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        f.setClickable(true);
        f.setOnClickListener(click);
        return f;
    }

    void show() {
        if (bar != null) return;
        bar = new LinearLayout(ctx);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        UiKit.setBg(bar, new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{
                new android.graphics.drawable.ColorDrawable(0xEE0B0716),
                new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{0x55B44CFF, 0x00B44CFF})}));

        bar.addView(key(Icons.BACK, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavService.back(ctx);
            }
        }));
        bar.addView(key(Icons.HOME, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavService.home(ctx);
            }
        }));
        View recent = key(Icons.RECENT, new View.OnClickListener() {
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
