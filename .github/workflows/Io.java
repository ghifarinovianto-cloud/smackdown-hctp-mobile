package com.smackdown.hctp.mobile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

final class Io {
    private Io() {}

    static long copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[256 * 1024];
        long total = 0;
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            total += n;
        }
        out.flush();
        return total;
    }

    static String formatSize(long bytes) {
        if (bytes < 0) return "tidak diketahui";
        double gb = bytes / (1024.0 * 1024.0 * 1024.0);
        if (gb >= 1) return String.format(Locale.US, "%.2f GB", gb);
        double mb = bytes / (1024.0 * 1024.0);
        if (mb >= 1) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
    }
}
