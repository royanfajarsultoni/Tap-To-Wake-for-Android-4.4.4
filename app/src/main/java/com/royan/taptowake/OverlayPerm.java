package com.royan.taptowake;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;

/**
 * Izin "jendela melayang" (tampil di atas aplikasi lain).
 * Di Android 4.4 izin ini tidak punya API publik, tapi MIUI dan AOSP menyimpannya
 * sebagai AppOps nomor 24 (OP_SYSTEM_ALERT_WINDOW). MIUI sering MENOLAK DIAM-DIAM:
 * addView() tidak error, jendelanya saja yang tidak tampil. Karena itu dicek di sini.
 */
final class OverlayPerm {

    static final int ALLOWED = 1;
    static final int DENIED = 0;
    static final int UNKNOWN = -1;

    private static final int OP_SYSTEM_ALERT_WINDOW = 24;

    private OverlayPerm() {
    }

    static int check(Context c) {
        try {
            AppOpsManager ops = (AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
            Object mode = AppOpsManager.class
                    .getMethod("checkOpNoThrow", int.class, int.class, String.class)
                    .invoke(ops, OP_SYSTEM_ALERT_WINDOW, c.getApplicationInfo().uid,
                            c.getPackageName());
            return ((Integer) mode) == AppOpsManager.MODE_ALLOWED ? ALLOWED : DENIED;
        } catch (Exception e) {
            return UNKNOWN;
        }
    }

    /** Membuka halaman izin aplikasi MIUI; bila bukan MIUI, buka Info Aplikasi biasa. */
    static void openSettings(Context c) {
        String pkg = c.getPackageName();
        Intent[] tries = {
                new Intent("miui.intent.action.APP_PERM_EDITOR")
                        .setClassName("com.miui.securitycenter",
                                "com.miui.permcenter.permissions.AppPermissionsEditorActivity")
                        .putExtra("extra_pkgname", pkg),
                new Intent("miui.intent.action.APP_PERM_EDITOR")
                        .setClassName("com.miui.securitycenter",
                                "com.miui.permcenter.permissions.PermissionsEditorActivity")
                        .putExtra("extra_pkgname", pkg),
                new Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", pkg),
                new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + pkg)),
        };
        for (Intent i : tries) {
            try {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
                return;
            } catch (Exception ignored) {
                // coba cara berikutnya
            }
        }
    }
}
