package com.royan.taptowake;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Baris pengaturan: ikon + teks + sakelar neon. Seluruh baris bisa diketuk. */
final class ToggleRow extends LinearLayout {

    interface OnChange {
        void onChange(boolean on);
    }

    private final Widgets.NeonSwitch sw;

    ToggleRow(Context c, int icon, String label, boolean initial, int accent, final OnChange callback) {
        super(c);
        setOrientation(LinearLayout.HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(0, UiKit.dp(c, 4), 0, UiKit.dp(c, 4));

        if (icon != 0) {
            Widgets.IconView iv = new Widgets.IconView(c, icon, accent, 20);
            addView(iv);
        }
        TextView name = UiKit.label(c, label, 16f, UiKit.TEXT, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = UiKit.dp(c, 8);
        name.setLayoutParams(lp);
        addView(name);

        sw = new Widgets.NeonSwitch(c, initial, accent);
        addView(sw);

        setClickable(true);
        setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean on = !sw.isOn();
                sw.setOn(on, true);
                callback.onChange(on);
            }
        });
    }
}
