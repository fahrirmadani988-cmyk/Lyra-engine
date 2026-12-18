# Jabar Asisten

Asisten berbahasa Indonesia untuk Android 8 dan yang lebih baru. [Unduh APK uji dari GitHub Releases](https://github.com/fahrirmadani988-cmyk/Lyra-engine/releases/latest/download/JabarAsisten.apk).

<img src="docs/beranda.png" width="305" alt="Beranda Jabar Asisten"> <img src="docs/asisten.png" width="305" alt="Penyiapan Jabar Asisten">

## Mulai

1. Di layar awal, ketuk **Asisten bawaan** dan pilih Jabar di dialog sistem. Android dapat membuka setelan aplikasi default pada beberapa HP. Gestur asisten yang didukung HP membuka pilihan suara atau teks. Pilihan ini tidak mengaktifkan mikrofon secara otomatis.
2. Ketuk **Hai Jabar**, izinkan mikrofon dan notifikasi. Diperlukan pengenal suara lokal bahasa Indonesia di Android 12+. Coba “Hai Jabar”, tunggu sapaan, lalu ucapkan perintah. Ketuk **Dengar sapaan Jabar** untuk memutar contoh. Dari beranda, ketuk baris Hai Jabar untuk kembali ke penyiapan.
3. Untuk memakai AI, buka **Profil pribadi** bila memiliki kode privat. Kode membuka dua kunci OpenRouter terenkripsi dan menggantikan kunci yang tersimpan. Jika tidak memiliki kode, gunakan [kunci OpenRouter sendiri](https://openrouter.ai/settings/keys) di **Pengaturan → Kunci obrolan** dan **Kunci Fish Audio S3 Pro**. Jangan berbagi kode atau kunci. Batasi penggunaan akun dan cabut kunci jika terungkap.
4. Tombol mengambang memerlukan izin tampil di atas aplikasi lain. Tombol J dapat digeser. **Kunci layar** meminta hak admin perangkat hanya untuk mengunci layar. Matikan hak ini sebelum menghapus aplikasi. Android bisa meminta PIN setelah dikunci.
5. Pilih **Pindai folder** dan tentukan folder lewat pemilih Android. Coba mode baca dahulu. Hapus otomatis perlu persetujuan tersendiri untuk setiap pemindaian. Penghapusan bersifat permanen, termasuk berkas uji yang cocok. Cadangkan berkas penting terlebih dahulu.

## Akses suara

- Tekan **+** untuk contoh perintah. Mikrofon sekali pakai memakai layanan pengenalan suara Android yang mungkin mengirim audio ke penyedia melalui jaringan. Untuk “Hai Jabar”, pengenalan frasa dilakukan di HP. Sapaan direkam dengan Fish Audio S3 Pro dan diputar dari APK tanpa perlu internet.
- Mode siaga menggunakan layanan latar depan dengan notifikasi yang bisa dihentikan. Jabar mencoba lagi jika pengenal lokal terputus sementara. Saat HP terkunci, hanya sapaan dan jam yang tersedia. Saat Jabar di latar belakang, ketuk notifikasi perintah jika aplikasi tidak terbuka otomatis.
- Pengenalan suara berjalan dalam sesi berulang dan dapat menguras baterai. Android dapat menunda atau menghentikannya. Jika HP dimulai ulang, ketuk pengingat atau buka Jabar untuk melanjutkan. Pilihan disimpan sampai fitur dimatikan dari aplikasi atau melalui **Hentikan** di notifikasi.

## Batasan dan privasi

- Profil menggunakan AES-GCM dengan kunci acak yang terpisah dari APK. Siapa pun yang mendapat kode dan paket bisa membuka kedua kunci. Perlakukan kode seperti kata sandi. Menghapus kunci di HP tidak membatalkan kunci di akun OpenRouter. Kode tidak dikirim ke layanan eksternal.

- Perintah lokal mencakup jam, baterai, volume, senter, timer, peta, membuka aplikasi, kunci layar, dan membuka pemindai. Respons model tidak dapat menjalankan perintah. Beberapa tindakan memerlukan konfirmasi sistem.
- Di luar perintah lokal, pertanyaan dan sampai enam pasang pesan AI sebelumnya dikirim langsung ke OpenRouter bila ada kunci. Aplikasi mencoba `meta/muse-ember:free`, kemudian `openrouter/free` bila model tidak tersedia. Tarif masukan dan keluaran dibatasi nol. Ketersediaan dan kuota bergantung pada penyedia.
- Saat Fish Audio diaktifkan, teks jawaban yang dibacakan dikirim ke OpenRouter melalui `fish-audio/s3-pro:free`. Jika gagal, aplikasi mencoba mesin TTS Android. Mesin ini mungkin memerlukan jaringan. Bacaan dibatasi 3.900 karakter pertama. Matikan **Bacakan jawaban** untuk menonaktifkan pemutaran otomatis.
- Kunci disimpan dengan AES-GCM dari Android Keystore di perangkat. Pesan disimpan di memori sesi. Tombol obrolan baru menghapus sesi lokal. Kebijakan data layanan eksternal tetap berlaku.
- Pemindai mencocokkan SHA-256 berkas hingga 256 MiB dengan 80 hash dari [ESET malware-ioc](https://github.com/eset/malware-ioc) (SpyLoan, VajraSpy, AridSpy, GravityRAT, GREF, NGate, Kamran, GhostChat) serta satu hash uji EICAR. Daftar bersifat statis. Hanya berkas yang terbaca dalam folder pilihan diperiksa. Aplikasi tidak menganalisis perilaku, membongkar arsip, atau menghapus aplikasi terpasang. Gunakan juga Play Protect. Hindari folder cloud jika tidak ingin penyedia file mengunduh atau menyinkronkan perubahan.
- APK uji memakai tanda tangan debug sementara. Jika tanda tangan berubah, Android memerlukan pencopotan versi lama sebelum memasang ulang. Simpan kunci pribadi dengan aman di luar aplikasi.

## Pengembangan

Gunakan JDK 21, Android SDK Platform 35, Build Tools 35.0.0, Python 3 dan variabel ANDROID_HOME.

```sh
bash tools/android.sh
mkdir -p build/tests
javac --release 8 -d build/tests android/src/id/jabar/asisten/Commands.java tests/CommandsTest.java
java -cp build/tests id.jabar.asisten.CommandsTest
```

APK tersedia di `build/JabarAsisten.apk`. Untuk menguji antarmuka dengan Chromium dan Playwright Python, jalankan `python3 -m http.server 8981 -d ui --bind 127.0.0.1` lalu `python3 tests/layout.py` di terminal lain. Pengujian ini menyimulasikan antarmuka Android. Uji perangkat fisik masih diperlukan untuk mikrofon, admin, overlay, pemindaian dan audio.

GitHub Actions membangun APK dari main. Tag v* juga menerbitkan APK dan SHA256SUMS.txt. Proyek Lyra terdahulu ada di [legacy/lyra](legacy/lyra) dan [rilis sebelumnya](https://github.com/fahrirmadani988-cmyk/Lyra-engine/releases/tag/v0.1.0-build.1).
