package com.smackdown.hctp.mobile;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;

/**
 * Pengelolaan file memory card PS2 (format raw .ps2/.mc2 yang dipakai PCSX2 & turunannya).
 * Prinsip: TIDAK pernah memodifikasi isi kartu, TIDAK menyentuh ISO.
 * Satu-satunya penulisan ke kartu asli terjadi saat "Pulihkan backup", dan itu
 * selalu didahului backup otomatis kondisi kartu saat ini.
 */
final class MemoryCardManager {
    private MemoryCardManager() {}

    private static final String MAGIC = "Sony PS2 Memory Card Format ";

    static final class CardInfo {
        String name = "(tanpa nama)";
        long size = -1;
        boolean readable;
        boolean validFormat;
        String message = "";
    }

    static CardInfo inspect(Context c, Uri uri) {
        CardInfo ci = new CardInfo();
        try (Cursor q = c.getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null)) {
            if (q != null && q.moveToFirst()) {
                String n = q.getString(0);
                if (n != null) ci.name = n;
                if (!q.isNull(1)) ci.size = q.getLong(1);
            }
        } catch (Exception ignored) { }
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            if (in == null) { ci.message = "Tidak dapat membuka file."; return ci; }
            ci.readable = true;
            byte[] head = new byte[MAGIC.length()];
            int got = 0;
            while (got < head.length) {
                int n = in.read(head, got, head.length - got);
                if (n < 0) break;
                got += n;
            }
            ci.validFormat = got == head.length && MAGIC.equals(new String(head, StandardCharsets.US_ASCII));
            if (ci.validFormat) {
                ci.message = "Format memory card PS2 valid.";
            } else {
                boolean allZero = true;
                for (int i = 0; i < got; i++) if (head[i] != 0) { allZero = false; break; }
                ci.message = allZero
                        ? "File kosong/belum diformat. Emulator biasanya memformatnya saat pertama dipakai."
                        : "Header tidak cocok dengan format memory card PS2.";
            }
        } catch (Exception e) {
            ci.message = "Gagal membaca: " + e.getMessage();
        }
        return ci;
    }

    static File backupDir(Context c) {
        File base = c.getExternalFilesDir(null);
        if (base == null) base = c.getFilesDir();
        File d = new File(base, "memcard_backups");
        //noinspection ResultOfMethodCallIgnored
        d.mkdirs();
        return d;
    }

    static File[] listBackups(Context c) {
        File[] f = backupDir(c).listFiles((dir, n) -> n.endsWith(".ps2"));
        if (f == null) return new File[0];
        Arrays.sort(f, Comparator.comparingLong(File::lastModified).reversed());
        return f;
    }

    /** Salin isi kartu (hanya-baca) ke file backup baru. */
    static File backup(Context c, Uri cardUri, String prefix) throws IOException {
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File out = new File(backupDir(c), prefix + stamp + ".ps2");
        try (InputStream in = c.getContentResolver().openInputStream(cardUri);
             OutputStream os = new FileOutputStream(out)) {
            if (in == null) throw new IOException("Tidak dapat membuka memory card.");
            Io.copy(in, os);
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            out.delete();
            throw e;
        }
        return out;
    }

    /** Memulihkan backup ke kartu terpilih. Backup otomatis kartu saat ini dibuat lebih dulu. */
    static File restore(Context c, File backup, Uri cardUri) throws IOException {
        // 1. validasi backup
        try (FileInputStream in = new FileInputStream(backup)) {
            byte[] head = new byte[MAGIC.length()];
            int got = in.read(head);
            if (got != head.length || !MAGIC.equals(new String(head, StandardCharsets.US_ASCII))) {
                throw new IOException("Backup tidak berformat memory card PS2 valid; pemulihan dibatalkan.");
            }
        }
        // 2. backup pengaman kondisi sekarang
        File safety = backup(c, cardUri, "pre-restore_");
        // 3. tulis
        try (InputStream in = new FileInputStream(backup);
             OutputStream os = c.getContentResolver().openOutputStream(cardUri, "wt")) {
            if (os == null) throw new IOException("Kartu tidak dapat ditulis (izin tulis tidak diberikan oleh provider).");
            long n = Io.copy(in, os);
            if (n != backup.length()) throw new IOException("Ukuran tulis tidak sama dengan backup.");
        }
        return safety;
    }
}
