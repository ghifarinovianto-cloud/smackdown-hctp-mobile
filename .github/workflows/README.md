# SmackDown HCTP Mobile v1.0
Package: `com.smackdown.hctp.mobile` • Java • tanpa dependensi eksternal • minSdk 26 • targetSdk 35

## STATUS JUJUR (baca dulu)
Ini adalah **launcher bertema SmackDown!** yang mengelola ISO, memory card, pengaturan grafis, dan layout kontrol,
lalu **mengirim ISO ke emulator PS2 eksternal** yang Anda pasang sendiri.
**Aplikasi ini TIDAK berisi engine emulasi PS2.** Game tidak berjalan di dalam aplikasi ini.
Proyek ini **belum pernah dikompilasi atau diuji di perangkat** oleh pembuatnya (lingkungan penyusunan tidak punya
Android SDK). Kemungkinan ada kesalahan kompilasi kecil; lihat "Jika build gagal".

| Fitur | Status |
|---|---|
| Menu utama 8 tombol + animasi + cover | Berfungsi (UI) |
| Pilih ISO via SAF, ingat lokasi, nama/ukuran, cek keterbacaan, cek ISO9660 + ID game | Berfungsi (logika nyata, belum diuji di HP) |
| PLAY NOW / NEW GAME / CONTINUE | Mengirim intent ke emulator terpilih. **Apakah game benar-benar boot bergantung pada emulator** |
| Memory card: pilih, validasi header, backup, pulihkan (dengan backup pengaman) | Berfungsi (belum diuji di HP) |
| Save tidak digabung ke ISO; kartu tidak dimodifikasi kecuali saat "Pulihkan" | Ya, by design |
| Graphics: Resolution/Rendering/Filtering/Frame Rate/Aspect/VSync/Performance | Tersimpan + ekspor potongan konfigurasi. **Tidak otomatis diterapkan ke emulator lain** |
| Virtual gamepad (D-Pad, 2 analog, X/O/□/△, L1/L2/R1/R2, START/SELECT), geser/ukuran/opasitas | Berfungsi sebagai editor + mode uji sentuhan. **Belum menggerakkan game** (tidak ada engine tertanam) |
| Menjalankan game di dalam aplikasi | **TIDAK ADA** |

Catatan semantik tombol (karena emulator eksternal tidak bisa dikendalikan penuh):
- **NEW GAME**: backup otomatis memory card (jika dipilih) lalu boot ISO. Pilih "New" di dalam game.
- **CONTINUE**: aktif setelah pernah meluncurkan; boot ISO. Pilih "Load" di dalam game. Aplikasi tidak bisa memuat save-state emulator.
- **LOAD SAVE DATA**: membuka pengelola memory card/backup.

## Cara build APK
Prasyarat: Android Studio (Ladybug 2024.2+ atau lebih baru), JDK 17 (bawaan Android Studio), Android SDK Platform 35.
1. Ekstrak ZIP, **File > Open** folder `SmackDownHCTPMobile`.
2. Tunggu Gradle sync (Gradle 8.9 + AGP 8.7.3 akan diunduh otomatis).
3. **Build > Build Bundle(s)/APK(s) > Build APK(s)**.
4. APK: `app/build/outputs/apk/debug/app-debug.apk`. Pindahkan ke HP, izinkan "install dari sumber ini".

Via terminal (setelah sync pertama di Android Studio, atau `gradle wrapper` bila Gradle terpasang):
`./gradlew assembleDebug`

APK release butuh keystore Anda sendiri (Build > Generate Signed Bundle/APK).

### Jika build gagal
Salin pesan error pertama dari tab **Build** dan kirim ke saya; kemungkinan perbaikannya satu-dua baris.

## Cara menguji di Redmi 13C
1. Pasang emulator PS2 open-source, mis. **ARMSX2** (GPL-3.0) dari sumber resminya, dan siapkan BIOS dari konsol PS2 milik Anda.
2. Buka aplikasi > SETTINGS > GAME & EMULATOR: pilih ISO milik Anda, pilih emulator terpasang. Cek status ISO (harus "Dapat dibaca: Ya", "ISO9660: Ya").
3. SETTINGS > MEMORY CARD: pilih file kartu .ps2 yang juga dipakai emulator; coba BACKUP.
4. Tekan PLAY NOW. Lihat pesan hasil: jika emulator hanya terbuka di beranda, emulator itu tidak mendukung boot via intent, pilih ISO di dalam emulator.
5. CONTROLS: uji editor dan mode uji sentuhan.

Ekspektasi performa: Helio G85/Mali-G52 MC2 ada di batas bawah emulasi PS2. Gunakan preset rekomendasi (1x, OpenGL, mode Performa) tetapi tidak ada jaminan FPS penuh.

## Struktur proyek
```
app/src/main/java/com/smackdown/hctp/mobile/
  MainActivity            menu utama, alur PLAY/NEW/CONTINUE
  SettingsActivity        hub pengaturan
  GameLibraryActivity     ISO (SAF), emulator, cover
  SaveDataActivity        memory card, backup, pulihkan
  GraphicsActivity        pengaturan grafis + ekspor ini
  ControlsActivity        editor/penguji gamepad (landscape)
  InfoActivity            informasi game + status fitur jujur
  VirtualGamepadView      gamepad virtual multi-touch
  IsoManager              validasi ISO9660, baca SYSTEM.CNF
  MemoryCardManager       validasi/backup/restore kartu
  EmulatorLauncher        jembatan ke emulator eksternal
  GraphicsSettings, Prefs, Io, UiKit, BaseActivity
```
Detail keputusan integrasi engine: `docs/ENGINE_INTEGRATION.md`.
