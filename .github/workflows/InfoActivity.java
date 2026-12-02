package com.smackdown.hctp.mobile;

import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class InfoActivity extends BaseActivity {
    private TextView gameBox, cardBox;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout c = UiKit.page(this, "GAME INFORMATION");

        c.addView(UiKit.section(this, "GAME"));
        gameBox = UiKit.infoBox(this, "Memeriksa…");
        c.addView(gameBox);

        c.addView(UiKit.section(this, "MEMORY CARD"));
        cardBox = UiKit.infoBox(this, "Memeriksa…");
        c.addView(cardBox);

        c.addView(UiKit.section(this, "EMULATOR"));
        String pkg = Prefs.getString(this, Prefs.EMU_PKG);
        c.addView(UiKit.infoBox(this,
                (pkg == null ? "Belum dipilih" : EmulatorLauncher.labelOf(this, pkg) + " (" + pkg + ")")
              + "\nEngine emulasi di dalam aplikasi ini: TIDAK ADA.\n"
              + "SmackDown HCTP Mobile bertindak sebagai launcher yang mengirim ISO ke emulator PS2 eksternal."));

        c.addView(UiKit.section(this, "STATUS FITUR v1.0"));
        c.addView(UiKit.infoBox(this,
                "BERFUNGSI:\n"
              + "• Pilih ISO via SAF, simpan lokasi, cek keterbacaan + ISO9660 + ID game\n"
              + "• Pilih emulator terpasang & kirim perintah boot (hasil bergantung emulator)\n"
              + "• Pilih memory card, validasi format, backup, pulihkan (dengan backup pengaman)\n"
              + "• Pengaturan grafis + ekspor potongan konfigurasi\n"
              + "• Editor posisi/ukuran/opasitas kontrol virtual + mode uji sentuhan\n\n"
              + "BELUM ADA / TIDAK BERFUNGSI:\n"
              + "• Menjalankan game di dalam aplikasi ini (tidak ada engine tertanam)\n"
              + "• Mengirim input gamepad virtual ke emulator eksternal (emulator memakai overlay-nya sendiri)\n"
              + "• Menerapkan pengaturan grafis otomatis ke emulator lain\n"
              + "• Menetapkan memory card di emulator lain secara otomatis"));

        c.addView(UiKit.section(this, "LEGAL"));
        c.addView(UiKit.infoBox(this,
                "Aplikasi ini tidak menyertakan game, BIOS, maupun emulator. Gunakan ISO dari disc milik Anda sendiri "
              + "dan BIOS dari konsol PS2 milik Anda. SmackDown! dan WWE adalah merek dagang pemiliknya; "
              + "aplikasi ini tidak berafiliasi dengan mereka dan tidak memuat artwork resmi."));

        Button back = UiKit.button(this, "KEMBALI");
        back.setOnClickListener(v -> finish());
        c.addView(back, UiKit.lp(this, 24));

        load();
    }

    private void load() {
        final String iso = Prefs.getString(this, Prefs.ISO_URI);
        final String card = Prefs.getString(this, Prefs.CARD_URI);
        UiKit.IO.execute(() -> {
            final String g;
            if (iso == null) g = "Belum ada ISO dipilih.";
            else {
                IsoManager.IsoInfo i = IsoManager.inspect(this, Uri.parse(iso));
                g = "SmackDown! Here Comes the Pain (PS2)\nBerkas: " + i.name + "\nUkuran: " + Io.formatSize(i.size)
                        + "\nID disc: " + (i.bootId != null ? i.bootId : "tidak terbaca")
                        + "\nStatus: " + (i.readable ? "dapat dibaca" : "TIDAK dapat dibaca") + " — " + i.message;
            }
            final String m;
            if (card == null) m = "Belum ada memory card dipilih.";
            else {
                MemoryCardManager.CardInfo ci = MemoryCardManager.inspect(this, Uri.parse(card));
                m = ci.name + "\nUkuran: " + Io.formatSize(ci.size) + "\n" + ci.message;
            }
            runOnUiThread(() -> {
                if (!UiKit.alive(this)) return;
                gameBox.setText(g);
                cardBox.setText(m);
            });
        });
    }
}
