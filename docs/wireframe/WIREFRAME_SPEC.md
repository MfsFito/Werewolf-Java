# Spesifikasi Wireframe Layout - Werewolf: Hollow Night

Dokumen ini merangkum arsitektur wireframe desktop (1280x800 px, target Java Swing) yang di-generate melalui MCP server **FigCraft** berdasarkan Use Case Diagram (`image.png`), `docs/PRD.md`, dan `docs/ARCHITECTURE.md`.

> Catatan Tim: Daftar role dan aksi malam pada wireframe ini mengikuti draft Use Case Diagram dan PRD MVP. Komponen panel aksi dirancang modular (polimorfik terhadap `Role`) sehingga mudah disesuaikan apabila daftar role final berubah sesuai keputusan resmi tim.

## File Artefak

- **Sumber Native FigCraft:** `docs/wireframe/werewolf-hollow-night-wireframe.figcraft`
- **Overview Seluruh Layar:** `docs/wireframe/exports/00-overview-all-screens.png`
- **Export PNG Per Layar:** `docs/wireframe/exports/01-*.png` hingga `08-*.png`

## Referensi Desain dan Prinsip UX

Perancangan wireframe memadukan referensi tata letak game deduksi sosial desktop (pola 3-zona ala Town of Salem / Wolvesville: Top HUD + Player Roster Grid + Multi-Channel Chat Panel), praktik terbaik **Java Swing Compound Panel Strategy** (`BorderLayout` + `JSplitPane` + `GridLayout` + `JTabbedPane`), serta prinsip **Operate Mode** (skill `impeccable` dan `ui-ux-pro-max`):

1. **Hierarki dan Keterbacaan:** Satu keluarga font sans-serif (`Inter`) untuk elemen UI dan monospace (`Liberation Mono`) untuk timer server, alamat LAN `IP:Port`, angka statistik, dan `System Log`.
2. **Transisi Tema Otomatis (Malam vs Siang):**
   - **Fase Malam (`NIGHT`):** Tema gelap (`#0B1120` / `#1E293B`) untuk atmosfer malam dan fokus ke aksi peran rahasia serta Werewolf Chat.
   - **Fase Siang (`DAY_DISCUSSION`, `DAY_VOTING`) dan Utilitas:** Tema terang (`#F8FAFC` / `#FFFFFF`) dengan kontras teks tinggi (> 4.5:1) untuk diskusi, voting, dan pembacaan tabel.
3. **Pemisahan Otoritas dan Privasi Server-Side:**
   - Kontrol manajemen room (Tambah Bot, Kelola Room, Mulai Match) hanya tampil pada layar Host (`Screen 03`) dan disembunyikan pada layar Client (`Screen 04`).
   - Kartu peran pemain lain selalu menampilkan `ROLE: UNKNOWN` selama masih hidup, dan hanya terungkap (`REVEALED: <ROLE>`) saat tereliminasi atau saat game berakhir (`Screen 08`).
   - Tab channel chat (`Public Chat`, `Werewolf Chat`, `Ghost Chat`, `System Log`) menandai status aktif/terkunci secara eksplisit dan tetap ditegakkan di server (`ChatService`).

## Pemetaan Use Case Diagram ke 8 Layar Wireframe

| No | Layar Wireframe | Cakupan Use Case (`image.png`) | Komponen Swing Target (`src/view/`) |
| :--- | :--- | :--- | :--- |
| **01** | `01-auth-login-register.png` | `Login`, `Register (extends Login)` | `LoginFrame` (`JFrame`, `JTabbedPane`, `JTextField`, `JPasswordField`) |
| **02** | `02-main-menu-profile-stats.png` | `Lihat statistik (win, lose, draw)`, `Logout`, entry `Buat/Kelola Room` & `Gabung Room LAN` | `MainMenuFrame` / Profile Panel, KPI Cards, `JTable` Riwayat & Leaderboard |
| **03** | `03-lobby-host.png` | `Buat/Kelola Room`, `Tambah bot`, `Mulai pertandingan`, `Gunakan Chat` (`Public Chat`, `System Log`) | `LobbyFrame` (Host Mode: `BorderLayout`, `JSplitPane`, `GridLayout(3,4)`) |
| **04** | `04-lobby-client.png` | `Gabung Room LAN`, `Gunakan Chat` (`Public Chat`, `System Log`) | `LobbyFrame` (Client Mode: tombol Ready/Unready, indikator ping LAN) |
| **05** | `05-ingame-night-dark.png` | `Lakukan aksi malam`, 5 `Role/Aksi` (`Tandai pemain (framer)`, `Lindungi pemain (guardian)`, `Voting Cakaran (werewolf)`, `Investigasi pemain (seer)`, `Tandai target balasan (hunter)`), `Werewolf chat (ww only)`, `System Log (read-only)`, `Kelola Timer dan Transisi Fase` | `GameFrame` (Dark `ThemeUtil`), `PlayerCardPanel`, Panel Aksi Malam Polimorfik, `JTabbedPane` Chat |
| **06** | `06-ingame-day-discussion.png` | `Public chat`, `System Log (read-only)`, `Proses resolusi, eliminasi & cek menang` (Dawn Reveal), notifikasi privat Seer | `GameFrame` (Light `ThemeUtil`), Dawn Announcement Banner, Public Chat aktif, Private Notice & System Log |
| **07** | `07-ingame-day-voting-ghost.png` | `Voting eliminasi siang` (aturan 2-klik & kuorum), `Ghost chat (dead only)`, `Kelola Timer dan Transisi Fase` | `GameFrame` (`DAY_VOTING`), Badge status pemilih rahasia, Panel Kunci Suara, Inset state `ELIMINATED` + Ghost Chat |
| **08** | `08-match-result-reveal.png` | `Proses resolusi, eliminasi & cek menang` (Hero Win / Villain Win / Draw), update `Lihat statistik (win, lose, draw)` | `GameFrame` (`FINISHED` Panel), `JTable` Role Reveal lengkap, Kronologi Server, Navigasi Lobby / Menu |

## Cara Membuka dan Mengedit Kembali di FigCraft

1. Buka aplikasi desktop **FigCraft** (`C:\Program Files\FigCraft\figcraft.exe`).
2. Pilih **File -> Open** dan buka `docs/wireframe/werewolf-hollow-night-wireframe.figcraft`.
3. Untuk mengaktifkan kontrol AI agent secara live di jendela FigCraft di sesi berikutnya, aktifkan **Preferences -> AI agents -> Let AI agents use this window** atau gunakan MCP `figcraft` yang sudah terhubung di `~/.gemini/config/mcp_config.json`.
