package com.royan.taptowake;

import android.accessibilityservice.AccessibilityService;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Accessibility Service khusus untuk menekan tombol sistem Back / Home / Recent tanpa root.
 * Tidak membaca isi layar apa pun (canRetrieveWindowContent = false).
 */
public class NavService extends AccessibilityService {

    private static volatile NavService instance;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        Diag.log("NAV aksesibilitas tersambung");
    }

    @Override
    public boolean onUnbind(Intent intent) {
        instance = null;
        Diag.log("NAV aksesibilitas terputus");
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        instance = null;
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }

    static boolean isActive() {
        return instance != null;
    }

    // ------------------------------------------------------------ aksi

    static void back(Context c) {
        global(c, GLOBAL_ACTION_BACK);
    }

    static void recents(Context c) {
        global(c, GLOBAL_ACTION_RECENTS);
    }

    /** Home tidak butuh aksesibilitas: cukup buka launcher. */
    static void home(Context c) {
        NavService s = instance;
        if (s != null && s.performGlobalAction(GLOBAL_ACTION_HOME)) return;
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_HOME);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }

    private static void global(Context c, int action) {
        NavService s = instance;
        if (s == null || !s.performGlobalAction(action)) {
            Toast.makeText(c, "Aktifkan Aksesibilitas TAP//WAKE dulu (di aplikasi, kartu NAV)",
                    Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Menutup proses aplikasi lain yang sedang berjalan di latar belakang
     * (seperti tombol "bersihkan" ringan). Aplikasi yang sedang tampil tidak ikut ditutup.
     */
    @SuppressWarnings("deprecation")
    static void clearBackground(Context c) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.RunningAppProcessInfo> procs = am.getRunningAppProcesses();
        Set<String> pkgs = new HashSet<String>();
        if (procs != null) {
            for (ActivityManager.RunningAppProcessInfo p : procs) {
                if (p.importance < ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE) {
                    continue;   // tampil di layar / foreground: jangan disentuh
                }
                if (p.pkgList == null) continue;
                for (String pkg : p.pkgList) {
                    if (!pkg.equals(c.getPackageName())) pkgs.add(pkg);
                }
            }
        }
        for (String pkg : pkgs) {
            am.killBackgroundProcesses(pkg);
        }
        Diag.log("CLEAR " + pkgs.size() + " paket latar belakang");
        Toast.makeText(c, "Dibersihkan: " + pkgs.size() + " aplikasi latar belakang",
                Toast.LENGTH_SHORT).show();
    }
}
