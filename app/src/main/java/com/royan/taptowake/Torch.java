package com.royan.taptowake;

import android.graphics.SurfaceTexture;
import android.hardware.Camera;

import java.util.List;

/**
 * Senter lewat API kamera lama (satu-satunya cara di Android 4.4).
 * Selama senter menyala, kamera dipegang aplikasi ini, jadi aplikasi Kamera tidak bisa dipakai.
 */
@SuppressWarnings("deprecation")
final class Torch {

    private Camera cam;
    private SurfaceTexture dummy;

    boolean isOn() {
        return cam != null;
    }

    /** @return pesan error untuk ditampilkan, atau null bila berhasil. */
    String toggle() {
        return isOn() ? off() : on();
    }

    private String on() {
        try {
            cam = Camera.open();
            if (cam == null) return "Kamera belakang tidak ditemukan";
            Camera.Parameters p = cam.getParameters();
            List<String> modes = p.getSupportedFlashModes();
            if (modes == null || !modes.contains(Camera.Parameters.FLASH_MODE_TORCH)) {
                release();
                return "HP ini tidak punya mode senter";
            }
            p.setFlashMode(Camera.Parameters.FLASH_MODE_TORCH);
            cam.setParameters(p);
            // Sebagian HP (termasuk banyak Qualcomm) baru menyalakan lampu saat preview berjalan.
            dummy = new SurfaceTexture(0);
            cam.setPreviewTexture(dummy);
            cam.startPreview();
            Diag.log("TORCH on");
            return null;
        } catch (Exception e) {
            release();
            Diag.log("TORCH gagal: " + e.getMessage());
            return "Senter gagal: kamera sedang dipakai aplikasi lain?";
        }
    }

    String off() {
        if (cam != null) {
            try {
                Camera.Parameters p = cam.getParameters();
                p.setFlashMode(Camera.Parameters.FLASH_MODE_OFF);
                cam.setParameters(p);
                cam.stopPreview();
            } catch (Exception ignored) {
            }
        }
        if (cam != null) Diag.log("TORCH off");
        release();
        return null;
    }

    private void release() {
        if (cam != null) {
            try {
                cam.release();
            } catch (Exception ignored) {
            }
            cam = null;
        }
        if (dummy != null) {
            dummy.release();
            dummy = null;
        }
    }
}
