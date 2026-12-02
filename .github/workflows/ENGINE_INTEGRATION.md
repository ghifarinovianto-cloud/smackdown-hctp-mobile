# Integrasi engine emulator PS2 — analisis

## Mengapa v1.0 memakai emulator eksternal
Menanamkan engine PS2 ke APK berarti membangun inti C++ emulator dengan NDK, membuat lapisan JNI
(surface, audio, input, boot ISO via fd SAF, konfigurasi), lalu menguji di perangkat. Itu proyek terpisah
berskala besar dan tidak bisa dibuktikan berfungsi tanpa build + perangkat nyata. Maka v1.0 tidak
mengklaim hal itu dan memilih jalur yang jujur: launcher ke emulator eksternal.

## Opsi engine (dari yang paling sesuai)
| Engine | Lisensi | Dapat ditanam? | Catatan |
|---|---|---|---|
| **ARMSX2** (turunan PCSX2 untuk ARM, Android) | GPL-3.0, sumber terbuka di GitHub | Secara lisensi ya, **dengan syarat aplikasi Anda juga GPL-3.0 dan sumbernya dibuka** | Pengembangnya sendiri mencantumkan dukungan GPU Mali sebagai pekerjaan prioritas (sumber: laporan VGTimes tentang rilis 1.0) — risiko nyata untuk Mali-G52 |
| PCSX2 (upstream) | GPL-3.0 | Tidak ada port Android resmi | Basis dari ARMSX2 |
| Play! | Open-source (BSD-style) | Mungkin, tetapi kompatibilitas/performa PS2 lebih rendah | Belum dievaluasi mendalam di sini |
| AetherSX2 | Bukan open-source, dihentikan | **Tidak boleh** disertakan/didistribusikan ulang | Dipakai hanya jika pengguna memasangnya sendiri |
| NetherSX2 (patch biner AetherSX2) | Berbasis kode tertutup | **Tidak boleh** didistribusikan ulang | Sama seperti di atas |

Syarat umum: BIOS PS2 tidak boleh disertakan; pengguna harus memakai dump dari konsol miliknya.

## Jalur yang disarankan ke depan
1. **Tahap A (sudah ada)**: launcher + emulator eksternal. Perluas `EmulatorLauncher` dengan cara boot yang
   terdokumentasi resmi dari emulator pilihan (cek dokumentasi/kode sumber ARMSX2 untuk activity & extra intent
   yang didukung), lalu uji di perangkat.
2. **Tahap B (fork)**: bila ingin pengalaman "aplikasi mandiri" sungguhan, cara paling realistis adalah **fork
   ARMSX2**, ganti UI/branding-nya dengan tema ini, dan tambahkan layar ISO/save di dalamnya. Seluruh hasilnya
   GPL-3.0 dan perlu mengikuti ketentuan lisensi/branding proyek aslinya.
3. **Tahap C (modul native di proyek ini)**: submodule inti ARMSX2 → CMake/NDK `arm64-v8a` → JNI:
   `nativeBoot(fd/path)`, `nativeSetSurface`, `nativeSetInput(buttons, axes)`, `nativeApplyConfig(ini)`.
   `VirtualGamepadView.Listener` sudah menghasilkan event yang dapat dihubungkan ke `nativeSetInput`.
   Konsekuensi: APK jauh lebih besar dan wajib GPL-3.0.

## Keterbatasan perangkat target
Helio G85 (2×A75 + 6×A55) dan Mali-G52 MC2 adalah kelas bawah untuk emulasi PS2. Harapkan banyak adegan di bawah
kecepatan penuh pada engine apa pun; ini batas perangkat keras, bukan semata soal aplikasi.
