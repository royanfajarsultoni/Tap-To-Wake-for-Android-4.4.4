package com.royan.taptowake;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;

/**
 * Tombol melayang bergaya "Synthwave Arc": bola bercahaya yang menempel di tepi layar.
 * Diketuk -> tujuh tombol ikon menyebar melingkar di sekitarnya.
 * Atas ke bawah: Back, Home, Recent, Senter, Vol+, Vol-, Kunci.
 */
final class OverlayController {

    interface Actions {
        void onLock();

        void onVolumeUp();

        void onVolumeDown();

        /** @return true bila senter sekarang menyala. */
        boolean onTorch();

        boolean isTorchOn();
    }

    private static final int[] ICONS = {Icons.BACK, Icons.HOME, Icons.RECENT, Icons.TORCH,
            Icons.VOL_UP, Icons.VOL_DOWN, Icons.POWER};
    private static final float[] ANGLES = {-81f, -54f, -27f, 0f, 27f, 54f, 81f};
    private static final int TORCH_INDEX = 3;

    private final Context ctx;
    private final Prefs prefs;
    private final Actions actions;
    private final WindowManager wm;

    private final int orbSize;      // diameter bola
    private final int glowPad;      // ruang untuk cahaya di sekitar lingkaran
    private final int orbBox;       // ukuran jendela saat tertutup
    private final int itemSize;
    private final int itemBox;
    private final int radius;       // jarak pusat bola ke pusat tombol
    private final int margin;

    private FrameLayout root;
    private Orb orb;
    private Backdrop backdrop;
    private Item[] items;
    private WindowManager.LayoutParams lp;
    private boolean open;
    private int savedX;
    private int savedY;

    OverlayController(Context ctx, Prefs prefs, Actions actions) {
        this.ctx = ctx;
        this.prefs = prefs;
        this.actions = actions;
        this.wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
        orbSize = dp(54);
        glowPad = dp(9);
        orbBox = orbSize + glowPad * 2;
        itemSize = dp(46);
        itemBox = itemSize + glowPad * 2;
        radius = dp(112);
        margin = dp(12);
    }

    private int dp(float v) {
        return UiKit.dp(ctx, v);
    }

    // ------------------------------------------------------------ tampil / sembunyi

    void show() {
        if (root != null) return;
        root = new FrameLayout(ctx);

        backdrop = new Backdrop(ctx);
        backdrop.setVisibility(View.GONE);
        root.addView(backdrop, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        items = new Item[ICONS.length];
        for (int i = 0; i < ICONS.length; i++) {
            final int idx = i;
            int color = (i <= 2) ? UiKit.ACCENT2 : (i == 6 ? UiKit.HOT : UiKit.ACCENT);
            Item it = new Item(ctx, ICONS[i], color);
            it.setVisibility(View.GONE);
            it.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onItem(idx);
                }
            });
            items[i] = it;
            root.addView(it, new FrameLayout.LayoutParams(itemBox, itemBox));
        }
        items[2].setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                close();
                NavService.clearBackground(ctx);
                return true;
            }
        });

        orb = new Orb(ctx);
        root.addView(orb, new FrameLayout.LayoutParams(orbBox, orbBox));
        orb.setOnTouchListener(new OrbTouch());

        root.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (open && (e.getActionMasked() == MotionEvent.ACTION_OUTSIDE
                        || e.getActionMasked() == MotionEvent.ACTION_DOWN)) {
                    close();   // ketuk di luar tombol = tutup menu
                    return true;
                }
                return false;
            }
        });

        savedX = prefs.getInt(Prefs.K_BX, 0);
        savedY = prefs.getInt(Prefs.K_BY, dp(220));
        lp = new WindowManager.LayoutParams(orbBox, orbBox,
                WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.x = savedX;
        lp.y = savedY;
        open = false;
        try {
            wm.addView(root, lp);
            Diag.log("OVERLAY tombol tampil (izin=" + OverlayPerm.check(ctx) + ")");
        } catch (Exception ex) {
            Diag.log("OVERLAY tombol GAGAL: " + ex.getClass().getSimpleName() + " " + ex.getMessage());
            root = null;
        }
    }

    void hide() {
        if (root == null) return;
        try {
            wm.removeView(root);
        } catch (Exception ignored) {
        }
        root = null;
        open = false;
    }

    private void update() {
        try {
            wm.updateViewLayout(root, lp);
        } catch (Exception ignored) {
        }
    }

    // --------------------------------------------------------------------- aksi

    private void onItem(int idx) {
        switch (ICONS[idx]) {
            case Icons.BACK:
                NavService.back(ctx);          // menu tetap terbuka: Back sering ditekan berulang
                break;
            case Icons.HOME:
                close();
                NavService.home(ctx);
                break;
            case Icons.RECENT:
                close();
                NavService.recents(ctx);
                break;
            case Icons.TORCH:
                items[TORCH_INDEX].setActive(actions.onTorch());
                break;
            case Icons.VOL_UP:
                actions.onVolumeUp();
                break;
            case Icons.VOL_DOWN:
                actions.onVolumeDown();
                break;
            case Icons.POWER:
                close();
                actions.onLock();
                break;
            default:
                break;
        }
    }

    // ---------------------------------------------------------- buka / tutup

    private int statusBar() {
        int id = ctx.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? ctx.getResources().getDimensionPixelSize(id) : dp(25);
    }

    private void openMenu() {
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        int screenW = dm.widthPixels;
        int usableH = dm.heightPixels - statusBar();

        int orbCx = savedX + orbBox / 2;
        int orbCy = savedY + orbBox / 2;
        boolean fanLeft = orbCx > screenW / 2;

        int reach = radius + itemBox / 2 + margin;
        int openW = orbBox / 2 + reach;
        int openH = reach * 2;
        int cy = Math.max(openH / 2, Math.min(orbCy, usableH - openH / 2));

        int localCx = fanLeft ? openW - orbBox / 2 : orbBox / 2;
        int localCy = openH / 2;

        lp.width = openW;
        lp.height = openH;
        lp.x = fanLeft ? orbCx - localCx : orbCx - orbBox / 2;
        lp.y = cy - openH / 2;
        place(orb, localCx - orbBox / 2, localCy - orbBox / 2, orbBox);

        backdrop.setCenter(localCx, localCy, radius + itemSize / 2 + dp(10), radius);
        backdrop.setVisibility(View.VISIBLE);
        backdrop.setAlpha(0f);
        backdrop.animate().alpha(1f).setDuration(160).start();

        items[TORCH_INDEX].setActive(actions.isTorchOn());
        for (int i = 0; i < items.length; i++) {
            double a = Math.toRadians(fanLeft ? 180 - ANGLES[i] : ANGLES[i]);
            int tx = localCx + (int) Math.round(radius * Math.cos(a));
            int ty = localCy + (int) Math.round(radius * Math.sin(a));
            Item it = items[i];
            place(it, tx - itemBox / 2, ty - itemBox / 2, itemBox);
            it.setVisibility(View.VISIBLE);
            it.setTranslationX(localCx - tx);
            it.setTranslationY(localCy - ty);
            it.setScaleX(0.3f);
            it.setScaleY(0.3f);
            it.setAlpha(0f);
            it.animate().translationX(0).translationY(0).scaleX(1f).scaleY(1f).alpha(1f)
                    .setStartDelay(i * 18L).setDuration(220)
                    .setInterpolator(new OvershootInterpolator(1.4f)).start();
        }
        orb.setOpen(true);
        open = true;
        update();
    }

    void close() {
        if (!open || root == null) return;
        open = false;
        for (Item it : items) {
            it.animate().cancel();
            it.setVisibility(View.GONE);
        }
        backdrop.animate().cancel();
        backdrop.setVisibility(View.GONE);
        orb.setOpen(false);
        place(orb, 0, 0, orbBox);
        lp.width = orbBox;
        lp.height = orbBox;
        lp.x = savedX;
        lp.y = savedY;
        update();
    }

    private static void place(View v, int left, int top, int size) {
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) v.getLayoutParams();
        p.width = size;
        p.height = size;
        p.leftMargin = left;
        p.topMargin = top;
        p.gravity = Gravity.TOP | Gravity.LEFT;
        v.setLayoutParams(p);
    }

    /** Geser bola saat tertutup; lepas = menempel ke tepi kiri/kanan terdekat. */
    private final class OrbTouch implements View.OnTouchListener {
        private int startX;
        private int startY;
        private float downX;
        private float downY;
        private boolean moved;

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    startX = lp.x;
                    startY = lp.y;
                    downX = e.getRawX();
                    downY = e.getRawY();
                    moved = false;
                    orb.setPressed(true);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (open) return true;
                    int dx = (int) (e.getRawX() - downX);
                    int dy = (int) (e.getRawY() - downY);
                    if (Math.abs(dx) > dp(8) || Math.abs(dy) > dp(8)) moved = true;
                    if (moved) {
                        lp.x = startX + dx;
                        lp.y = Math.max(0, startY + dy);
                        update();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    orb.setPressed(false);
                    if (moved) {
                        snapToEdge();
                    } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                        if (open) close();
                        else openMenu();
                    }
                    return true;
                default:
                    return false;
            }
        }
    }

    private void snapToEdge() {
        int screenW = ctx.getResources().getDisplayMetrics().widthPixels;
        int from = lp.x;
        final int to = (from + orbBox / 2 < screenW / 2) ? -glowPad / 2 : screenW - orbBox + glowPad / 2;
        ValueAnimator a = ValueAnimator.ofInt(from, to);
        a.setDuration(180);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator va) {
                if (root == null) return;
                lp.x = (Integer) va.getAnimatedValue();
                update();
            }
        });
        a.start();
        savedX = to;
        savedY = lp.y;
        prefs.setInt(Prefs.K_BX, savedX);
        prefs.setInt(Prefs.K_BY, savedY);
    }

    // ------------------------------------------------------------- tampilan

    /** Bola utama: lingkaran gelap, cincin ungu bercahaya, cincin putus-putus biru, ikon. */
    private static final class Orb extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dash = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint icon;
        private boolean isOpen;

        Orb(Context c) {
            super(c);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            fill.setColor(0xF00B0716);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(UiKit.dp(c, 2.2f));
            ring.setColor(UiKit.ACCENT_STRONG);
            ring.setShadowLayer(UiKit.dp(c, 8), 0, 0, UiKit.ACCENT_STRONG);
            dash.setStyle(Paint.Style.STROKE);
            dash.setStrokeWidth(UiKit.dp(c, 1));
            dash.setColor(0xB06FA2FF);
            dash.setPathEffect(new DashPathEffect(new float[]{UiKit.dp(c, 2), UiKit.dp(c, 3)}, 0));
            icon = UiKit.iconPaint(c, UiKit.TEXT, 2.4f, 4f);
        }

        void setOpen(boolean o) {
            isOpen = o;
            invalidate();
        }

        @Override
        public void setPressed(boolean pressed) {
            super.setPressed(pressed);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float r = cx - UiKit.dp(getContext(), 9);
            fill.setColor(isPressed() ? 0xF02A1A48 : 0xF00B0716);
            c.drawCircle(cx, cy, r, fill);
            c.drawCircle(cx, cy, r, ring);
            c.drawCircle(cx, cy, r - UiKit.dp(getContext(), 6), dash);
            Icons.draw(c, isOpen ? Icons.CLOSE : Icons.POWER, cx, cy,
                    UiKit.dp(getContext(), 22), icon);
        }
    }

    /** Satu tombol bulat di lingkaran menu. */
    private static final class Item extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint icon;
        private final int iconId;
        private final int color;
        private boolean active;

        Item(Context c, int iconId, int color) {
            super(c);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            this.iconId = iconId;
            this.color = color;
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(UiKit.dp(c, 1.6f));
            icon = UiKit.iconPaint(c, color, 2.2f, 3f);
            setClickable(true);
        }

        void setActive(boolean a) {
            active = a;
            invalidate();
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            Context ctx = getContext();
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float r = cx - UiKit.dp(ctx, 9);
            if (active) {
                fill.setColor(UiKit.ACCENT_STRONG);
                fill.setShadowLayer(UiKit.dp(ctx, 10), 0, 0, UiKit.ACCENT_STRONG);
            } else {
                fill.setColor(isPressed() ? UiKit.alpha(color, 0x55) : 0xF00B0716);
                fill.clearShadowLayer();
            }
            c.drawCircle(cx, cy, r, fill);
            ring.setColor(active ? 0xFFE4C6FF : color);
            ring.setShadowLayer(UiKit.dp(ctx, 6), 0, 0, UiKit.alpha(color, 0xAA));
            c.drawCircle(cx, cy, r, ring);
            icon.setColor(active ? UiKit.BG : color);
            Icons.draw(c, iconId, cx, cy, UiKit.dp(ctx, 20), icon);
        }
    }

    /** Piringan gelap di belakang menu, dengan cincin ungu dan lintasan putus-putus biru. */
    private static final class Backdrop extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float cx;
        private float cy;
        private float outer;
        private float mid;

        Backdrop(Context c) {
            super(c);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            fill.setColor(0xE00B0716);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(UiKit.dp(c, 1));
            ring.setColor(0x80B44CFF);
            ring.setShadowLayer(UiKit.dp(c, 10), 0, 0, 0x66B44CFF);
            track.setStyle(Paint.Style.STROKE);
            track.setStrokeWidth(UiKit.dp(c, 1));
            track.setColor(0x736FA2FF);
            track.setPathEffect(new DashPathEffect(new float[]{UiKit.dp(c, 4), UiKit.dp(c, 4)}, 0));
        }

        void setCenter(float x, float y, float outerR, float midR) {
            cx = x;
            cy = y;
            outer = outerR;
            mid = midR;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            c.drawCircle(cx, cy, outer, fill);
            c.drawCircle(cx, cy, outer, ring);
            c.drawCircle(cx, cy, mid, track);
        }
    }
}
