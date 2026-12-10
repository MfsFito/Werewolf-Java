# Panduan Desain Game UI & Arsitektur `javax.swing` - Werewolf: Hollow Night (V2)

Dokumen ini merangkum hasil adopsi desain referensi atmosferik ke dalam **Game UI Desktop** (bukan gaya sistem informasi/CRUD) sekaligus pemetaan lengkap hierarki **3 lapis `javax.swing`** (Top-Level, Intermediate, Atomic), desain **6 `JDialog` modal**, dan strategi skalabilitas untuk **pemain lebih banyak (6 hingga 24 pemain)**.

> Catatan Tim: Daftar role yang tampil pada mockup mengikuti draft Use Case Diagram & PRD MVP dan tetap modular hingga keputusan final tim. Role pemain hidup lainnya selalu disembunyikan (`Peran Tersembunyi`) untuk menjaga kerahasiaan permainan sesuai `PRD.md` dan `ARCHITECTURE.md`.

## Artefak FigCraft & Export PNG

- **File Native FigCraft:** `docs/wireframe-v2/werewolf-swing-adopted-v2.figcraft`
- **Overview Seluruh Board:** `docs/wireframe-v2/exports/00-overview-game-ui.png`
- **Board 01 (Fase Malam - 16 Pemain):** `docs/wireframe-v2/exports/01-game-night-16p.png`
- **Board 02 (Fase Siang & Voting - Tema Fajar):** `docs/wireframe-v2/exports/02-game-day-voting-16p.png`
- **Board 03 (Lobby Balai Desa - 16 Slot):** `docs/wireframe-v2/exports/03-game-lobby-scalable.png`
- **Board 04 (3 JDialog In-Game):** `docs/wireframe-v2/exports/04-jdialog-game-ingame.png`
- **Board 05 (3 JDialog Meta Game):** `docs/wireframe-v2/exports/05-jdialog-game-meta.png`
- **Board 06 (Blueprint 3 Lapis javax.swing):** `docs/wireframe-v2/exports/06-swing-3layer-architecture.png`

---

## 1. Mengapa Tidak Terasa Seperti "Sistem Informasi"

1. **Atmosfer Dunia Permainan (Bukan Form Abu-Abu/Putih Polos):**
   - **Fase Malam:** Gradien langit malam Midnight Navy (`#0D1734 -> #182952`), bulan purnama, kabut, siluet hutan pinus & rumah desa berlampu hangat, serta emblem peran bercahaya ungu/merah.
   - **Fase Siang / Voting:** Alih-alih layar putih polos seperti aplikasi admin, fase siang memakai palet **Fajar Desa Hangat** (gradien langit fajar amber-keemasan, panel kayu gelap hangat `#251C16`, border tembaga-emas `#C69246`, teks krem hangat `#FEF3C7`).
2. **Tipografi Naratif:** Judul fase, peran, dan modal memakai font serif (`Merriweather` / `Georgia` di Java Swing), teks percakapan & nama memakai sans-serif bersih (`Inter` / `SansSerif`), dan monospace hanya dipakai untuk angka jam hitung mundur & skor.
3. **Bahasa In-World:** Menggunakan istilah permainan (*Kronik Desa*, *Sidang Desa*, *Segel Pilihan*, *Papan Kehormatan*, *Gerbang Desa*) dan menyembunyikan detail teknis jaringan/database dari layar pemain.
4. **Potret Karakter Berwarna & Nomor Kursi (`#01..#24`):** Setiap pemain punya cincin warna potret unik dan nomor kursi agar cepat dikenali secara visual tanpa perlu kolom search bergaya tabel admin.

---

## 2. Pemetaan 3 Lapis Komponen `javax.swing`

### Lapis 1: Top-Level Containers (Window OS)

| Class (`src/view/`) | Superclass Swing | Fungsi & Modality |
| :--- | :--- | :--- |
| `LoginFrame` | `JFrame` | Gerbang masuk & daftar akun pemain |
| `LobbyFrame` | `JFrame` | Balai Desa pra-match (Host & Client LAN, 6-24 slot) |
| `GameFrame` | `JFrame` | Jendela permainan utama 3-kolom (Malam & Siang) |
| `DawnResolutionDialog` | `JDialog` (`modal=true`) | Pengumuman fajar dramatis: korban malam, reveal peran, dan bisikan privat (misal Seer) |
| `ConfirmActionDialog` | `JDialog` (`modal=true`) | Konfirmasi segel keputusan untuk aksi yang langsung terkunci (Guardian / Kunci Voting Siang) |
| `FullGameLogDialog` | `JDialog` (`modal=true`) | *Kronik Desa*: timeline kejadian malam & sidang dengan filter ronde (read-only dari Server) |
| `RoleRevealResultDialog` | `JDialog` (`modal=true`) | Layar kemenangan (*Victory Crest*) dengan kartu pengungkapan peran seluruh pemain |
| `StatsLeaderboardDialog` | `JDialog` (`modal=true`) | *Catatan & Papan Kehormatan*: ringkasan Menang/Kalah/Seri + peringkat pemain |
| `CreateJoinRoomDialog` | `JDialog` (`modal=true`) | *Gerbang Desa (LAN)*: buat room (pilih kapasitas 8/12/16/20 pemain) atau gabung via IP:Port |

### Lapis 2: Intermediate Containers (Layout, Layering & Scroll)

- **`JPanel` (`BorderLayout`):** Rangka utama 3 kolom pada `GameFrame` (`WEST`: Roster + Status, `CENTER`: Stage Panggung + Action Card, `EAST`: Chat Desa + Ringkasan).
- **`StagePanel extends JPanel` (Custom `paintComponent` + `CardLayout`):** Menggambar gradien langit & ilustrasi desa, sekaligus mengganti isi kartu tengah secara polimorfik sesuai fase (`NIGHT`, `DAY_DISCUSSION`, `DAY_VOTING`) dan role.
- **`JScrollPane` (Custom `BasicScrollBarUI` tipis):** Wajib membungkus daftar pemain di sidebar kiri, grid target saat pemain > 10, daftar pesan chat, dan isi `Kronik Desa`.
- **`JTabbedPane`:** Memisahkan kanal chat (`Serigala`, `Diskusi`, `Arwah`, `Kronik`) dengan penegakan akses tetap di server.
- **`JPanel` (`GridLayout(0, 5, 10, 10)` & `BoxLayout.Y_AXIS`):** Mengatur kartu target agar membungkus rapi ke baris berikutnya tanpa tumpang tindih.
- **GlassPane (`JComponent` semi-transparan gelap):** Dipasang pada `GameFrame.setGlassPane(...)` saat `JDialog` muncul agar fokus visual langsung tertuju ke modal seperti game modern.

### Lapis 3: Atomic Components (Kontrol & Tampilan)

- **`JLabel`:** Judul fase, potret avatar (`ImageIcon`), nomor kursi `#01..#24`, teks narasi, dan jam hitung mundur.
- **`JButton` & `JToggleButton`:** Tombol aksi dramatis (`Pilih Korban`, `Kunci Suara`, `Mulai Malam Pertama`), kartu target yang bisa dipilih, serta toggle `Hidup` / `Gugur`.
- **`JProgressBar`:** Indikator sisa waktu fase di kartu `Status Game` (diperbarui per detik oleh `javax.swing.Timer` di EDT).
- **`JTextField` & `JPasswordField`:** Input pesan chat, nama room, IP:Port, dan form login/register.

---

## 3. Strategi Optimalisasi untuk Pemain Lebih Banyak (6 - 24 Pemain)

Terinspirasi dari **Town of Salem 2** dan **Wolvesville** (15-16 pemain per match):

1. **Sidebar Kiri Tetap Lebar (246 px) dengan Toggle `Hidup` / `Gugur`:**
   - Memisahkan pemain hidup dan yang sudah gugur (*Graveyard*) sehingga pemain tidak perlu menggulir melewati daftar orang mati saat diskusi atau voting.
   - Menggunakan baris potret kompak (tinggi 46 px untuk 12-16 pemain, bisa diperkecil ke 38 px untuk 20-24 pemain) di dalam `JScrollPane` dengan scrollbar tipis berwarna aksen.
2. **Grid Target Tengah dengan Pagination (`< Hal 1 / 2 >`) atau Scroll Vertikal:**
   - **6 - 10 pemain:** `GridLayout(0, 5, 10, 10)` langsung muat dalam 1-2 baris tanpa gulir.
   - **12 - 16 pemain:** 10 kartu per halaman (`5 kolom x 2 baris`) dengan navigasi halaman `< Hal 1 / 2 >` atau `JScrollPane`, serta otomatis menyaring hanya target valid (pemain hidup dan non-rekan jika Werewolf).
   - **18 - 24 pemain:** Beralih ke `GridLayout(0, 6, 8, 8)` (12 kartu per halaman) dengan penekanan nomor kursi `#01..#24` dan dukungan shortcut keyboard angka kursi.
3. **Modal `JDialog` Anti-Overflow:**
   - `RoleRevealResultDialog` memakai grid 2-kolom berhalaman (`< Hal 1 / 2 >`) atau `JScrollPane`, bukan daftar panjang yang memotong layar 1366x768.

---

## 4. Trik Praktis Styling `javax.swing` agar Tampil Seperti Game

1. **Custom `RoundedPanel extends JPanel`:** Override `paintComponent(Graphics g)` menggunakan `Graphics2D`, `RenderingHints.KEY_ANTIALIASING`, `fillRoundRect`, dan `drawRoundRect` agar semua card, pill, dan `JDialog` memiliki sudut membulat rapi dan transparansi terkontrol.
2. **Custom `JDialog` Tanpa Title Bar Kaku OS:** Gunakan `setUndecorated(true)` + `setBackground(new Color(0, 0, 0, 0))` + isi dengan `RoundedPanel` berborder emas/merah/ungu, lalu aktifkan `GlassPane` gelap (`new Color(5, 7, 14, 175)`) di `GameFrame` sebelum `dialog.setVisible(true)`.
3. **Transisi Tema Terpusat di `ThemeUtil`:** Cukup sediakan dua set palet warna (`NIGHT_PALETTE` dan `DAWN_PALETTE`) lalu panggil `SwingUtilities.invokeLater(() -> gameFrame.applyTheme(phase))` saat menerima pesan `PHASE_CHANGED` dari Server Host.
