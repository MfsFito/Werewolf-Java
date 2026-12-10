# Matriks Lengkap UI States & Failure Handling - Werewolf: Hollow Night

Dokumen ini melengkapi desain Game UI V2 dengan spesifikasi seluruh **state permainan** dan **failure handling** pada sisi client (`javax.swing`) maupun server otoritatif (`Host GameEngine`).

## Artefak FigCraft & Export PNG

- **File Native FigCraft:** `docs/wireframe-v2/werewolf-states-and-failures.figcraft`
- **Overview Seluruh Board:** `docs/wireframe-v2/states-exports/00-overview-states-failures.png`
- **Board S1 (Auth & Lobby Edge States):** `docs/wireframe-v2/states-exports/01-state-auth-and-lobby-edge.png`
- **Board S2 (Semua State Fase Malam):** `docs/wireframe-v2/states-exports/02-state-night-role-variants.png`
- **Board S3 (Siklus 4-Tahap Siang & Voting):** `docs/wireframe-v2/states-exports/03-state-day-voting-lifecycle.png`
- **Board S4 (Mode Arwah & 3 Varian End-Game):** `docs/wireframe-v2/states-exports/04-state-ghost-and-endgame-variants.png`
- **Board S5 (Failure Jaringan, Room & Database):** `docs/wireframe-v2/states-exports/05-failure-network-and-db.png`
- **Board S6 (Toast Validasi Server, Pemain DC & State Machine):** `docs/wireframe-v2/states-exports/06-failure-in-game-and-statemachine.png`

---

## 1. Matriks State UI Permainan (`CardLayout` & `ThemeUtil`)

| Fase / State | Tema Visual | Kondisi UI Utama | Akses Chat |
| :--- | :--- | :--- | :--- |
| `AUTH_LOGIN` / `AUTH_REGISTER` | Midnight Gate | Form Masuk/Daftar, validasi inline border merah, tombol disable saat `AUTH_LOADING` (Worker Thread) | Tidak ada |
| `LOBBY_MIN_NOT_MET` | Balai Desa Gelap | Host melihat slot wajib (`< 6`), tombol `Mulai` nonaktif, tombol `+ Tambah Bot` aktif | `Obrolan Lobby`, `Kronik` |
| `LOBBY_CLIENT_WAITING` | Balai Desa Gelap | Kontrol Host disembunyikan; Client hanya memiliki tombol `Siap / Batalkan Siap` & indikator ping LAN | `Obrolan Lobby`, `Kronik` |
| `NIGHT_ACTION_ACTIVE` | Malam Gothic | `ActionCardPanel` menampilkan grid target valid sesuai peran (Werewolf, Seer, Guardian, Framer/Penyesat, Hunter) | `Serigala` (khusus WW), `Kronik` |
| `NIGHT_ACTION_LOCKED` | Malam Gothic | Khusus Guardian (klik 1 langsung tersegel) & larangan target malam sebelumnya (`Semalam [X]`) | Sama seperti fase malam |
| `NIGHT_IDLE_VILLAGER` | Malam Gothic | Tidak ada grid target; tampilan pondok tenang menunggu timer fajar | `Kronik` (read-only) |
| `NIGHT_RESOLVING (00:00)` | Transisi Fajar | Seluruh target dikunci saat timer 00:00 untuk mencegah pengiriman aksi terlambat | Terkunci sementara |
| `DAWN_RESOLUTION` | Modal Fajar | `DawnResolutionDialog` menampilkan korban malam, reveal peran, efek berantai Hunter, dan bisikan privat Seer | Read-only di belakang modal |
| `DAY_DISCUSSION` | Fajar Desa Hangat | Diskusi terbuka tanpa tombol voting; menampilkan hasil fajar terbaru | `Diskusi` (hidup bisa kirim, gugur baca saja), `Kronik` |
| `DAY_VOTING_SELECT_1` | Fajar Desa Hangat | Klik 1 menyorot kandidat dengan border emas (`Pilihan Sementara 1/2`), tombol `Kunci Suara` aktif | `Diskusi` DITUTUP |
| `DAY_VOTING_LOCKED_2` | Fajar Desa Hangat | Klik 2 (target sama = kunci; target lain = ganti & kunci); kartu target nonaktif, timer tetap berjalan penuh | `Diskusi` DITUTUP |
| `DAY_VOTING_TALLY` | Fajar Desa Hangat | Menampilkan total suara per kandidat (identitas pemilih rahasia); Varian Eksekusi vs Seri / Gagal Kuorum | `Kronik` |
| `PLAYER_ELIMINATED_GHOST` | Misty Violet | Aksi malam & voting nonaktif permanen; tab `Diskusi` read-only; kanal `Arwah (Ghost Chat)` aktif sepanjang match | `Arwah` (aktif), `Diskusi` (baca saja), `Kronik` |
| `FINISHED (HERO_WIN / VILLAIN_WIN / DRAW)` | Victory Crest | `RoleRevealResultDialog` dengan 3 varian crest (Hijau / Merah / Amber-Abu) & kartu pengungkapan seluruh peran | `Kronik` & Lobby ulang |

---

## 2. Matriks Failure Handling (Zero Crash & Zero `JOptionPane` Bawaan OS)

Seluruh kegagalan dibagi menjadi **3 tingkat umpan balik** agar tetap terasa seperti game:

### A. Inline Field Error (Pra-Submit / Form)
- **Kasus:** Username/password salah, username sudah terdaftar, format IP LAN tidak valid, input kosong.
- **UI Swing:** Highlight border merah pada `RoundedTextField` + `JLabel` pesan kesalahan di dalam panel tanpa popup mengganggu.

### B. Non-Blocking `GameToastBanner` (Di atas `StagePanel` via `JLayeredPane`, auto-tutup 3 detik)
Digunakan untuk seluruh respon `v1|ERROR|<pesan>` dari Server Host agar tidak memblokir timer hitung mundur:
1. **Guardian Repeat Target:** Menolak perlindungan terhadap target yang sama pada 2 malam berturut-turut.
2. **Day Voting Interaksi ke-3:** Menolak perubahan suara setelah terkunci pada interaksi ke-2.
3. **Stale Phase ID / Aksi Terlambat:** Menolak paket aksi malam/voting yang tiba setelah fase berganti di server.
4. **Chat Channel Unauthorized:** Menolak pengiriman pesan ke `Werewolf Chat` oleh non-WW, `Public Chat` saat voting/malam/sudah mati, atau `Ghost Chat` oleh pemain hidup.

### C. Modal Recovery `JDialog` (Kegagalan Kritis Jaringan & Database)
Menggunakan `GameDialog extends JDialog` (`setUndecorated(true)` + `GlassPane` gelap di `GameFrame`):
1. **`DISCONNECTED_FROM_HOST` (Koneksi Putus di Tengah Match):** Menampilkan penyebab putus koneksi, kebijakan awal MVP (pemain terputus dianggap gugur agar match tidak hang), serta tombol `Coba Hubungkan Ulang` (jika kebijakan grace period diaktifkan tim) atau `Kembali ke Menu Utama`.
2. **`JOIN_ROOM_FAILED` (Timeout / Room Penuh / Match Sudah Berjalan):** Memisahkan pesan spesifik dari socket timeout 5 detik atau penolakan server, disertai tombol `Ubah IP / Port` dan `Coba Gabung Lagi`.
3. **`HOST_PORT_IN_USE` (`BindException`):** Memberi saran port alternatif (`Pakai Port 5556 & Buka Room`) dalam 1 klik.
4. **`DATABASE_UNAVAILABLE` (`SQLException`):** Menjamin transaksi JDBC aman dengan `rollback`, tidak menyebabkan crash di akhir match (hasil tetap tampil di `RoleRevealResultDialog`), dan menyediakan tombol `Coba Hubungkan / Simpan Ulang`.

### D. Edge Case Pemain Lain DC (`PLAYER_DISCONNECTED_IN_MATCH`)
- Saat `ClientHandler` mendeteksi socket pemain lain terputus, `GameEngine` (dalam blok `synchronized`) menandai pemain tersebut `ELIMINATED`, mengungkap perannya di sidebar (`Terputus - Gugur [Role]`) serta `Kronik Desa`, lalu langsung memeriksa ulang kondisi kemenangan agar permainan tetap deterministik dan tidak pernah macet menunggu pemain yang terputus.
