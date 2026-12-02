package com.smackdown.hctp.mobile;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Environment;
import android.provider.DocumentsContract;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Jembatan ke emulator PS2 EKSTERNAL yang dipasang pengguna.
 *
 * Ini BUKAN engine emulasi. Aplikasi ini tidak menjalankan PS2 sendiri; ia mengirim
 * perintah ke emulator terpasang. Yang dilakukan, berurutan:
 *  1) Keluarga AetherSX2/NetherSX2: intent boot ke EmulationActivity dengan extra "bootPath"
 *     (pola yang dipakai front-end komunitas). Butuh path file asli, hanya untuk penyimpanan
 *     yang bisa dipetakan dari SAF (internal/SD card).
 *  2) ACTION_VIEW dengan URI ISO + izin baca sementara (jika emulator menanganinya).
 *  3) Cadangan: hanya membuka aplikasi emulator.
 * Hasil boot TIDAK bisa dipastikan dari sisi kami; pesan hasil dibuat sesuai kenyataan itu.
 */
final class EmulatorLauncher {
    private EmulatorLauncher() {}

    enum Outcome { BOOT_INTENT_SENT, VIEW_INTENT_SENT, APP_OPENED_ONLY, FAILED }

    static final class Result {
        final Outcome outcome;
        final String message;
        Result(Outcome o, String m) { outcome = o; message = m; }
    }

    static final class Candidate {
        final String pkg;
        final String label;
        Candidate(String p, String l) { pkg = p; label = l; }
    }

    private static final Pattern PS2_HINT = Pattern.compile(
            "(ps2|sx2|pcsx2|aethersx|nethersx|armsx|ethereal)", Pattern.CASE_INSENSITIVE);

    /** Daftar aplikasi launcher yang namanya/package-nya mengindikasikan emulator PS2. */
    static List<Candidate> findEmulators(Activity a) {
        PackageManager pm = a.getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list = pm.queryIntentActivities(i, 0);
        List<Candidate> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : list) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(a.getPackageName()) || !seen.add(pkg)) continue;
            String label = String.valueOf(ri.loadLabel(pm));
            if (PS2_HINT.matcher(pkg + " " + label).find()) out.add(new Candidate(pkg, label));
        }
        return out;
    }

    static boolean isInstalled(Activity a, String pkg) {
        return pkg != null && a.getPackageManager().getLaunchIntentForPackage(pkg) != null;
    }

    static String labelOf(Activity a, String pkg) {
        try {
            return String.valueOf(a.getPackageManager().getApplicationLabel(
                    a.getPackageManager().getApplicationInfo(pkg, 0)));
        } catch (Exception e) {
            return pkg;
        }
    }

    /** Petakan URI SAF penyimpanan eksternal ke path file nyata, atau null bila tidak bisa. */
    static String rawPath(Uri uri) {
        try {
            if (!"com.android.externalstorage.documents".equals(uri.getAuthority())) return null;
            String id = DocumentsContract.getDocumentId(uri);
            int i = id.indexOf(':');
            if (i < 0) return null;
            String vol = id.substring(0, i);
            String rel = id.substring(i + 1);
            if ("primary".equalsIgnoreCase(vol)) {
                return Environment.getExternalStorageDirectory().getAbsolutePath() + "/" + rel;
            }
            return "/storage/" + vol + "/" + rel;
        } catch (Exception e) {
            return null;
        }
    }

    static Result launch(Activity a, Uri iso, String pkg) {
        PackageManager pm = a.getPackageManager();
        String label = labelOf(a, pkg);
        if (pm.getLaunchIntentForPackage(pkg) == null) {
            return new Result(Outcome.FAILED, "Emulator '" + pkg + "' tidak terpasang. Pilih emulator di Settings > Game & Emulator.");
        }

        // 1) Boot langsung (keluarga AetherSX2/NetherSX2)
        String path = rawPath(iso);
        if (path != null && pkg.startsWith("xyz.aethersx2")) {
            try {
                Intent boot = new Intent(Intent.ACTION_MAIN);
                boot.setClassName(pkg, "xyz.aethersx2.android.EmulationActivity");
                boot.putExtra("bootPath", path);
                boot.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(boot);
                return new Result(Outcome.BOOT_INTENT_SENT,
                        "Perintah boot dikirim ke " + label + ". Jika yang muncul hanya beranda emulator, "
                      + "versi tersebut tidak menerima boot via intent — pilih ISO langsung di emulator.");
            } catch (ActivityNotFoundException | SecurityException ignored) { }
        }

        // 2) ACTION_VIEW dengan URI ISO
        try {
            Intent v = new Intent(Intent.ACTION_VIEW);
            v.setDataAndType(iso, "application/x-iso9660-image");
            v.setPackage(pkg);
            v.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            if (v.resolveActivity(pm) != null) {
                a.startActivity(v);
                return new Result(Outcome.VIEW_INTENT_SENT,
                        "ISO dikirim ke " + label + " lewat intent VIEW. Jika emulator tidak memulai game, "
                      + "pilih ISO secara manual di emulator.");
            }
        } catch (ActivityNotFoundException | SecurityException ignored) { }

        // 3) Hanya buka aplikasinya
        try {
            Intent open = pm.getLaunchIntentForPackage(pkg);
            if (open != null) {
                open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(open);
                return new Result(Outcome.APP_OPENED_ONLY,
                        label + " dibuka, tetapi TIDAK dapat diperintah memuat ISO otomatis (emulator ini tidak "
                      + "mengekspos intent boot yang kami ketahui). Pilih ISO di dalam emulator.");
            }
        } catch (Exception ignored) { }
        return new Result(Outcome.FAILED, "Gagal membuka emulator.");
    }
}
