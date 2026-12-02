package com.smackdown.hctp.mobile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.text.DateFormat;
import java.util.Date;

/**
 * Pengelolaan Save Data = pengelolaan file Memory Card PS2 virtual + backup/restore.
 * Tidak menggabungkan save ke ISO, tidak mengubah isi kartu kecuali saat pemulihan
 * eksplisit (yang selalu didahului backup pengaman).
 */
public class SaveDataActivity extends BaseActivity {
    private static final int REQ_CARD = 1;
    private TextView cardStatus;
    private LinearLayout backupList;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout c = UiKit.page(this, "MEMORY CARD & SAVE DATA");

        c.addView(UiKit.infoBox(this,
                "Save data game disimpan EMULATOR di file memory card (.ps2 / .mc2). Aplikasi ini hanya memilih, "
              + "memeriksa, dan mencadangkan file itu. Save TIDAK digabung ke ISO. "
              + "Agar game memakai kartu yang sama, arahkan slot Memory Card di pengaturan emulator ke file yang sama."),
                UiKit.lp(this, 14));

        c.addView(UiKit.section(this, "MEMORY CARD AKTIF"));
        cardStatus = UiKit.infoBox(this, "");
        c.addView(cardStatus);

        Button pick = UiKit.button(this, "PILIH FILE MEMORY CARD");
        pick.setOnClickListener(v -> pickCard());
        c.addView(pick, UiKit.lp(this, 10));

        Button backup = UiKit.button(this, "BACKUP SEKARANG");
        backup.setOnClickListener(v -> backupNow());
        c.addView(backup, UiKit.lp(this, 8));

        Button forget = UiKit.button(this, "LEPAS PILIHAN KARTU (file tidak dihapus)");
        forget.setOnClickListener(v -> {
            Prefs.putString(this, Prefs.CARD_URI, null);
            Prefs.putString(this, Prefs.CARD_NAME, null);
            refreshCard();
            refreshBackups();
        });
        c.addView(forget, UiKit.lp(this, 8));

        c.addView(UiKit.section(this, "DAFTAR BACKUP"));
        backupList = new LinearLayout(this);
        backupList.setOrientation(LinearLayout.VERTICAL);
        c.addView(backupList);

        Button back = UiKit.button(this, "KEMBALI");
        back.setOnClickListener(v -> finish());
        c.addView(back, UiKit.lp(this, 24));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshCard();
        refreshBackups();
    }

    private void pickCard() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, REQ_CARD);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_CARD || res != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        int granted = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try {
            getContentResolver().takePersistableUriPermission(uri, granted);
        } catch (Exception e1) {
            try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
            catch (Exception ignored) { }
        }
        UiKit.IO.execute(() -> {
            final MemoryCardManager.CardInfo ci = MemoryCardManager.inspect(this, uri);
            runOnUiThread(() -> {
                if (!UiKit.alive(this)) return;
                if (!ci.readable) {
                    UiKit.message(this, "Tidak dapat dibaca", ci.message);
                } else if (!ci.validFormat) {
                    UiKit.confirm(this, "Format tidak dikenali", ci.message + "\n\nTetap pakai file ini?", "TETAP PAKAI",
                            () -> acceptCard(uri, ci));
                } else {
                    acceptCard(uri, ci);
                }
            });
        });
    }

    private void acceptCard(Uri uri, MemoryCardManager.CardInfo ci) {
        Prefs.putString(this, Prefs.CARD_URI, uri.toString());
        Prefs.putString(this, Prefs.CARD_NAME, ci.name);
        refreshCard();
        refreshBackups();
    }

    private void refreshCard() {
        final String u = Prefs.getString(this, Prefs.CARD_URI);
        if (u == null) {
            cardStatus.setText("Belum ada memory card dipilih.\nBuat/format kartu baru lewat emulator Anda; aplikasi ini tidak membuat kartu sendiri agar tidak menghasilkan file tidak valid.");
            cardStatus.setTextColor(UiKit.GREY);
            return;
        }
        cardStatus.setText("Memeriksa…");
        UiKit.IO.execute(() -> {
            final MemoryCardManager.CardInfo ci = MemoryCardManager.inspect(this, Uri.parse(u));
            runOnUiThread(() -> {
                if (!UiKit.alive(this)) return;
                cardStatus.setText("Nama: " + ci.name + "\nUkuran: " + Io.formatSize(ci.size)
                        + "\nDapat dibaca: " + (ci.readable ? "Ya" : "TIDAK")
                        + "\nFormat PS2: " + (ci.validFormat ? "Valid" : "Tidak terdeteksi")
                        + "\n" + ci.message);
                cardStatus.setTextColor(ci.readable ? UiKit.WHITE : 0xFFFF8A80);
            });
        });
    }

    private void backupNow() {
        final String u = Prefs.getString(this, Prefs.CARD_URI);
        if (u == null) { UiKit.message(this, "Backup", "Pilih file memory card dulu."); return; }
        UiKit.IO.execute(() -> {
            String msg;
            try {
                File f = MemoryCardManager.backup(this, Uri.parse(u), "memcard_");
                msg = "Backup dibuat:\n" + f.getName() + " (" + Io.formatSize(f.length()) + ")";
            } catch (Exception e) {
                msg = "Backup gagal: " + e.getMessage();
            }
            final String m = msg;
            runOnUiThread(() -> {
                if (!UiKit.alive(this)) return;
                UiKit.message(this, "Backup", m);
                refreshBackups();
            });
        });
    }

    private void refreshBackups() {
        backupList.removeAllViews();
        File[] files = MemoryCardManager.listBackups(this);
        if (files.length == 0) {
            backupList.addView(UiKit.infoBox(this, "Belum ada backup."));
            return;
        }
        for (final File f : files) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundResource(R.drawable.bg_panel);
            int p = UiKit.dp(this, 12);
            row.setPadding(p, p, p, p);

            row.addView(UiKit.text(this, f.getName(), 13, UiKit.WHITE, true));
            row.addView(UiKit.text(this, Io.formatSize(f.length()) + " • "
                    + DateFormat.getDateTimeInstance().format(new Date(f.lastModified())), 12, UiKit.GREY, false));

            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            btns.setGravity(Gravity.END);
            Button restore = UiKit.button(this, "PULIHKAN");
            restore.setMinHeight(UiKit.dp(this, 40));
            restore.setTextSize(12);
            restore.setOnClickListener(v -> askRestore(f));
            Button del = UiKit.button(this, "HAPUS");
            del.setMinHeight(UiKit.dp(this, 40));
            del.setTextSize(12);
            del.setOnClickListener(v -> UiKit.confirm(this, "Hapus backup?", f.getName(), "HAPUS", () -> {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
                refreshBackups();
            }));
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            bl.setMargins(0, 0, UiKit.dp(this, 8), 0);
            btns.addView(restore, bl);
            btns.addView(del, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(btns, UiKit.lp(this, 8));

            backupList.addView(row, UiKit.lp(this, 8));
        }
    }

    private void askRestore(final File backup) {
        final String u = Prefs.getString(this, Prefs.CARD_URI);
        if (u == null) { UiKit.message(this, "Pulihkan", "Pilih file memory card tujuan dulu."); return; }
        UiKit.confirm(this, "Pulihkan backup?",
                "Isi memory card yang dipilih akan DITIMPA dengan backup ini.\n"
              + "Kondisi kartu saat ini dicadangkan otomatis dulu (awalan 'pre-restore_').\n\n"
              + "Pastikan emulator sedang ditutup.", "PULIHKAN", () ->
            UiKit.IO.execute(() -> {
                String msg;
                try {
                    File safety = MemoryCardManager.restore(this, backup, Uri.parse(u));
                    msg = "Pemulihan selesai.\nBackup pengaman: " + safety.getName();
                } catch (Exception e) {
                    msg = "Pemulihan gagal: " + e.getMessage()
                        + "\nBackup pengaman (bila sudah dibuat) tersimpan di daftar backup.";
                }
                final String m = msg;
                runOnUiThread(() -> {
                    if (!UiKit.alive(this)) return;
                    UiKit.message(this, "Pulihkan", m);
                    refreshBackups();
                    refreshCard();
                });
            }));
    }
}
