# NostalgiaTube v0.9

Klien YouTube untuk Android lama (minSdk 19 / KitKat, juga Nougat dst.), memakai YouTube Data API v3 (API key).
Tanpa dependensi pihak ketiga, UI native (Java + View framework).

Tampilan (Pengaturan > Tampilan):
- Modern: kartu + chip kategori, mirip YouTube sekarang.
- Nostalgia 2008 desktop: grid, tab biru, tautan biru bergaris bawah (hanya tablet & Android TV).
- Nostalgia 2010 mobile: latar gelap, daftar thumbnail di kiri.

## Build (tanpa PC): GitHub Actions
1. Upload folder ini ke repo GitHub (mis. dari Codespaces: `git add . && git commit -m v0.1 && git push`).
2. Tab Actions > "Build APK" > Run workflow (otomatis jalan juga saat push).
3. Setelah hijau, buka run-nya > Artifacts > unduh NostalgiaTube-v0.1-debug-apk > ekstrak > pasang APK.

## API key
console.cloud.google.com > buat project > aktifkan "YouTube Data API v3" > Credentials > Create API key.
Isi di Pengaturan aplikasi. Kuota gratis 10.000 unit/hari: daftar populer = 1 unit, pencarian = ~101 unit.

## Perubahan v0.9
- Laporan error: bila aplikasi berhenti mendadak, saat dibuka lagi tampil jendela berisi jejak error (bisa difoto/dibagikan).
- Kualitas video: Otomatis, 144p, 240p, 360p, 480p, 720p; berlaku untuk pemutar embed (upaya sebisanya, YouTube bisa mengabaikan) dan halaman web.
- Opsi "info diagnosa pemutar": menampilkan status PLAY/PAUSE/BUFFER, kualitas aktual, dan versi WebView di pojok video.
- Layar dijaga tetap menyala saat menonton.

## Perubahan v0.8
- Pemutar embed (ringan) kini default dan diperbaiki: origin/Referer memakai identitas aplikasi (https://<package>), bukan www.youtube.com (penyebab error 152-4), dengan referrer policy strict-origin-when-cross-origin.
- Seekbar buatan sendiri juga bekerja pada mode embed (lewat objek YT.Player). Jika embed ditolak atau tidak merespons 12 detik, otomatis pindah ke halaman web YouTube.

## Perubahan v0.7
- Pemutaran lebih ringan: elemen lain di halaman YouTube disembunyikan dengan display:none, pemutaran otomatis hanya sekali (tidak lagi memaksa play berulang), pemeriksaan tiap 1 detik.
- Opsi "Paksa H.264" (default aktif) agar YouTube memilih video yang didekode perangkat keras; opsi batas kualitas video (360p/480p/720p).

## Perubahan v0.6
- Sumber data: API key resmi, atau tanpa API key seperti NewPipe (memakai endpoint internal YouTube, eksperimental, tanpa komentar).
- Daftar video dimuat terus saat digulir (semua tema, API resmi maupun tanpa API key).
- Seekbar juga di tema modern. Pengaturan kualitas gambar (120x90 sampai HD).
- Tema 2008: beranda ala 2009 (Videos Being Watched Now, Featured Videos berupa carousel dengan panah dan bilah geser, Most Popular per kategori), halaman tonton dengan kategori/tag/URL/stat, halaman kanal bergaya biru (juga ada untuk tema lain).

## Perubahan v0.5
- Pemutar web sekarang diisolasi: hanya elemen video yang ditampilkan dan dipaksa memenuhi bingkai video di UI (tidak ada lagi halaman YouTube di sampingnya).
- Seekbar buatan sendiri (putar/jeda, geser, jam, volume, layar penuh) untuk tema 2008 dan 2010; mengendalikan <video> lewat JavaScript.
- Tema 2008: header sesuai referensi (logo kiri, tab di kanan, bar abu-abu berisi pencarian + Upload), area bawah video dirapikan (Rate/Views, Share/Favorite/Playlists/Flag, tautan share, tab Commentary/Statistics), kolom kanan dengan segitiga More From / Related Videos.

## Perubahan v0.4
- Pemutaran tetap di dalam aplikasi: pemutar utama sekarang situs mobile YouTube yang dipangkas hanya menampilkan pemutarnya di bingkai video (embed resmi bisa dipilih di Settings). Tidak lagi membuka peramban.
- Tema 2010 diubah mengikuti referensi: abu-abu hitam, header mengkilap dengan patahan tegas, logo You/Tube kondensed, ikon kamera film, baris daftar, bar aksi 5 ikon, tab Info/Related/Comments dengan font mirip Droid Sans (Open Sans) dan ukuran skala 320dp.
- Tema 2008 memakai font Arial-like (Liberation Sans). Modern: navigasi bawah dirapikan (Anda membuka Settings), pencarian dengan riwayat.
- Font: Open Sans dan Liberation (lisensi SIL OFL) disertakan di assets/fonts.

## Perubahan v0.3
- Pemutar: memakai IFrame Player API; bila YouTube menolak embed (error 150/152/153) atau tidak merespons 12 detik, otomatis pindah ke mode web (m.youtube.com). Tombol "Putar di mode web" tetap ada.
- 2008: beranda "Featured Videos" (daftar + deskripsi + info kanan, kolom kanan My Videos / What's New); halaman tonton dengan Rate/Views, Share/Favorite/Add to Playlists/Flag, kotak From/Joined/Videos, About This Video, Embed.
- 2010: header berbingkai biru dengan pemisah, baris daftar dengan durasi polos dan "New" merah, hasil cari "Results for", halaman tonton dengan tab Info/Related/Comments.

## Perubahan v0.2
- Perbaikan error pemutar 152: video yang tidak boleh di-embed terdeteksi (status.embeddable) dan ada tombol "Putar di mode web" (m.youtube.com).
- Modern: beranda dengan avatar kanal, menu bagikan (titik tiga), navigasi bawah; halaman tonton dengan baris suka/bagikan, kartu komentar.
- 2008: header logo + tautan + pencarian, tab, panel "Most Viewed", halaman tonton dengan Rate/Views, Share/Favorite/Playlists/Flag, komentar, kotak URL/Embed.
- 2010: tombol kamera + cari, bar feed "Most Popular", halaman tonton dengan bar aksi.

## Catatan
- Pemutaran lewat WebView (embed resmi), cadangan lewat m.youtube.com.
- Di KitKat tanpa pembaruan WebView pemutar bisa gagal; gunakan tombol "Buka di aplikasi / peramban lain".
- Video terkait = pencarian berdasarkan judul (fitur relatedToVideoId sudah dihapus Google).
- Belum ada: login/langganan, komentar, halaman berikutnya (hanya 25-30 video per muat).
