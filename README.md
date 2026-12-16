# Lyra Engine 0.1

[Buka editor](https://lyra-engine.vercel.app/) · [Android](https://github.com/fahrirmadani988-cmyk/Lyra-engine/releases/latest/download/LyraEngine.apk) · [Windows x64](https://github.com/fahrirmadani988-cmyk/Lyra-engine/releases/latest/download/LyraEngine-Windows.zip)

Editor game platform 3D. Runtime fisika dan aturan permainan ditulis dalam Rust dan dikompilasi ke WebAssembly. Antarmuka dan renderer menggunakan JavaScript dan Three.js. Versi Windows memakai Rust, Tao, Wry dan WebView2. Aplikasi Android memakai Java dan WebView dalam orientasi landscape.

## Memulai

1. Tekan Play pada Pulau Awan. Gunakan WASD, tombol panah atau joystick. Tekan spasi atau tombol panah atas di layar untuk melompat. Ambil tiga kristal, lewati dua celah lalu sentuh portal. Tekan Stop untuk kembali ke editor. Tombol jeda dan langkah tunggal membantu memeriksa simulasi.
2. Buka menu folder untuk mengganti level atau memulai proyek kosong. Seret aset ke level atau ketuk untuk meletakkannya di sekitar target kamera. Geser latar untuk orbit. Cubit atau gunakan roda mouse untuk zoom. Di HP, tombol pertama dan terakhir di toolbar membuka hierarki dan Inspector.
3. Pilih objek di tampilan 3D atau hierarki. Gunakan Q untuk memilih, W untuk menggeser, E untuk memutar, R untuk skala, dan F untuk fokus. Magnet menempelkan gerak ke grid. Ctrl+D menduplikasi, Delete menghapus, Ctrl+Z dan Ctrl+Y mengatur riwayat.
4. Atur warna, peran dan gerakan di Inspector. Satu objek pemain aktif diperbolehkan. Collider dan benda jatuh memakai kotak sejajar sumbu dunia. Peran koleksi, bahaya, dan tujuan dipicu sentuhan. Pilih ikon dunia untuk mengubah gravitasi, kecepatan, daya lompat, nama level dan langit.
5. Di panel Animasi, tekan Pose pada waktu awal, geser timeline lalu ubah posisi, rotasi atau skala. Setelah pose pertama, perubahan transformasi membuat atau memperbarui pose. Trek berulang selama 5 detik pada 24 fps. Gunakan peran Dekorasi untuk animasi visual. Simulasi mengambil alih transformasi pemain dan benda jatuh. Collider tidak mengikuti pergerakan visual.
6. Simpan untuk mengunduh file .lyra. File .rimba versi sebelumnya juga bisa dibuka. Simpanan otomatis terakhir berada di perangkat. Gunakan Build untuk mengekspor HTML yang bisa dimainkan secara offline di browser modern dengan WebGL 2. Game memuat level serta runtime dan tidak menyertakan kode sesi MCP.

## MCP dan log

Tekan MCP lalu Buat kode. Gunakan transport Streamable HTTP dengan URL https://lyra-engine.vercel.app/mcp dan header Authorization yang berisi Bearer, spasi lalu kode tersebut. Tekan Uji MCP. Salin kode ke klien tepercaya saja. Kode yang sama membuka log dan salinan proyek yang dibagikan. Jangan masukkan kode ke repositori.

- list_prefabs menampilkan jenis aset, peran dan efek.
- get_scene membaca salinan terakhir setelah pemilik menekan Bagikan scene.
- propose_object dan propose_scene mengirim satu usulan untuk ditinjau di panel MCP. Pilih Terapkan atau Tolak. Perubahan yang diterapkan dapat diurungkan.
- read_log menampilkan hingga 30 aktivitas terbaru. Entri berisi nama operasi, waktu, durasi dan status tanpa parameter atau kode sesi.

Kode dibuat oleh server dan disimpan lokal di perangkat hingga dicabut atau kedaluwarsa. Masa berlaku maksimal 24 jam. Cache Vercel untuk salinan, usulan dan riwayat bertahan maksimal satu jam sejak penulisan terakhir. Catatan bersifat sementara, dapat terhapus lebih dini atau tertimpa oleh operasi serentak. Gunakan Cabut untuk membatalkan akses. Satu permintaan maksimal 128 KiB.

## Instalasi dan batas versi

APK uji ditandatangani dengan kunci debug. Gunakan Android 8 atau lebih baru dan Android System WebView terkini. Di Windows 10/11 x64, ekstrak seluruh ZIP lalu buka LyraEngine.exe di samping WebView2Loader.dll. WebView2 Runtime diperlukan. EXE belum memiliki sertifikat penerbit.

Versi ini ditujukan untuk game platform satu pemain dengan maksimal 250 objek dan 14 aset bawaan. Belum ada impor proyek Unity, scripting bebas, rotasi collider, multiplayer atau ekspor APK game langsung. File APK dan EXE berisi editor.

## Build

Pasang Rust stable, Node.js 22 atau lebih baru, lalu jalankan perintah berikut di root proyek.

```sh
rustup target add wasm32-unknown-unknown
npm ci
npm run build
npm test
```

Salin target/wasm32-unknown-unknown/release/lyra_core.wasm ke web/kernel.wasm setelah mengubah Rust. Build Vercel menjalankan npm run build:web memakai salinan tersebut. Jika memakai domain sendiri, perbarui domain di api/mcp.mjs, ui/network.js dan ui/index.html. Uji antarmuka dengan Python Playwright dan Chromium lewat python3 tests/browser.py.

Windows memakai cargo build --release --locked --manifest-path windows/Cargo.toml dengan MSVC. Android memakai Linux, JDK 21, SDK 35 dan Build Tools 35.0.0. Jalankan bash tools/android.sh setelah mengatur ANDROID_HOME. Simpan kunci debug di luar Git. Lisensi komponen antarmuka disertakan di HTML hasil build.

## Build di GitHub

Workflow GitHub Actions menguji kode, mengompilasi Rust, lalu membuat paket Android dan Windows. Tag versi seperti v0.1.0 menerbitkan APK, ZIP Windows dan checksum ke GitHub Releases. Untuk build uji manual pilih Actions → Lyra Engine → Run workflow. Setiap runner Android membuat kunci debug baru. Simpan file proyek sebelum mengganti APK bila kunci berbeda.
