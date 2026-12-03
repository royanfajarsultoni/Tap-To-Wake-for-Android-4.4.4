package com.royan.taptowake;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.Html;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Layar utama v1.3: tata letak "Neon Grid", warna & rasa "Synthwave". UI dibuat lewat kode. */
public class MainActivity extends Activity implements SensorEventListener, KnockDetector.Listener {

    private Prefs prefs;
    private SensorManager sm;
    private Sensor accel;
    private KnockDetector testDetector;

    private LinearLayout content;
    private Widgets.StatusRing ring;
    private TextView statusTitle;
    private TextView[] statusLines;
    private TextView sensLabel;
    private TextView testView;
    private TextView diagView;
    private int taps;
    private int doubles;
    private float lastJerk;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        sm = (SensorManager) getSystemService(SENSOR_SERVICE);
        accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        testDetector = new KnockDetector(this);
        testDetector.setSensitivity(prefs.sensitivity());
        getWindow().setBackgroundDrawable(new ColorDrawable(UiKit.BG));
        buildUi();
        if (prefs.enabled()) startService(new Intent(this, WakeService.class));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        notifyService();   // pasang ulang tombol melayang (mis. setelah izin baru diberikan)
        refreshDiag();
        testDetector.reset();
        if (accel != null) sm.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME);
    }

    @Override
    protected void onPause() {
        sm.unregisterListener(this);
        super.onPause();
    }

    // ------------------------------------------------------------------- UI

    private int dp(float v) {
        return UiKit.dp(this, v);
    }

    private void notifyService() {
        if (prefs.enabled()) {
            startService(new Intent(this, WakeService.class).setAction(WakeService.ACTION_RELOAD));
        }
    }

    private ToggleRow toggle(int icon, String label, boolean value, int accent, final String key) {
        return new ToggleRow(this, icon, label, value, accent, new ToggleRow.OnChange() {
            @Override
            public void onChange(boolean on) {
                prefs.setBool(key, on);
                notifyService();
            }
        });
    }

    private TextView note(String s) {
        TextView t = UiKit.label(this, s, 13f, UiKit.DIM, false);
        t.setPadding(0, dp(4), 0, dp(2));
        return t;
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        UiKit.setBg(root, new UiKit.GridBackground(this));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(18), dp(16), dp(28));
        sv.addView(content);
        root.addView(sv, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        buildHeader();
        buildStatusCard();
        buildQuickTiles();
        buildWakeCard();
        buildControlCard();
        buildTipsCard();
        buildDiagCard();
        setContentView(root);
    }

    private void buildHeader() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("TAP//WAKE");
        title.setTextSize(27f);
        title.setTypeface(UiKit.display(this));
        title.setTextColor(0xFFF4EDFF);
        title.setShadowLayer(dp(10), 0, 0, UiKit.ACCENT_STRONG);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView ver = UiKit.label(this, "v1.3", 13f, UiKit.BG, true);
        UiKit.setBg(ver, UiKit.rounded(UiKit.ACCENT_STRONG, 0, 0, dp(10)));
        ver.setPadding(dp(10), dp(2), dp(10), dp(2));
        row.addView(title);
        row.addView(ver);
        content.addView(row);

        TextView by = UiKit.label(this, "", 15f, UiKit.DIM, false);
        by.setText(Html.fromHtml("by <b><font color='#6FA2FF'>ROYAN</font></b>"
                + "&nbsp;&nbsp;//&nbsp;&nbsp;power &amp; nav substitute"));
        content.addView(by);
        content.addView(UiKit.gradientLine(this, 2, 10));
    }

    private void buildStatusCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        UiKit.setBg(card, UiKit.rounded(UiKit.PANEL, UiKit.LINE, dp(1), dp(16)));
        card.setPadding(dp(10), dp(10), dp(14), dp(10));
        card.setLayoutParams(UiKit.matchWrap(this, 14));

        ring = new Widgets.StatusRing(this);
        card.addView(ring);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = dp(12);
        col.setLayoutParams(lp);

        statusTitle = new TextView(this);
        statusTitle.setTextSize(13f);
        statusTitle.setTypeface(UiKit.display(this));
        statusTitle.setPadding(0, 0, 0, dp(4));
        col.addView(statusTitle);

        statusLines = new TextView[4];
        for (int i = 0; i < statusLines.length; i++) {
            statusLines[i] = UiKit.label(this, "", 14f, UiKit.TEXT, false);
            col.addView(statusLines[i]);
        }
        card.addView(col);
        content.addView(card);
    }

    private View tile(int icon, String label, int accent, View.OnClickListener click) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        android.graphics.drawable.StateListDrawable sl = new android.graphics.drawable.StateListDrawable();
        sl.addState(new int[]{android.R.attr.state_pressed},
                UiKit.rounded(UiKit.alpha(accent, 0x44), accent, dp(1.5f), dp(14)));
        sl.addState(new int[]{}, UiKit.rounded(UiKit.alpha(accent, 0x14), UiKit.alpha(accent, 0xB0),
                dp(1.5f), dp(14)));
        UiKit.setBg(t, sl);
        t.setPadding(0, dp(10), 0, dp(10));
        t.addView(new Widgets.IconView(this, icon, accent, 22));
        TextView l = UiKit.label(this, label, 13f, accent, true);
        l.setGravity(Gravity.CENTER);
        t.addView(l);
        t.setClickable(true);
        t.setOnClickListener(click);
        return t;
    }

    private void buildQuickTiles() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(UiKit.matchWrap(this, 10));
        View[] tiles = {
                tile(Icons.POWER, "KUNCI LAYAR", UiKit.HOT, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (adminActive()) {
                            ((DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE)).lockNow();
                        } else {
                            requestAdmin();
                        }
                    }
                }),
                tile(Icons.SHIELD, "AKSESIBILITAS", UiKit.ACCENT2, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                    }
                }),
                tile(Icons.LAYERS, "IZIN MELAYANG", UiKit.ACCENT, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        OverlayPerm.openSettings(MainActivity.this);
                    }
                }),
        };
        for (int i = 0; i < tiles.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(8);
            tiles[i].setLayoutParams(lp);
            row.addView(tiles[i]);
        }
        content.addView(row);
    }

    private void buildWakeCard() {
        LinearLayout card = UiKit.card(this, "WAKE_TRIGGER");
        card.addView(toggle(Icons.TAP, "Ketuk 2x pada HP", prefs.knock(), UiKit.ACCENT, Prefs.K_KNOCK));
        card.addView(toggle(Icons.WAVE, "Lambai 2x di sensor jarak", prefs.wave(), UiKit.ACCENT2,
                Prefs.K_WAVE));

        LinearLayout sensRow = new LinearLayout(this);
        sensRow.setOrientation(LinearLayout.HORIZONTAL);
        sensRow.setPadding(0, dp(10), 0, 0);
        TextView sTitle = UiKit.label(this, "SENSITIVITAS", 14f, UiKit.TEXT, true);
        sTitle.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        sensLabel = UiKit.label(this, "", 15f, UiKit.ACCENT, true);
        sensRow.addView(sTitle);
        sensRow.addView(sensLabel);
        card.addView(sensRow);
        updateSensLabel(prefs.sensitivity());

        card.addView(new Widgets.SegmentBar(this, prefs.sensitivity(), new Widgets.SegmentBar.OnChange() {
            @Override
            public void onChanging(int value) {
                updateSensLabel(value);
                testDetector.setSensitivity(value);
            }

            @Override
            public void onChanged(int value) {
                prefs.setInt(Prefs.K_SENS, value);
                notifyService();
            }
        }));

        LinearLayout box = UiKit.inset(this);
        box.addView(UiKit.label(this, "UJI SENSOR", 12f, UiKit.DIM, true));
        testView = UiKit.label(this, "", 17f, UiKit.ACCENT, true);
        box.addView(testView);
        box.addView(note("Layar menyala, ketuk 2x pada HP. Naikkan sensitivitas bila TAP tetap 0."));
        card.addView(box);
        updateTestView();
        content.addView(card);
    }

    private void buildControlCard() {
        LinearLayout card = UiKit.card(this, "CONTROL");
        card.addView(new ToggleRow(this, Icons.POWER, "Layanan aktif", prefs.enabled(), UiKit.ACCENT,
                new ToggleRow.OnChange() {
                    @Override
                    public void onChange(boolean on) {
                        prefs.setBool(Prefs.K_ENABLED, on);
                        Intent svc = new Intent(MainActivity.this, WakeService.class);
                        if (on) {
                            startService(svc);
                        } else {
                            stopService(svc);
                        }
                        refreshStatus();
                    }
                }));
        card.addView(toggle(Icons.BUBBLE, "Tombol melayang", prefs.bubble(), UiKit.ACCENT,
                Prefs.K_BUBBLE));
        card.addView(toggle(Icons.NAVBAR, "Bilah navigasi bawah", prefs.navBar(), UiKit.ACCENT2,
                Prefs.K_NAVBAR));
        card.addView(note("Ketuk bola untuk membuka menu melingkar: Back, Home, Recent, Senter, "
                + "Vol+, Vol-, Kunci. Tekan lama Recent = tutup aplikasi latar belakang. "
                + "Geser bola untuk memindahkannya; ia menempel ke tepi terdekat."));
        card.addView(UiKit.button(this, "ADMIN :: NONAKTIFKAN (sebelum uninstall)", UiKit.HOT,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        ((DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE))
                                .removeActiveAdmin(adminComponent());
                        refreshStatus();
                    }
                }));
        content.addView(card);
    }

    private void buildTipsCard() {
        LinearLayout card = UiKit.card(this, "MIUI_KEEP_ALIVE");
        TextView t = UiKit.label(this,
                "01  Keamanan > Izin > Autostart: izinkan TAP//WAKE.\n"
                        + "02  Recent Apps: kunci kartu TAP//WAKE.\n"
                        + "03  Kecualikan dari penghemat baterai.\n"
                        + "04  Izin \"Tampilkan jendela munculan\" = Terima.",
                14f, UiKit.DIM, false);
        t.setLineSpacing(dp(2), 1f);
        card.addView(t);
        content.addView(card);
    }

    private void buildDiagCard() {
        LinearLayout card = UiKit.card(this, "DIAG_LOG");
        diagView = UiKit.mono(this, "", 11f, UiKit.DIM);
        card.addView(diagView);
        card.addView(UiKit.button(this, "DIAG :: REFRESH", UiKit.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshDiag();
            }
        }));
        card.addView(UiKit.button(this, "DIAG :: SALIN LOG", UiKit.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("taptowake",
                        diagView.getText() + "\n" + Diag.tail(80)));
                Toast.makeText(MainActivity.this, "Log disalin. Tempel ke chat.",
                        Toast.LENGTH_SHORT).show();
            }
        }));
        content.addView(card);
    }

    // -------------------------------------------------------------- status

    private ComponentName adminComponent() {
        return new ComponentName(this, AdminReceiver.class);
    }

    private boolean adminActive() {
        return ((DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE))
                .isAdminActive(adminComponent());
    }

    private void requestAdmin() {
        Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
        i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent());
        i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Hanya dipakai untuk mengunci layar (pengganti tombol Power).");
        startActivity(i);
    }

    private void setStatus(int idx, String name, int state) {
        // state: 1 = OK, 0 = belum, -1 = tidak diketahui
        String color = state == 1 ? "#6FA2FF" : (state == 0 ? "#FF6FD8" : "#A99BC9");
        String word = state == 1 ? "OK" : (state == 0 ? "BELUM" : "?");
        statusLines[idx].setText(Html.fromHtml("<font color='" + color + "'>&#9679;</font>&nbsp;"
                + name + "&nbsp;&nbsp;<b><font color='" + color + "'>" + word + "</font></b>"));
    }

    private void refreshStatus() {
        int svc = prefs.enabled() ? 1 : 0;
        int nav = NavService.isActive() ? 1 : 0;
        int ov = OverlayPerm.check(this);
        int adm = adminActive() ? 1 : 0;
        setStatus(0, "Layanan", svc);
        setStatus(1, "Aksesibilitas", nav);
        setStatus(2, "Jendela melayang", ov);
        setStatus(3, "Admin kunci", adm);
        int ok = svc + nav + (ov == OverlayPerm.DENIED ? 0 : 1) + adm;
        boolean all = ok == 4;
        statusTitle.setText(all ? "SYSTEM ARMED" : "PERLU PERHATIAN");
        statusTitle.setTextColor(all ? UiKit.ACCENT : UiKit.HOT);
        ring.setFraction(ok / 4f);
    }

    private void refreshDiag() {
        long now = SystemClock.elapsedRealtime();
        String age = Diag.lastAccelMs == 0 ? "-" : ((now - Diag.lastAccelMs) / 1000) + "s";
        diagView.setText("listening=" + Diag.listening
                + "  accel=" + Diag.accelCount + " (terakhir " + age + " lalu)\n"
                + "restart=" + Diag.restarts
                + "  lockRefresh=" + Diag.lockRefreshes
                + "  lockHilang=" + Diag.lockLost + "\n"
                + "----\n" + Diag.tail(18));
    }

    private void updateSensLabel(int p) {
        sensLabel.setText(p + "%");
    }

    private void updateTestView() {
        testView.setText("TAP " + taps + "    DBL " + doubles
                + "    PWR " + String.format("%.1f", lastJerk));
    }

    // ------------------------------------------------------- sensor uji

    @Override
    public void onSensorChanged(SensorEvent e) {
        testDetector.onSample(e.values[0], e.values[1], e.values[2], e.timestamp);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override
    public void onTap(float jerk) {
        taps++;
        lastJerk = jerk;
        updateTestView();
    }

    @Override
    public void onDoubleKnock() {
        doubles++;
        updateTestView();
    }
}
