# Werewolf: Hollow Night
## Product Requirements Document

**Status:** Draft spesifikasi MVP  
**Dokumen terkait:** `ARCHITECTURE.md`, `ALGORITHMS.md`

---

## 1. Ringkasan Produk

Werewolf: Hollow Night adalah game social deduction desktop berbasis Java. Pemain bergabung ke sebuah room melalui jaringan LAN, menerima role secara privat, lalu bermain dalam siklus malam dan siang untuk menemukan atau mengalahkan faksi lawan.

Host menjadi otoritas utama permainan. Host menjalankan game engine dan server room. Pemain lain terhubung sebagai client. Bot sederhana boleh ditambahkan Host untuk mengisi slot kosong, tetapi bot bukan aktor wajib dan bukan fokus MVP.

## 2. Tujuan MVP

1. Menyediakan permainan Werewolf multiplayer melalui LAN.
2. Menyediakan pengelolaan room oleh Host.
3. Menjalankan enam role MVP dengan aturan yang konsisten.
4. Menyediakan chat dengan pembatasan akses berdasarkan status dan role.
5. Menyediakan voting malam Werewolf dan voting eliminasi siang.
6. Menyediakan akun pemain, statistik, riwayat match, dan leaderboard sederhana.
7. Menjamin seluruh hasil permainan diputuskan oleh Host, bukan client.

## 3. Batasan dan Ruang Lingkup

### 3.1 Termasuk MVP

- Aplikasi desktop Java dengan UI Swing.
- Mode multiplayer LAN dengan arsitektur Host-authoritative.
- Host membuat dan mengelola room.
- Client bergabung ke room Host.
- Enam role: Villager, Seer, Guardian, Hunter, Werewolf, Penyesat.
- Dua faksi: Hero dan Villain.
- Siklus Night, Dawn, Day Discussion, Day Voting, dan pemeriksaan kondisi permainan.
- Public Chat, Werewolf Chat, dan Ghost Chat.
- Voting rahasia dengan aturan perubahan dan penguncian suara.
- Timer fase yang dikendalikan Host.
- Eliminasi, reveal role, efek Hunter, dan kondisi kemenangan.
- Bot sederhana opsional sebagai pengisi slot yang ditambahkan Host.
- Register, login, logout, statistik, riwayat match, dan leaderboard read-only.

### 3.2 Tidak termasuk MVP

- Role Neutral.
- Sniper atau role tambahan lain.
- Integrasi AI/API eksternal untuk perilaku bot.
- Matchmaking internet publik.
- Reset password dan verifikasi email.
- Fitur admin terpisah dari Host.
- Sistem ranking kompetitif kompleks.
- Kustomisasi durasi fase melalui UI Host; durasi awal berupa konstanta konfigurasi aplikasi.

## 4. Aktor

### 4.1 Player
Pengguna yang mendaftar/login, bergabung ke room, menerima role, menggunakan kemampuan, berdiskusi, dan memberikan suara.

### 4.2 Host
Player yang membuat dan mengelola room serta menjalankan server authoritative. Host juga dapat ikut bermain jika desain implementasi room mengizinkan.

### 4.3 Bot Filler (opsional)
Pemain otomatis sederhana yang hanya ditambahkan Host untuk mengisi slot kosong. Bot bukan aktor utama pada Use Case diagram dan tidak menggunakan API AI.

## 5. Parameter Permainan

- Jumlah pemain yang direncanakan: 6–12 pemain.
- Faksi MVP: Hero dan Villain.
- Role MVP: 6 role.
- Durasi fase: dikendalikan Host melalui timer server.
- Voting Werewolf: satu suara per Werewolf.
- Voting siang: satu suara aktif per pemain hidup, dengan mekanisme satu kali perubahan/penguncian.
- Jika terjadi disconnect, rancangan awal menganggap pemain tersebut tereliminasi. Detail reconnect masih perlu diputuskan.

## 6. Faksi dan Kondisi Kemenangan

### 6.1 Hero
Hero menang jika seluruh pemain dengan role Werewolf telah tereliminasi. Penyesat yang masih hidup tidak mencegah kemenangan Hero.

### 6.2 Villain
Villain menang jika jumlah anggota Villain yang masih hidup (Werewolf + Penyesat) sama dengan atau lebih besar daripada jumlah anggota Hero yang masih hidup.

### 6.3 Draw
Permainan berakhir draw jika tiga putaran penuh berturut-turut (satu putaran = Night dan Day) berlalu tanpa ada pemain yang tereliminasi. Draw tidak menambah kemenangan untuk faksi mana pun.

### 6.4 Waktu pemeriksaan
Kondisi kemenangan diperiksa setelah seluruh efek kematian dan reaksi berantai pada suatu resolusi selesai, bukan di tengah proses eliminasi. Prioritas jika kondisi Hero dan Villain sama-sama tampak terpenuhi pada saat yang sama masih perlu dikonfirmasi; rancangan awal memeriksa kemenangan Hero terlebih dahulu.

## 7. Role MVP

### 7.1 Villager
- Faksi: Hero.
- Tidak memiliki aksi malam.
- Berpartisipasi dalam diskusi dan voting siang.

### 7.2 Seer
- Faksi: Hero.
- Memilih satu pemain hidup selain dirinya untuk diinvestigasi setiap malam.
- Boleh memilih target yang sama pada malam berturut-turut.
- Hasil hanya `WEREWOLF` atau `NOT_WEREWOLF`; tidak mengungkap role persis.
- Penyesat sendiri terbaca `NOT_WEREWOLF`.
- Jika target ditandai Penyesat pada malam yang sama, hasil investigasi terhadap target tersebut adalah `WEREWOLF`.
- Hasil investigasi dikirim privat kepada Seer.
- Aksi investigasi yang valid tetap diproses walaupun Seer ikut tereliminasi pada malam yang sama.

### 7.3 Guardian
- Faksi: Hero.
- Memilih satu pemain hidup untuk dilindungi setiap malam.
- Boleh melindungi dirinya sendiri.
- Pilihan pertama langsung terkunci; tidak dapat diubah pada malam yang sama.
- Tidak boleh memilih target yang sama pada dua malam berturut-turut.
- Perlindungan berlaku sepanjang resolusi malam.
- Perlindungan membatalkan seluruh serangan terhadap target selama perlindungan aktif, bukan hanya serangan pertama.
- Guardian tetap memberikan perlindungan jika Guardian sendiri ikut tereliminasi pada malam yang sama.
- Perlindungan berlaku terhadap semua jenis serangan yang terjadi selama masa aktif perlindungan.

### 7.4 Hunter
- Faksi: Hero.
- Memilih satu pemain lain yang masih hidup sebagai target setiap malam.
- Wajib memilih ulang setiap malam; target malam sebelumnya tidak otomatis menjadi target untuk malam berikutnya.
- Pilihan target malam tersebut tersimpan.
- Jika Hunter tereliminasi karena cakaran malam atau eksekusi voting siang sebelum ia sempat memilih lagi, target yang ditandai pada malam terakhir ikut menjadi sasaran efek Hunter.
- Jika target tersebut sudah tereliminasi sebelum efek Hunter diproses, efek gagal dan tidak ada target pengganti.
- Hunter tidak memilih target baru saat mati.
- Efek Hunter adalah efek eliminasi yang dapat dibatalkan oleh perlindungan Guardian jika perlindungan masih aktif pada saat serangan diproses.

### 7.5 Werewolf
- Faksi: Villain (anggota inti).
- Setiap Werewolf memberikan satu suara untuk menentukan target cakaran.
- Target hanya boleh dipilih dari luar kelompok Werewolf.
- Target dengan suara terbanyak menjadi target cakaran.
- Jika suara tertinggi seri, tidak ada korban.
- Jika tidak ada suara masuk, tidak ada korban.
- Pemain yang tidak memberikan suara dianggap abstain.
- Hasil voting Werewolf bersifat rahasia dan hanya boleh diketahui anggota Werewolf.
- Werewolf Chat hanya tersedia untuk role Werewolf.

### 7.6 Penyesat
- Faksi: Villain (support).
- Bukan Werewolf dan tidak mendapat akses Werewolf Chat.
- Memilih satu pemain hidup selain dirinya untuk ditandai setiap malam.
- Boleh memilih target yang sama pada malam berturut-turut.
- Tanda hanya berlaku untuk malam tersebut.
- Jika target yang ditandai diinvestigasi Seer pada malam yang sama, hasilnya `WEREWOLF`.
- Penyesat sendiri selalu terbaca `NOT_WEREWOLF`.
- Penyesat dihitung sebagai anggota Villain untuk kondisi parity kemenangan.
- Penyesat tidak menjadi target yang sah untuk voting cakaran Werewolf menurut rancangan awal sebelumnya; status ini perlu dikonfirmasi eksplisit karena aturan yang disampaikan adalah target di luar Werewolf.

## 8. Siklus dan Fase Permainan

### 8.1 Night
- Seluruh aksi role dilakukan pada fase malam.
- Werewolf dapat menggunakan Werewolf Chat dan melakukan voting cakaran.
- Guardian, Seer, Penyesat, dan Hunter mengirim aksi sesuai role.
- Semua aksi harus diterima dan divalidasi server.
- Tidak ada aksi pembunuhan atau investigasi role pada fase siang.

### 8.2 Dawn
- Server menyelesaikan aksi tertunda dan efek kematian.
- Hasil investigasi dikirim secara privat.
- Pengumuman kematian dan role reveal diberikan sesuai aturan.
- Kondisi kemenangan diperiksa setelah resolusi selesai.

### 8.3 Day Discussion
- Pemain hidup berdiskusi melalui Public Chat.
- Semua pemain, termasuk yang sudah mati, dapat membaca Public Chat.
- Hanya pemain hidup yang dapat menulis Public Chat.
- Tidak ada kemampuan pembunuhan atau investigasi role pada fase ini.

### 8.4 Day Voting
- Public Chat ditutup.
- Pemain hidup memberikan suara untuk menentukan eksekusi.
- Pemain mati tidak dapat memberikan suara.
- Timer voting berjalan sampai habis; voting tidak ditutup lebih awal.
- Setelah voting selesai, server menentukan apakah ada eksekusi.

## 9. Voting Siang

- Saat voting berlangsung, pemain hanya melihat status apakah masing-masing pemain sudah memilih; identitas pemilih tidak ditampilkan.
- Pilihan pertama mencatat target.
- Interaksi kedua:
  - klik target yang sama: mengunci suara;
  - klik target berbeda: mengganti target dan langsung mengunci suara.
- Setelah terkunci, suara tidak dapat diubah.
- Interaksi ketiga ditolak.
- Pemain yang tidak memberikan suara sampai timer habis dianggap abstain.
- Timer selalu berjalan penuh.
- Setelah voting selesai, tampilkan jumlah suara yang diterima setiap pemain, bukan siapa yang memilihnya.

### 9.1 Syarat eksekusi
1. Jumlah suara non-abstain minimal `ceil(livingPlayers / 2)`.
2. Target teratas harus memperoleh lebih dari setengah seluruh suara non-abstain.
3. Jika salah satu syarat gagal, tidak ada eksekusi.
4. Jika suara tertinggi seri, tidak ada eksekusi.

## 10. Chat

### Public Chat
- Dapat dibaca semua pemain, termasuk pemain mati.
- Hanya pemain hidup yang dapat mengirim pesan.
- Aktif pada Day Discussion.
- Ditutup pada Day Voting.

### Werewolf Chat
- Hanya role Werewolf yang dapat membaca dan mengirim pesan.
- Aktif pada Night.
- Penyesat tidak memiliki akses.
- Server tidak boleh mengirim pesan channel ini ke client yang tidak berhak.

### Ghost Chat
- Hanya pemain yang sudah tereliminasi yang dapat membaca dan mengirim pesan.
- Aktif sepanjang permainan.
- Pesan tidak dikirim kepada pemain hidup.

Semua aturan akses chat harus ditegakkan server-side, bukan hanya dengan menyembunyikan tab pada UI.

## 11. Informasi dan Eliminasi

- Ketika pemain tereliminasi, role lengkapnya diperlihatkan kepada semua pemain.
- Pemain mati tidak dapat menggunakan aksi role, memberikan voting, atau menulis Public Chat.
- Pemain mati dapat menggunakan Ghost Chat.
- Aksi malam yang sudah valid diterima server tetap diproses meskipun pemilik aksi tereliminasi pada resolusi malam yang sama, sesuai aturan role.

## 12. Akun dan Data

- Register, login, dan logout.
- Password harus disimpan dalam bentuk hash yang aman, bukan plaintext.
- Statistik dan riwayat match dikaitkan dengan akun.
- Leaderboard hanya menyediakan query/read.
- Mekanisme reset password dan verifikasi email tidak termasuk MVP.
- Lokasi database dan strategi penyimpanan multiplayer belum dikunci; keputusan implementasi harus dijelaskan dalam `ARCHITECTURE.md`.

## 13. Kebutuhan Non-Fungsional

- Host authoritative: hanya Host yang memutuskan state dan hasil permainan.
- Validasi seluruh aksi pada server.
- Informasi role dan channel privat tidak boleh bocor ke client yang tidak berhak.
- Perubahan state permainan harus deterministik.
- UI Swing tidak boleh memuat aturan inti permainan.
- Socket listener tidak boleh memperbarui Swing UI langsung; gunakan `SwingUtilities.invokeLater`.
- Timer menggunakan waktu server sebagai sumber kebenaran.
- Disconnect dan reconnect harus ditangani dengan aman; kebijakan final reconnect masih perlu ditentukan.
- Kode mengikuti prinsip OOP, SOLID secara proporsional, KISS, DRY, YAGNI, dan automated testing.

## 14. Hal yang Masih Perlu Dikonfirmasi

Jangan mengarang keputusan untuk poin berikut. Tandai sebagai open decision sampai pemilik proyek menetapkan:

1. Apakah Penyesat boleh menjadi target voting cakaran Werewolf? Frasa aturan saat ini adalah target di luar Werewolf, tetapi interpretasi sebelumnya mengecualikan seluruh faksi Villain.
2. Jika Seer memilih target yang masih hidup saat aksi dikirim, tetapi target mati sebelum investigasi diproses, apakah hasil tetap dihitung berdasarkan state awal malam atau investigasi dibatalkan?
3. Jika Hunter mati pada Day Voting, efek terhadap target yang ditandai terjadi pada siang hari. Apakah perlindungan Guardian dari malam sebelumnya dapat melindungi target tersebut? Perlindungan normalnya hanya aktif selama malam.
4. Jika Hunter tidak mengirim pilihan baru sebelum Night berakhir, bagaimana menangani kewajiban memilih ulang: tidak ada target untuk malam itu, atau aksi wajib mencegah resolusi selesai?
5. Jika syarat kemenangan Hero dan Villain terpenuhi bersamaan setelah efek berantai, faksi mana yang diprioritaskan?
6. Kebijakan reconnect setelah disconnect.
7. Apakah Host dapat ikut bermain dalam room yang ia host.
8. Database dan penyimpanan akun: lokal Host, database terpusat, atau pilihan lain.
9. Durasi pasti Night, Dawn, Discussion, dan Voting.
10. Detail pembagian role berdasarkan jumlah pemain.

## 15. Kriteria Penerimaan MVP

- Host dapat membuat room LAN dan client dapat bergabung.
- Role dibagikan privat dan tidak dapat dibaca client lain.
- Enam role MVP berjalan sesuai aturan.
- Werewolf voting menghasilkan target terbanyak; tie dan zero vote tidak menghasilkan korban.
- Guardian dapat melindungi diri dan target, tidak dapat mengubah pilihan pada malam yang sama, dan tidak boleh mengulang target pada dua malam berurutan.
- Seer menerima hasil privat sesuai efek Penyesat.
- Hunter menjalankan efek target yang ditandai saat Hunter tereliminasi.
- Voting siang memenuhi quorum dan concentration rule.
- Chat tidak bocor lintas channel.
- Kematian berantai diselesaikan sebelum pemeriksaan kemenangan.
- Kondisi Hero, Villain, dan Draw dapat diuji secara otomatis.
- Client tidak dapat memalsukan hasil atau mengubah state permainan.
