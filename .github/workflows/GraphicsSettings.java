package com.smackdown.hctp.mobile;

import android.content.Context;

/**
 * Model pengaturan grafis. Disimpan di aplikasi dan dapat diekspor sebagai potongan
 * PCSX2.ini. PENTING: aplikasi ini tidak dapat menulis konfigurasi ke emulator eksternal
 * secara otomatis (Android membatasi akses ke folder data aplikasi lain), jadi nilai
 * ini dipakai sebagai panduan/ekspor, bukan diterapkan diam-diam.
 */
final class GraphicsSettings {
    private GraphicsSettings() {}

    static final String[] RESOLUTION = {"1x Native (disarankan)", "2x (≈720p, berat)", "3x (≈1080p, tidak disarankan)"};
    static final String[] RENDERER = {"OpenGL (GLES)", "Vulkan", "Software (sangat lambat)"};
    static final String[] FILTER = {"Nearest (tercepat)", "Bilinear (PS2)", "Bilinear (dipaksa)"};
    static final String[] FRAMERATE = {"100% (normal)", "75%", "50%", "Tanpa batas (turbo)"};
    static final String[] ASPECT = {"Auto", "4:3 (native game)", "16:9", "Stretch layar penuh"};
    static final String[] PERF = {"Akurasi (EE 100%)", "Seimbang (EE 75%)", "Performa (EE 60% + cycle skip)"};

    private static final String K_RES = "gfx_res", K_REN = "gfx_renderer", K_FIL = "gfx_filter",
            K_FPS = "gfx_fps", K_ASP = "gfx_aspect", K_VS = "gfx_vsync", K_PERF = "gfx_perf";

    // Default = rekomendasi untuk Helio G85 / Mali-G52 MC2
    static final int D_RES = 0, D_REN = 0, D_FIL = 1, D_FPS = 0, D_ASP = 1, D_VS = 0, D_PERF = 2;

    static int get(Context c, String key) {
        switch (key) {
            case K_RES: return Prefs.getInt(c, K_RES, D_RES);
            case K_REN: return Prefs.getInt(c, K_REN, D_REN);
            case K_FIL: return Prefs.getInt(c, K_FIL, D_FIL);
            case K_FPS: return Prefs.getInt(c, K_FPS, D_FPS);
            case K_ASP: return Prefs.getInt(c, K_ASP, D_ASP);
            case K_VS: return Prefs.getInt(c, K_VS, D_VS);
            default: return Prefs.getInt(c, K_PERF, D_PERF);
        }
    }

    static void set(Context c, String key, int v) { Prefs.putInt(c, key, v); }

    static void applyRecommended(Context c) {
        Prefs.putInt(c, K_RES, D_RES);
        Prefs.putInt(c, K_REN, D_REN);
        Prefs.putInt(c, K_FIL, D_FIL);
        Prefs.putInt(c, K_FPS, D_FPS);
        Prefs.putInt(c, K_ASP, D_ASP);
        Prefs.putInt(c, K_VS, D_VS);
        Prefs.putInt(c, K_PERF, D_PERF);
    }

    static String keyRes() { return K_RES; }
    static String keyRenderer() { return K_REN; }
    static String keyFilter() { return K_FIL; }
    static String keyFps() { return K_FPS; }
    static String keyAspect() { return K_ASP; }
    static String keyVsync() { return K_VS; }
    static String keyPerf() { return K_PERF; }

    static final String RECOMMENDATION =
            "Rekomendasi awal untuk Helio G85 + Mali-G52 MC2 (Redmi 13C):\n"
          + "• Resolusi 1x Native — upscale 2x+ hampir pasti membuat game lambat.\n"
          + "• Renderer OpenGL dulu; coba Vulkan hanya sebagai pembanding (driver Mali kelas ini sering lebih bermasalah di Vulkan).\n"
          + "• Texture filtering Bilinear (PS2); Nearest bila perlu tambahan FPS.\n"
          + "• Aspect 4:3 (rasio asli game). VSync mati.\n"
          + "• Performance Mode 'Performa' (EE underclock + cycle skip) memberi FPS lebih tinggi dengan risiko glitch/gameplay terasa lambat.\n"
          + "Catatan jujur: Helio G85 berada di batas bawah kemampuan emulasi PS2. Tidak ada jaminan 60 FPS stabil di game ini; "
          + "hasil nyata bergantung emulator, versi driver, dan adegan (ring vs. entrance).";

    /** Potongan konfigurasi gaya PCSX2.ini. Nama kunci dapat berbeda antar versi emulator. */
    static String toIni(Context c) {
        int[] renderer = {12, 14, 13};      // OpenGL, Vulkan, Software
        int[] res = {1, 2, 3};
        int[] filter = {0, 2, 1};           // Nearest, Bilinear PS2, Bilinear forced
        String[] aspect = {"Auto 4:3/3:2", "4:3", "16:9", "Stretch"};
        String[] nominal = {"1.0", "0.75", "0.5", "1.0"};
        int[] eeRate = {0, -1, -2};
        int[] eeSkip = {0, 0, 1};

        int fps = get(c, K_FPS);
        int perf = get(c, K_PERF);
        StringBuilder sb = new StringBuilder();
        sb.append("; SmackDown HCTP Mobile v1.0 - potongan konfigurasi (best-effort)\n");
        sb.append("; Salin nilai ini ke pengaturan emulator Anda. Nama kunci bisa berbeda antar versi.\n");
        sb.append("[EmuCore/GS]\n");
        sb.append("Renderer = ").append(renderer[get(c, K_REN)]).append('\n');
        sb.append("upscale_multiplier = ").append(res[get(c, K_RES)]).append('\n');
        sb.append("filter = ").append(filter[get(c, K_FIL)]).append('\n');
        sb.append("AspectRatio = ").append(aspect[get(c, K_ASP)]).append('\n');
        sb.append("VsyncEnable = ").append(get(c, K_VS)).append('\n');
        sb.append("FrameLimitEnable = ").append(fps == 3 ? "false" : "true").append('\n');
        sb.append("[Framerate]\n");
        sb.append("NominalScalar = ").append(nominal[fps]).append('\n');
        sb.append("[EmuCore/Speedhacks]\n");
        sb.append("EECycleRate = ").append(eeRate[perf]).append('\n');
        sb.append("EECycleSkip = ").append(eeSkip[perf]).append('\n');
        return sb.toString();
    }
}
