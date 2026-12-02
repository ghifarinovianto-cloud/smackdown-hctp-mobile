package com.smackdown.hctp.mobile;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pemeriksaan file ISO yang dipilih lewat SAF. Semua pemeriksaan nyata:
 * membaca nama/ukuran, mencoba membuka file, memeriksa tanda ISO9660 (sektor 16,
 * "CD001"), lalu mencari SYSTEM.CNF untuk membaca ID game (mis. SLUS-20362).
 * Hanya mendukung image 2048 byte/sektor (ISO biasa).
 */
final class IsoManager {
    private IsoManager() {}

    static final class IsoInfo {
        String name = "(tanpa nama)";
        long size = -1;
        boolean readable;
        boolean iso9660;
        String bootId;   // contoh "SLUS-20362", bisa null
        String message = "";
    }

    static IsoInfo inspect(Context c, Uri uri) {
        IsoInfo info = new IsoInfo();
        try (Cursor q = c.getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null)) {
            if (q != null && q.moveToFirst()) {
                String n = q.getString(0);
                if (n != null) info.name = n;
                if (!q.isNull(1)) info.size = q.getLong(1);
            }
        } catch (Exception ignored) { }

        try (ParcelFileDescriptor pfd = c.getContentResolver().openFileDescriptor(uri, "r")) {
            if (pfd == null) {
                info.message = "Provider file tidak mengizinkan pembacaan.";
                return info;
            }
            if (info.size < 0) info.size = pfd.getStatSize();
            info.readable = true;
            try (FileInputStream in = new FileInputStream(pfd.getFileDescriptor())) {
                FileChannel ch = in.getChannel();
                byte[] pvd = readAt(ch, 16L * 2048, 2048);
                if (pvd.length < 190 || pvd[0] != 1 || !"CD001".equals(new String(pvd, 1, 5, StandardCharsets.US_ASCII))) {
                    info.message = "Bukan ISO9660 2048-byte/sektor (mungkin format BIN/CHD/CSO atau rusak). "
                            + "Banyak emulator tetap bisa membuka CHD/CSO, tetapi aplikasi ini tidak dapat memeriksa isinya.";
                    return info;
                }
                info.iso9660 = true;
                long rootLba = le32(pvd, 156 + 2);
                long rootLen = le32(pvd, 156 + 10);
                int len = (int) Math.min(rootLen, 256 * 1024);
                byte[] dir = readAt(ch, rootLba * 2048, len);
                info.bootId = findBootId(ch, dir);
                info.message = info.bootId != null
                        ? "Disc PS2 terdeteksi."
                        : "ISO9660 valid, tetapi SYSTEM.CNF/ID game tidak ditemukan (bisa bukan disc game PS2).";
            }
        } catch (SecurityException e) {
            info.readable = false;
            info.message = "Izin akses ke file hilang. Pilih ulang file ISO.";
        } catch (Exception e) {
            info.message = info.readable
                    ? "File dapat dibuka, tetapi tidak dapat diperiksa isinya: " + e.getMessage()
                    : "File tidak dapat dibaca: " + e.getMessage();
        }
        return info;
    }

    private static String findBootId(FileChannel ch, byte[] dir) throws IOException {
        int off = 0;
        while (off < dir.length) {
            int rl = dir[off] & 0xFF;
            if (rl == 0) { off = ((off / 2048) + 1) * 2048; continue; }
            if (off + 33 > dir.length) break;
            int nl = dir[off + 32] & 0xFF;
            if (off + 33 + nl > dir.length) break;
            String nm = new String(dir, off + 33, nl, StandardCharsets.US_ASCII).toUpperCase(Locale.ROOT);
            if (nm.startsWith("SYSTEM.CNF")) {
                long lba = le32(dir, off + 2);
                int flen = (int) Math.min(le32(dir, off + 10), 1024);
                String txt = new String(readAt(ch, lba * 2048, flen), StandardCharsets.US_ASCII);
                Matcher m = Pattern.compile("([A-Z]{4})_(\\d{3})\\.(\\d{2})").matcher(txt.toUpperCase(Locale.ROOT));
                if (m.find()) return m.group(1) + "-" + m.group(2) + m.group(3);
                return null;
            }
            off += rl;
        }
        return null;
    }

    private static byte[] readAt(FileChannel ch, long pos, int len) throws IOException {
        ByteBuffer bb = ByteBuffer.allocate(len);
        long p = pos;
        while (bb.hasRemaining()) {
            int n = ch.read(bb, p);
            if (n < 0) break;
            p += n;
        }
        return Arrays.copyOf(bb.array(), bb.position());
    }

    private static long le32(byte[] b, int o) {
        return (b[o] & 0xFFL) | ((b[o + 1] & 0xFFL) << 8) | ((b[o + 2] & 0xFFL) << 16) | ((b[o + 3] & 0xFFL) << 24);
    }
}
