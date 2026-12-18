# Jabar Asisten

Asisten berbahasa Indonesia untuk Android 8 dan yang lebih baru. [Unduh APK dari GitHub Releases](https://github.com/fahrirmadani988-cmyk/Lyra-engine/releases/latest/download/JabarAsisten.apk).

<img src="docs/beranda.png" width="305" alt="Beranda Jabar Asisten"> <img src="docs/tema.png" width="305" alt="Pilihan tema aplikasi">

## Pindah ke versi 1.4 dan sesudahnya

Versi 1.0 sampai 1.3 menggunakan sertifikat sementara yang berbeda tiap rilis. Android menolak pembaruan langsung antarsertifikat ini. Versi baru memakai ikon hijau, identitas `id.jabar.asisten.stable`, dan sertifikat rilis tetap. Kedua versi bisa terpasang bersamaan selama perpindahan.

1. Pasang versi baru. Atur ulang preferensi, izin, profil dan pilihan asisten bawaan satu kali. Android memisahkan data kedua aplikasi. Simpan kode aktivasi atau kunci pribadi sebelum mencopot versi lama.
2. Jika versi lama masih ada, buka **Pengaturan → Kelola aplikasi** di Jabar baru atau ketuk panduan di layar awal. Di **Aplikasi admin perangkat**, pilih **Jabar Asisten** lama dan nonaktifkan. Alternatifnya, buka Jabar lama lalu matikan **Pengaturan → Kunci layar**. Jika perangkat dikelola organisasi, hubungi admin perangkat.
3. Ketuk **Buka info versi lama**. Periksa bahwa aplikasi berikon biru, lalu pilih **Copot pemasangan**. Jika kedua aplikasi mendengarkan, hentikan Jabar lama dari notifikasinya.
4. Mulai versi 1.4, pasang rilis yang lebih baru langsung di atas versi hijau. Untuk mencopot versi ini, buka **Pengaturan → Kelola aplikasi → Copot versi ini**, lalu konfirmasi di Android. Pencopotan menghapus data lokal. Menghapus berkas APK di Unduhan saja tidak mencopot aplikasinya.

<img src="docs/kelola.png" width="305" alt="Panduan melepas versi lama dan pilihan mengelola versi saat ini">

## Mulai

1. Di layar awal, ketuk **Asisten bawaan** dan pilih Jabar di dialog sistem. Android dapat membuka setelan aplikasi default pada beberapa HP. Gestur asisten yang didukung HP membuka pilihan suara atau teks. Pilihan ini tidak mengaktifkan mikrofon secara otomatis.
2. Ketuk **Hai Jabar**, izinkan mikrofon dan notifikasi. Fitur ini memerlukan Android 11 atau lebih baru dengan pengenal suara bahasa Indonesia yang kompatibel. Coba “Hai Jabar, jeda musik” dalam satu kalimat. Saat Mode senyap aktif di latar belakang, Jabar tidak membacakan sapaan saat layar terbuka. Ketuk **Dengar sapaan Jabar** untuk memutar contoh. Dari beranda, ketuk baris Hai Jabar untuk kembali ke penyiapan.
3. Untuk memakai AI, buka **Profil pribadi** bila memiliki kode privat. Kode membuka dua kunci OpenRouter terenkripsi dan menggantikan kunci yang tersimpan. Jika tidak memiliki kode, gunakan [kunci OpenRouter sendiri](https://openrouter.ai/settings/keys) di **Pengaturan → Kunci obrolan** dan **Kunci Fish Audio S3 Pro**. Jangan berbagi kode atau kunci. Batasi penggunaan akun dan cabut kunci jika terungkap.
4. Tombol mengambang memerlukan izin tampil di atas aplikasi lain. Tombol J dapat digeser. Versi baru tidak memakai hak admin perangkat. Gunakan tombol daya HP untuk mengunci layar.
5. Pilih **Pindai folder** dan tentukan folder lewat pemilih Android. Coba mode baca dahulu. Hapus otomatis perlu persetujuan tersendiri untuk setiap pemindaian. Penghapusan bersifat permanen, termasuk berkas uji yang cocok. Cadangkan berkas penting terlebih dahulu.

## Tema aplikasi

Pilih **Pengaturan → Tema aplikasi**. Ketuk pratinjau untuk langsung menerapkan tema ke beranda, percakapan, pengaturan dan kontrol mengambang. Pilihan tersimpan di HP sampai data aplikasi dihapus atau aplikasi dicopot.

| Tema | Tampilan |
| --- | --- |
| Liquid Glass | Biru senja dan panel kaca. Ini tema awal. |
| Fajar | Langit cerah, warna persik dan teks gelap. |
| Rimba | Hijau hutan dan aksen mint. |
| AMOLED | Latar hitam polos dan elemen monokrom. |
| Ikuti sistem | Fajar untuk mode terang dan Liquid Glass untuk mode gelap. |

<img src="docs/fajar.png" width="210" alt="Fajar"> <img src="docs/rimba.png" width="210" alt="Rimba"> <img src="docs/amoled.png" width="210" alt="AMOLED">

## Kontrol saat menggunakan aplikasi lain

Pilih **Media** di beranda Liquid Glass. Kontrol perangkat memakai API Android langsung dan tidak memerlukan server MCP. Obrolan AI serta pembacaan teks dinamis tetap dapat terhubung langsung ke OpenRouter.

- **Pemutar utama** mengikuti tujuan tombol media Android. Coba “Jeda musik”, “Lanjutkan musik”, “Lagu berikutnya”, “Lagu sebelumnya”, atau “Turunkan volume”. Kemampuan setiap pemutar bergantung pada dukungan aplikasi. Volume berlaku untuk media di HP.
- **Pilih pemutar** memungkinkan kontrol sesi media aplikasi tertentu. Android meminta akses notifikasi untuk menemukan sesi tersebut. Izin ini luas dan opsional. Kode hanya meminta sesi media dan tidak memproses atau mengirim isi notifikasi. Di beberapa versi Android, sistem membatasi izin ini untuk APK yang dipasang manual. Pengguna dapat tetap menggunakan pemutar utama.
- Putar media dahulu, ketuk **Perbarui**, kemudian pilih nama aplikasi. Pilihan ini berlaku juga untuk tombol panel mini, notifikasi dan perintah suara umum selama proses Jabar hidup. Perintah seperti “Jeda Spotify” menyasar pemutar dengan nama itu jika sesinya aktif. Jika sesi berakhir, pilih ulang. Jabar tidak membuka aplikasi lain secara otomatis.
- **Panel mengambang** memerlukan izin tampil di atas aplikasi lain. Ketuk tombol J untuk menampilkan kontrol ringkas yang menutup sendiri. Geser tombol untuk memindahkannya. Pilih J di panel untuk membuka aplikasi lengkap. Notifikasi layanan juga menyediakan tombol putar/jeda dan berikutnya.
- **Mode senyap** bisa dipilih. Di **Pengaturan → Suara & kepekaan**, aktifkan Jawaban suara untuk mendengar hasil melalui suara Android. Mode Lebih peka memeriksa hingga lima hasil pengenalan tanpa mengubah gain mikrofon. Saat memakai aplikasi lain, hasil perintah muncul dalam notifikasi layanan. Perintah lokal yang diizinkan mencakup media, volume, senter, jam dan baterai. Mode ini tidak membisukan suara yang dibuat oleh sistem pengenal Android atau musik yang sengaja diputar.
- Permintaan lain seperti kamera, peta, pemindaian, timer dan pertanyaan AI tanpa izin obrolan latar belakang menunggu ketukan notifikasi selama 30 detik. Jika dibiarkan, permintaan dibatalkan. Jabar tidak dapat melihat layar, membaca percakapan pribadi atau menekan tombol aplikasi lain secara bebas.

- **Obrolan AI** di Suara & kepekaan memerlukan persetujuan dan kunci obrolan. Saat HP terbuka, teks yang tidak dikenali sebagai perintah setelah panggilan dikirim ke OpenRouter. Jawaban dibaca hingga 550 karakter tanpa riwayat obrolan. Mode senyap menjeda fitur ini.

## Akses suara

- Tekan **+** untuk contoh perintah. Mikrofon sekali pakai memakai layanan pengenalan suara Android yang mungkin mengirim audio ke penyedia melalui jaringan. Untuk “Hai Jabar”, Android 12+ mengutamakan pengenal di perangkat jika tersedia. Android 11 dan HP yang tidak menyediakan pengenal lokal bisa menggunakan layanan suara sistem dengan persetujuan pengguna. Jabar meminta mode luring, tetapi penyedia layanan sistem dapat memproses audio lewat jaringan sepanjang mode siaga aktif. Jika kamu memerlukan jaminan luring, jangan aktifkan pilihan pengenal sistem. Sapaan direkam dengan Fish Audio S3 Pro dan diputar dari APK tanpa perlu internet.
- Mode siaga menggunakan layanan latar depan dengan notifikasi yang bisa dihentikan. Jabar mencoba lagi jika pengenal lokal terputus sementara. Saat HP terkunci, hanya sapaan dan jam yang tersedia.
- Pengenalan suara berjalan dalam sesi berulang dan dapat menguras baterai. Android dapat menunda atau menghentikannya. Jika HP dimulai ulang, ketuk pengingat atau buka Jabar untuk melanjutkan. Pilihan disimpan sampai fitur dimatikan dari aplikasi atau melalui **Hentikan** di notifikasi.

## Batasan dan privasi

- Profil menggunakan AES-GCM dengan kunci acak yang terpisah dari APK. Siapa pun yang mendapat kode dan paket bisa membuka kedua kunci. Perlakukan kode seperti kata sandi. Menghapus kunci di HP tidak membatalkan kunci di akun OpenRouter. Kode tidak dikirim ke layanan eksternal.

- Perintah lokal mencakup kontrol media, jam, baterai, volume, senter, timer, peta, membuka aplikasi, dan membuka pemindai. Respons model tidak dapat menjalankan perintah. Beberapa tindakan memerlukan konfirmasi sistem.
- Di luar perintah lokal, pertanyaan dan sampai enam pasang pesan AI sebelumnya dikirim langsung ke OpenRouter bila ada kunci. Aplikasi mencoba `meta/muse-ember:free`, kemudian `openrouter/free` bila model tidak tersedia. Tarif masukan dan keluaran dibatasi nol. Ketersediaan dan kuota bergantung pada penyedia.
- Saat Fish Audio diaktifkan, teks jawaban yang dibacakan dikirim ke OpenRouter melalui `fish-audio/s3-pro:free`. Jika gagal, aplikasi mencoba mesin TTS Android. Mesin ini mungkin memerlukan jaringan. Bacaan dibatasi 3.900 karakter pertama. Matikan **Bacakan jawaban** untuk menonaktifkan pemutaran otomatis.
- Kunci disimpan dengan AES-GCM dari Android Keystore di perangkat. Pesan disimpan di memori sesi. Tombol obrolan baru menghapus sesi lokal. Kebijakan data layanan eksternal tetap berlaku.
- Pemindai mencocokkan SHA-256 berkas hingga 256 MiB dengan 80 hash dari [ESET malware-ioc](https://github.com/eset/malware-ioc) (SpyLoan, VajraSpy, AridSpy, GravityRAT, GREF, NGate, Kamran, GhostChat) serta satu hash uji EICAR. Daftar bersifat statis. Hanya berkas yang terbaca dalam folder pilihan diperiksa. Aplikasi tidak menganalisis perilaku, membongkar arsip, atau menghapus aplikasi terpasang. Gunakan juga Play Protect. Hindari folder cloud jika tidak ingin penyedia file mengunduh atau menyinkronkan perubahan.
- Android tetap meminta konfirmasi ketika memasang atau mencopot. Pembatasan profil kerja atau pengelolaan perangkat berlaku.

## Pengembangan

Gunakan JDK 21, Android SDK Platform 35, Build Tools 35.0.0, Python 3 dan variabel ANDROID_HOME.

```sh
bash tools/android.sh --test
mkdir -p build/tests
javac --release 8 -d build/tests android/src/id/jabar/asisten/{Commands,Preferences}.java tests/{Commands,Preferences}Test.java
java -cp build/tests id.jabar.asisten.PreferencesTest
java -cp build/tests id.jabar.asisten.CommandsTest
```

APK khusus pengujian tersedia di `build/test.apk`. Jangan memasangnya di HP yang memakai versi rilis karena tanda tangannya berbeda. Untuk menguji antarmuka dengan Chromium dan Playwright Python, jalankan `python3 -m http.server 8981 -d ui --bind 127.0.0.1` lalu `python3 tests/layout.py`, `python3 tests/themes.py`, dan `python3 tests/migration.py` di terminal lain. Pengujian ini menyimulasikan antarmuka Android. Uji perangkat fisik masih diperlukan untuk mikrofon, overlay, pemindaian dan audio.

## Menyiapkan rilis kompatibel

- Pertahankan nama paket dan naikkan `versionCode` serta `versionName` di manifest. Jangan mengganti sertifikat yang sidik jarinya tersimpan di `distribution/certificate.sha256`.
- Kunci privat tidak disimpan di repositori. Gunakan keystore asli melalui `JABAR_KEYSTORE` dan path berkas kata sandi melalui `JABAR_PASSWORD_FILE`. Simpan cadangan keduanya secara aman. Kehilangan kunci akan menghalangi pembaruan berikutnya.
- Dengan ECJ 3.39.0, Build Tools 35.0.0 dan Platform 35 yang sama seperti CI, jalankan `bash tools/android.sh --release`. Skrip memeriksa sertifikat sebelum menyalin APK ke `distribution/JabarAsisten.apk`. Jika kunci hilang atau berbeda, pembuatan rilis berhenti. Sertakan APK bertanda tangan bersama perubahan kode di commit rilis.
- GitHub Actions membangun ulang kode dan membandingkan isi APK, termasuk DEX, manifest dan aset. Pengujian di main memasang versi lama berdampingan, menguji pembaruan antarversi uji dan penyimpanan tema, lalu memasang dan mencopot APK rilis di emulator Android 11. Tag v* memeriksa riwayat sertifikat dan nomor versi sebelum menerbitkan APK dan SHA256SUMS.txt.

Proyek Lyra terdahulu ada di [legacy/lyra](legacy/lyra) dan [rilis sebelumnya](https://github.com/fahrirmadani988-cmyk/Lyra-engine/releases/tag/v0.1.0-build.1).
