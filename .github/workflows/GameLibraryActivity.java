package com.smackdown.hctp.mobile;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/** Pemilihan ISO (SAF), pemilihan emulator, dan cover. */
public class GameLibraryActivity extends BaseActivity {
    private static final int REQ_ISO = 1, REQ_COVER = 2;
    private TextView isoStatus, emuStatus, coverStatus;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout c = UiKit.page(this, "GAME & EMULATOR");

        // ---- ISO
        c.addView(UiKit.section(this, "FILE GAME (ISO)"));
        isoStatus = UiKit.infoBox(this, "");
        c.addView(isoStatus);
        Button pick = UiKit.button(this, "PILIH FILE ISO");
        pick.setOnClickListener(v -> pickIso());
        c.addView(pick, UiKit.lp(this, 10));
        Button recheck = UiKit.button(this, "PERIKSA ULANG FILE");
        recheck.setOnClickListener(v -> refreshIso());
        c.addView(recheck, UiKit.lp(this, 8));
        Button forget = UiKit.button(this, "LUPAKAN ISO (tidak menghapus file)");
        forget.setOnClickListener(v -> forgetIso());
        c.addView(forget, UiKit.lp(this, 8));

        // ---- Emulator
        c.addView(UiKit.section(this, "EMULATOR PS2 (EKSTERNAL)"));
        emuStatus = UiKit.infoBox(this, "");
        c.addView(emuStatus);
        Button emu = UiKit.button(this, "PILIH EMULATOR TERPASANG");
        emu.setOnClickListener(v -> pickEmulator());
        c.addView(emu, UiKit.lp(this, 10));
        Button manual = UiKit.button(this, "MASUKKAN PACKAGE MANUAL");
        manual.setOnClickListener(v -> manualPackage());
        c.addView(manual, UiKit.lp(this, 8));

        // ---- Cover
        c.addView(UiKit.section(this, "COVER GAME"));
        coverStatus = UiKit.infoBox(this, "");
        c.addView(coverStatus);
        Button cov = UiKit.button(this, "PILIH GAMBAR COVER (milik Anda)");
        cov.setOnClickListener(v -> pickCover());
        c.addView(cov, UiKit.lp(this, 10));
        Button covReset = UiKit.button(this, "HAPUS COVER");
        covReset.setOnClickListener(v -> {
            String p = Prefs.getString(this, Prefs.COVER_PATH);
            if (p != null) //noinspection ResultOfMethodCallIgnored
                new File(p).delete();
            Prefs.putString(this, Prefs.COVER_PATH, null);
            refreshCover();
        });
        c.addView(covReset, UiKit.lp(this, 8));

        Button back = UiKit.button(this, "KEMBALI");
        back.setOnClickListener(v -> finish());
        c.addView(back, UiKit.lp(this, 24));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshIso();
        refreshEmu();
        refreshCover();
    }

    // ---------------- ISO
    private void pickIso() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, REQ_ISO);
    }

    private void refreshIso() {
        final String u = Prefs.getString(this, Prefs.ISO_URI);
        if (u == null) {
            isoStatus.setText("Belum ada ISO dipilih.");
            isoStatus.setTextColor(UiKit.GREY);
            return;
        }
        isoStatus.setText("Memeriksa file…");
        UiKit.IO.execute(() -> {
            IsoManager.IsoInfo info = IsoManager.inspect(this, Uri.parse(u));
            if (info.readable) {
                Prefs.putString(this, Prefs.ISO_NAME, info.name);
                Prefs.putLong(this, Prefs.ISO_SIZE, info.size);
            }
            runOnUiThread(() -> {
                if (!UiKit.alive(this)) return;
                StringBuilder sb = new StringBuilder();
                sb.append("Nama: ").append(info.name).append('\n');
                sb.append("Ukuran: ").append(Io.formatSize(info.size)).append('\n');
                sb.append("Dapat dibaca: ").append(info.readable ? "Ya" : "TIDAK").append('\n');
                sb.append("Format ISO9660: ").append(info.iso9660 ? "Ya" : "Tidak terdeteksi").append('\n');
                if (info.bootId != null) sb.append("ID game: ").append(info.bootId).append('\n');
                sb.append(info.message);
                isoStatus.setText(sb.toString());
                isoStatus.setTextColor(info.readable && info.iso9660 ? UiKit.WHITE : 0xFFFF8A80);
            });
        });
    }

    private void forgetIso() {
        String u = Prefs.getString(this, Prefs.ISO_URI);
        if (u != null) {
            try { getContentResolver().releasePersistableUriPermission(Uri.parse(u), Intent.FLAG_GRANT_READ_URI_PERMISSION); }
            catch (Exception ignored) { }
        }
        Prefs.putString(this, Prefs.ISO_URI, null);
        Prefs.putString(this, Prefs.ISO_NAME, null);
        Prefs.remove(this, Prefs.ISO_SIZE);
        refreshIso();
    }

    // ---------------- Emulator
    private void refreshEmu() {
        String pkg = Prefs.getString(this, Prefs.EMU_PKG);
        if (pkg == null) {
            emuStatus.setText("Belum dipilih.\nPasang emulator PS2 open-source (mis. ARMSX2) dari sumber resminya, lalu pilih di sini. "
                    + "Aplikasi ini tidak menyertakan emulator maupun BIOS PS2.");
        } else if (EmulatorLauncher.isInstalled(this, pkg)) {
            emuStatus.setText(EmulatorLauncher.labelOf(this, pkg) + "\n" + pkg);
        } else {
            emuStatus.setText(pkg + "\n(TIDAK terpasang di perangkat ini)");
        }
    }

    private void pickEmulator() {
        final List<EmulatorLauncher.Candidate> list = EmulatorLauncher.findEmulators(this);
        if (list.isEmpty()) {
            UiKit.message(this, "Emulator tidak ditemukan",
                    "Tidak ada aplikasi yang tampak seperti emulator PS2. Pasang satu lalu coba lagi, "
                  + "atau masukkan nama package secara manual.");
            return;
        }
        String[] names = new String[list.size()];
        for (int i = 0; i < names.length; i++) names[i] = list.get(i).label + "\n" + list.get(i).pkg;
        new AlertDialog.Builder(this).setTitle("Pilih emulator")
                .setItems(names, (d, w) -> {
                    Prefs.putString(this, Prefs.EMU_PKG, list.get(w).pkg);
                    refreshEmu();
                }).show();
    }

    private void manualPackage() {
        final EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        et.setHint("contoh: xyz.aethersx2.android");
        et.setTextColor(UiKit.WHITE);
        String cur = Prefs.getString(this, Prefs.EMU_PKG);
        if (cur != null) et.setText(cur);
        new AlertDialog.Builder(this).setTitle("Package emulator").setView(et)
                .setPositiveButton("SIMPAN", (d, w) -> {
                    String p = et.getText().toString().trim();
                    Prefs.putString(this, Prefs.EMU_PKG, p.isEmpty() ? null : p);
                    refreshEmu();
                }).setNegativeButton("Batal", null).show();
    }

    // ---------------- Cover
    private void pickCover() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        startActivityForResult(i, REQ_COVER);
    }

    private void refreshCover() {
        String p = Prefs.getString(this, Prefs.COVER_PATH);
        coverStatus.setText(p != null && new File(p).exists()
                ? "Cover kustom aktif (tampil di menu utama)."
                : "Memakai banner bawaan. Aplikasi tidak menyertakan artwork resmi game; pilih gambar cover milik Anda bila mau.");
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        if (req == REQ_ISO) {
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception e) {
                UiKit.message(this, "Peringatan",
                        "Izin permanen untuk file ini tidak dapat disimpan; lokasi mungkin tidak diingat setelah aplikasi ditutup. "
                      + "Pilih file lewat 'Dokumen/Penyimpanan internal' bila memungkinkan.");
            }
            String old = Prefs.getString(this, Prefs.ISO_URI);
            if (old != null && !old.equals(uri.toString())) {
                try { getContentResolver().releasePersistableUriPermission(Uri.parse(old), Intent.FLAG_GRANT_READ_URI_PERMISSION); }
                catch (Exception ignored) { }
            }
            Prefs.putString(this, Prefs.ISO_URI, uri.toString());
            refreshIso();
        } else if (req == REQ_COVER) {
            UiKit.IO.execute(() -> {
                File out = new File(getFilesDir(), "cover.img");
                boolean ok = false;
                try (InputStream in = getContentResolver().openInputStream(uri);
                     OutputStream os = new FileOutputStream(out)) {
                    if (in != null) { Io.copy(in, os); ok = true; }
                } catch (Exception ignored) { }
                final boolean fine = ok;
                if (fine) Prefs.putString(this, Prefs.COVER_PATH, out.getAbsolutePath());
                runOnUiThread(() -> {
                    if (!UiKit.alive(this)) return;
                    if (!fine) UiKit.message(this, "Gagal", "Gambar cover tidak dapat dibaca.");
                    refreshCover();
                });
            });
        }
    }
}
