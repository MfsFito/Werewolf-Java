# Werewolf: Hollow Night
## Arsitektur dan Rancangan Teknis

**Status:** Draft arsitektur MVP (6 role)  
**Stack target:** Plain Java (JDK 11+), Swing/AWT, TCP Socket (`BufferedReader`/`PrintWriter`), MySQL + JDBC  
**Dokumen terkait:** `PRD.md`, `ALGORITHMS.md`

---

## 1. Tujuan Arsitektur

1. Mendukung permainan multiplayer LAN dengan arsitektur **Host-authoritative**.
2. Memisahkan tanggung jawab UI (`view`), kontroler (`controller`), logika permainan (`service`), model domain (`model`), jaringan (`network`), dan database (`dao`).
3. Memastikan seluruh aturan dan hasil permainan diputuskan di Host, bukan di client.
4. Client hanya mengirim intensi aksi (command) dan merender tampilan sesuai data yang diizinkan untuk dirinya.
5. Mendukung kategori aksi tertunda (deferred), langsung (immediate - sebagai titik perluasan), dan pemicu (triggered).
6. Menjaga struktur kode tetap sederhana, dangkal, dan mudah di-maintain oleh tim tanpa library pihak ketiga yang tidak perlu.

---

## 2. Arsitektur Tingkat Tinggi

```text
                    APLIKASI HOST
+-------------------------------------------------------+
| View (Swing GUI - EDT)                                |
|  MainFrame | view.page (Mode/Login/Register/Main Menu/ |
|             Lobby/Game)                               |
|  view.dialog (Confirm/CreateJoin/Dawn/Log/Reveal)     |
+---------------------------+---------------------------+
                            |
+---------------------------v---------------------------+
| Controller (MVC)                                      |
|  LoginController | HostController                     |
|  ClientController | ClientSession                     |
+---------------------------+---------------------------+
                            |
+---------------------------v---------------------------+
| Service & Game Engine                                 |
|  GameEngine | PhaseTimer | ChatService                |
|  RoomService | AccountService                         |
+---------------------------+---------------------------+
                            |
+---------------------------v---------------------------+
| Model (Domain OOP - int ID & ArrayList)               |
|  Player | GameState | NightState | DayVotingState     |
|  Room | NightAction | VoteRecord | DeathEvent | Role  |
+---------------------------+---------------------------+
                            |
+---------------------------v---------------------------+
| Infrastruktur (Network & Persistence)                 |
|  GameServer | ClientHandler | ServerMessageRouter     |
|  ServerGameBroadcaster | ProtocolParser               |
|  dao.contracts + *DaoImpl (MySQL JDBC) | PasswordUtil |
+-------------------------------------------------------+

                      LAN CLIENTS
+---------------------+       +---------------------+
| Swing Client UI     |       | Swing Client UI     |
| ClientController    |       | ClientController    |
| GameClient (Socket) |       | GameClient (Socket) |
+---------------------+       +---------------------+
```

Host menjalankan satu-satunya `GameEngine` yang otoritatif. Client tidak pernah memutuskan siapa yang tereliminasi, hasil investigasi Seer, maupun kubu mana yang menang.

---

## 3. Baseline Teknologi dan Library

Proyek menggunakan **Plain Java (JDK 11+)** tanpa Maven/Gradle. Satu-satunya library eksternal adalah driver JDBC MySQL (`lib/mysql-connector-j-*.jar`).

Library standar Java yang digunakan:
- **GUI:** `javax.swing.*`, `javax.swing.SwingUtilities`, `javax.swing.Timer`, `java.awt.*`, `java.awt.event.ActionEvent`, `java.awt.event.ActionListener`.
- **Jaringan & I/O:** `java.net.ServerSocket`, `java.net.Socket`, `java.io.BufferedReader`, `java.io.InputStreamReader`, `java.io.PrintWriter`, `java.io.IOException`.
- **Struktur Data & Utilitas:** `java.util.List`, `java.util.ArrayList`, `java.util.Random`.
- **Database (JDBC):** `java.sql.Connection`, `java.sql.DriverManager`, `java.sql.PreparedStatement`, `java.sql.ResultSet`, `java.sql.SQLException`, `java.sql.Timestamp`.
- **Keamanan Password (Opsional/Direkomendasikan):** `java.security.MessageDigest`, `java.security.NoSuchAlgorithmException`, `java.security.SecureRandom`, `java.util.Base64`.

Kesepakatan kesederhanaan kode:
- **Tanpa `UUID`:** seluruh ID (`playerId`, `matchId`, `phaseId`, `requestId`) memakai tipe `int` (counter menaik di memori / `INT AUTO_INCREMENT` di MySQL).
- **Tanpa `Map<>`:** seluruh penyimpanan koleksi (pemain, suara, aksi malam, daftar client) menggunakan `List` / `ArrayList` dan pencarian/penghitungan dilakukan dengan loop manual. Dengan jumlah pemain 6-12 orang, iterasi manual tetap instan, mudah di-debug, dan konsisten untuk semua anggota tim.
- **Tanpa library JSON eksternal & tanpa Java Object Serialization:** komunikasi jaringan menggunakan protokol teks satu baris berbasis pemisah karakter (`|`).

---

## 4. Struktur Package (`src/`)

Struktur diselaraskan dengan 7 package utama di folder `src/` (dengan sub-package kontrak, halaman, dan dialog) agar mudah dinavigasi dan selaras dengan dokumentasi UML:

```text
src/
├── Main.java
├── model/
│   ├── ChatMessage.java
│   ├── DayVotingState.java
│   ├── DeathEvent.java
│   ├── GameState.java
│   ├── MatchResult.java
│   ├── NightAction.java
│   ├── NightState.java
│   ├── Player.java
│   ├── PlayerAccount.java
│   ├── PlayerStatistics.java
│   ├── Room.java
│   ├── VoteRecord.java
│   ├── contracts/              # DayActionable, DeathTriggerable, Inspectable, NightActionable
│   ├── enums/                  # AccountStatus, ActionType, ChatChannel, ConnectionStatus, DeathCause, Faction, GamePhase, MatchOutcome, RoleType, RoomStatus, VoteType
│   └── roles/                  # Role (abstract) dan subclass role
├── service/
│   ├── AccountService.java
│   ├── ChatService.java
│   ├── GameEngine.java
│   ├── GameEventListener.java
│   ├── PhaseTimer.java
│   └── RoomService.java
├── network/
│   ├── ClientHandler.java
│   ├── GameClient.java
│   ├── GameClientListener.java
│   ├── GameServer.java
│   ├── MessageType.java
│   ├── NetworkMessage.java
│   ├── ProtocolParser.java
│   ├── ServerGameBroadcaster.java
│   └── ServerMessageRouter.java
├── dao/
│   ├── BaseDao.java
│   ├── DatabaseManager.java
│   ├── MatchDaoImpl.java
│   ├── PlayerDaoImpl.java
│   ├── StatisticsDaoImpl.java
│   └── contracts/
│       ├── MatchDao.java
│       ├── PlayerDao.java
│       └── StatisticsDao.java
├── controller/
│   ├── ClientController.java
│   ├── ClientSession.java
│   ├── HostController.java
│   └── LoginController.java
├── view/
│   ├── MainFrame.java
│   ├── PlayerViewData.java
│   ├── UiTheme.java
│   ├── page/
│   │   ├── SplashPanel.java
│   │   ├── ModePanel.java
│   │   ├── LoginPanel.java
│   │   ├── RegisterPanel.java
│   │   ├── MainMenuPanel.java
│   │   ├── LobbyPanel.java
│   │   ├── GamePanel.java
│   │   ├── GameStagePanel.java
│   │   ├── GameRosterPanel.java
│   │   └── GameChatPanel.java
│   └── dialog/
│       ├── ConfirmActionDialog.java
│       ├── CreateJoinRoomDialog.java
│       ├── DawnResolutionDialog.java
│       ├── FullGameLogDialog.java
│       └── RoleRevealResultDialog.java
└── util/
    ├── PasswordUtil.java
    └── ValidationUtil.java
```

Nama class dapat disesuaikan seperlunya saat implementasi, selama batas tanggung jawab antar-package tetap dijaga.

---

## 5. Model Domain (Tanpa `UUID` dan `Map<>`)

### 5.1 Player

```java
public class Player {
    private int id;
    private String displayName;
    private PlayerStatus status;       // CONNECTED, DISCONNECTED
    private LifeStatus lifeStatus;     // ALIVE, ELIMINATED
    private RoleType roleType;
    private Faction faction;
    private boolean isBot;

    // State privat per pemain (hanya dikirim ke pemain bersangkutan)
    private int previousProtectedTargetId = -1; // khusus Guardian
    private int currentHunterTargetId = -1;     // khusus Hunter
    private String lastPrivateNotification;
}
```

Jangan pernah mengirim `roleType`, `faction`, atau state privat milik seorang `Player` ke client lain yang tidak berhak. Server memegang objek `Player` lengkap, lalu menyusun pesan ringkasan (view snapshot) khusus untuk masing-masing penerima.

### 5.2 GameState

```java
public class GameState {
    private int matchId;
    private GamePhase phase;
    private int roundNumber;
    private int phaseId;
    private int consecutiveFullRoundsWithoutDeath;
    private List<Player> players; // ArrayList<Player>
    private NightState nightState;
    private DayVotingState dayVotingState;
    private String outcome;       // CONTINUE, HERO_WIN, VILLAIN_WIN, DRAW

    public Player findPlayerById(int playerId) {
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (p.getId() == playerId) {
                return p;
            }
        }
        return null;
    }
}
```

Seluruh perubahan `GameState` harus dilakukan melalui method tervalidasi (dan `synchronized`) pada `GameEngine`, bukan dimutasi langsung dari class UI atau socket.

### 5.3 NightState

Menyimpan state sementara untuk satu malam yang sedang berlangsung (di-reset di awal setiap malam):
- `List<NightAction> submittedActions` (`ArrayList<NightAction>`)
- `List<VoteRecord> werewolfVotes` (`ArrayList<VoteRecord>`)
- `ProtectionState protectionState`
- `int penyesatMarkTargetId` (`-1` jika tidak ada tanda)
- `int seerActorId` dan `int seerTargetId` (`-1` jika belum memilih)
- `boolean guardianActionLocked`
- `List<DeathEvent> resolvedEvents` (`ArrayList<DeathEvent>`)

### 5.4 DayVotingState

Menyimpan state voting siang untuk satu ronde:
- `List<VoteRecord> votes` (`ArrayList<VoteRecord>`)
- Setiap `VoteRecord` berisi: `int voterId`, `int targetId`, `boolean locked`, `int interactionCount`.
- Pencarian suara milik seorang pemain dilakukan dengan loop manual atas `votes` berdasarkan `voterId`.

### 5.5 GamePhase

```java
public enum GamePhase {
    LOBBY,
    NIGHT,
    DAWN,
    DAY_DISCUSSION,
    DAY_VOTING,
    FINISHED
}
```

Host mengendalikan seluruh transisi fase dan batas waktu setiap fase.

---

## 6. Desain 6 Role MVP dan Aksi

Enam role MVP yang didukung: **Villager**, **Seer**, **Guardian**, **Hunter**, **Werewolf**, dan **Penyesat**.

Untuk menjaga prinsip OOP (abstraksi, pewarisan, polimorfisme) tanpa membuat blok `if/else` besar di UI dan jaringan, gunakan abstraksi `Role`:

```java
public abstract class Role {
    public abstract RoleType getType();
    public abstract Faction getFaction();
    public abstract ActionType getPrimaryNightAction(); // NONE untuk Villager
    public abstract boolean canTargetSelf();
    public abstract boolean canRepeatConsecutiveTarget();
}
```

Seluruh aksi malam direpresentasikan dengan satu class data `NightAction` (tidak perlu membuat banyak subclass aksi):

```java
public class NightAction {
    private int requestId;
    private int actorId;
    private int targetId;
    private ActionType actionType;
    private int roundNumber;
    private int phaseId;
    private int sequenceNumber;
}
```

Client hanya mengirim nilai `ActionType` dan `targetId` dalam bentuk teks protokol. Server memetakan `ActionType` ke handler terpercaya dan memvalidasi kecocokannya dengan role asli pengirim.

---

## 7. Arsitektur Resolusi Aksi

Sistem mendukung tiga kategori resolusi:

### 7.1 Aksi Tertunda (Deferred Actions)
Diterima selama fase `NIGHT` dan diselesaikan secara deterministik oleh `NightResolutionService` saat batas waktu malam selesai:
- Perlindungan Guardian (`GUARDIAN_PROTECT`)
- Investigasi Seer (`SEER_INVESTIGATE`)
- Tanda Penyesat (`PENYESAT_MARK`)
- Tanda target Hunter (`HUNTER_MARK`)
- Voting cakaran kelompok Werewolf (`WEREWOLF_VOTE`)

Setiap aksi divalidasi saat diterima dan diperiksa ulang terhadap kondisi terbaru saat resolusi malam dijalankan.

### 7.2 Aksi Langsung (Immediate Actions)
Titik perluasan di `GameEngine` untuk role masa depan yang efeknya langsung berjalan saat aksi diterima pada fase `NIGHT`. Tidak ada role immediate-kill pada 6 role MVP.

### 7.3 Efek Pemicu (Triggered Effects)
Efek yang aktif karena suatu event permainan, khususnya serangan pemicu Hunter terhadap target malam terakhirnya saat Hunter tereliminasi. Semua efek pemicu wajib masuk ke antrean `DeathResolver`, bukan mengubah status hidup target secara langsung.

---

## 8. Model Perlindungan Guardian

State perlindungan disimpan secara eksplisit pada `ProtectionState`:

```java
public class ProtectionState {
    private int guardianId = -1;
    private int protectedPlayerId = -1;
    private int roundNumber = 0;
    private boolean active = false;
}
```

Aturan perilaku:
- Guardian boleh melindungi diri sendiri atau pemain hidup lain.
- Pilihan valid pertama langsung terkunci (`guardianActionLocked = true`) dan tidak dapat diubah pada malam yang sama.
- Target tidak boleh sama dengan `previousProtectedTargetId` pada malam sebelumnya.
- Selama `active == true` pada resolusi malam, seluruh serangan yang memenuhi syarat ke `protectedPlayerId` diblokir (tidak habis setelah serangan pertama).
- Kematian Guardian pada malam yang sama tidak membatalkan perlindungan yang sudah diterima.
- Setelah resolusi malam selesai, `active` di-set `false` dan `protectedPlayerId` disimpan ke `previousProtectedTargetId` milik Guardian.
- Cakupan perlindungan untuk pemicu Hunter yang terjadi saat Day Voting masih merupakan open decision di `PRD.md`; secara default perlindungan malam tidak otomatis berlanjut ke fase siang.

---

## 9. Arsitektur Kematian dan Antrean Event (`DeathResolver`)

Seluruh sumber eliminasi melewati satu layanan `DeathResolver`:

Penyebab kematian (`DeathCause`):
- `WEREWOLF_ATTACK`
- `DAY_EXECUTION`
- `HUNTER_TRIGGER`
- `FUTURE_ROLE_ATTACK`

Alur resolusi menggunakan `ArrayList<DeathEvent>` sebagai antrean eksplisit (mengambil elemen indeks ke-0 sampai antrean kosong) untuk mencegah rekursi berlebih:
1. Periksa keberadaan target dan status hidupnya; lewati jika sudah `ELIMINATED`.
2. Jika event berupa serangan (bukan `DAY_EXECUTION`), cek apakah `ProtectionState` aktif melindungi target.
3. Jika terlindungi, catat event sebagai diblokir (`BLOCKED`) dan jangan eliminasi target.
4. Jika tidak terlindungi, ubah `lifeStatus` target menjadi `ELIMINATED` tepat satu kali dan catat pengungkapan role sesuai aturan.
5. Jika target yang tereliminasi memiliki role `HUNTER` dan `currentHunterTargetId != -1` serta target tersebut masih hidup, tambahkan `DeathEvent(HUNTER_TRIGGER, currentHunterTargetId)` ke akhir antrean.
6. Ulangi hingga antrean kosong, lalu kembalikan daftar hasil event ke `GameEngine` untuk pemeriksaan kondisi kemenangan.

---

## 10. Jaringan dan Protokol Teks Sederhana

### 10.1 Alur Host-Authoritative

```text
Client UI (Swing)
  -> ClientController
  -> GameClient (PrintWriter.println)
  -> TCP Socket
  -> Host GameServer
  -> ClientHandler (BufferedReader.readLine)
  -> ProtocolParser
  -> GameEngine / VotingService / ChatService (synchronized)
  -> Validasi aturan & ubah state otoritatif
  -> Susun pesan khusus per penerima
  -> Kirim ke client yang berhak (PrintWriter.println)
```

### 10.2 Protokol Baris Teks (Line-Based Delimiter Protocol)

Untuk kemudahan implementasi dan debugging dengan `BufferedReader` dan `PrintWriter` tanpa library JSON, setiap pesan dikirim sebagai **satu baris teks** yang dipisahkan karakter pipa (`|`):

Format umum dari Client ke Host:
```text
v1|TIPE|matchId|phaseId|requestId|payload
```

Contoh pesan Client ke Host:
- Gabung room: `v1|JOIN_ROOM|0|0|1|Budi`
- Keluar dari room tanpa logout: `v1|LEAVE_ROOM|0|0|2|`
- Siap bermain: `v1|READY_STATUS|0|0|2|true`
- Mulai match (khusus Host): `v1|START_MATCH|0|0|3|`
- Kirim aksi malam (misal Seer pilih player id 5): `v1|NIGHT_ACTION|1|2|4|SEER_INVESTIGATE:5`
- Voting Werewolf (pilih player id 4): `v1|WEREWOLF_VOTE|1|2|5|4`
- Voting Siang (pilih player id 3): `v1|DAY_VOTE|1|4|6|3`
- Kirim Chat: `v1|CHAT|1|3|7|PUBLIC:Aku curiga sama pemain nomor 3`

Format umum dari Host ke Client:
```text
v1|TIPE|payload
```

Contoh pesan Host ke Client:
- Perubahan fase: `v1|PHASE_CHANGED|NIGHT|round=1|phaseId=2|seconds=45`
- Info role privat: `v1|ROLE_ASSIGNED|SEER|HERO`
- Notifikasi privat (misal hasil Seer): `v1|PRIVATE_NOTICE|Target 5 terdeteksi WEREWOLF`
- Daftar pemain publik: `v1|PLAYER_LIST|1:Andi:ALIVE:UNKNOWN,2:Budi:ELIMINATED:WEREWOLF`
- Pesan chat masuk: `v1|CHAT_MSG|PUBLIC|Andi|Halo semua`
- Hasil akhir: `v1|MATCH_FINISHED|HERO_WIN`
- Penolakan/error: `v1|ERROR|Aksi tidak valid untuk fase saat ini`

Aturan parsing aman di `ProtocolParser`:
- Gunakan `line.split("\\|", 6)` saat mem-parse pesan Client ke Host agar isi `payload` (terutama teks chat) tidak terpecah meskipun pengguna mengetik karakter `|`.
- Bersihkan karakter newline (`\r`, `\n`) sebelum mengirim pesan agar satu pesan selalu tepat satu baris.
- Identitas pengirim (`actorId`) selalu diambil dari objek `ClientHandler` yang sudah terautentikasi pada koneksi socket tersebut, tidak pernah diambil dari teks payload client.

### 10.3 Keamanan dan Privasi

- Jangan pernah mengirim seluruh objek `GameState` ke client.
- Buat pesan ringkasan secara terpisah untuk setiap penerima (loop daftar `ClientHandler`).
- Role pemain yang masih hidup tidak boleh dikirim ke client lain (gunakan label `UNKNOWN` pada daftar publik).
- Pesan `WEREWOLF` chat hanya dikirim ke `ClientHandler` milik pemain dengan role `WEREWOLF` (Penyesat dan Hero tidak menerima).
- Pesan `GHOST` chat hanya dikirim ke `ClientHandler` milik pemain dengan status `ELIMINATED`.
- Tolak pesan usang dengan memeriksa `matchId` dan `phaseId`.
- Validasi fase, role, status hidup, target, dan batas aksi selalu dilakukan di Host; tombol UI yang dinonaktifkan bukan lapisan keamanan.

### 10.4 Penanganan Disconnect

Rancangan awal menganggap pemain yang terputus koneksinya sebagai tereliminasi. Jika kebijakan ini dipertahankan, penanganannya harus terpusat di `GameEngine` saat `ClientHandler` mendeteksi koneksi putus. Kebijakan reconnect dan masa tenggang (grace period) tetap menjadi open decision di `PRD.md`.

---

## 11. Threading Swing dan Sinkronisasi

- Seluruh pembaruan komponen Swing wajib berjalan di Event Dispatch Thread (EDT) memakai `SwingUtilities.invokeLater(...)`.
- Thread pembaca socket (`GameClient` / `ClientHandler`) dilarang memodifikasi komponen Swing secara langsung.
- Operasi I/O jaringan dan query database (JDBC) dijalankan di luar EDT agar UI tidak macet (freeze).
- Di sisi Host, karena beberapa `ClientHandler` dapat mengirim request bersamaan, amankan akses ke `GameEngine` dan daftar `ArrayList<ClientHandler>` menggunakan keyword `synchronized` (cukup menggunakan `synchronized` tanpa perlu `ConcurrentHashMap`).

---

## 12. Timer dan Manajemen Fase

- Timer di sisi Host adalah satu-satunya sumber kebenaran waktu (gunakan `Thread` timer di Host dengan `System.nanoTime()` atau `System.currentTimeMillis()` untuk menghitung sisa durasi).
- Host mengirim informasi sisa waktu saat fase berubah (dan sinkronisasi berkala bila diperlukan).
- Client hanya menampilkan hitung mundur visual menggunakan `javax.swing.Timer` (interval 1000 ms) yang berjalan aman di EDT.
- Durasi fase awal berupa konstanta di `AppConfig` (nilai pastinya masih terbuka di `PRD.md`).
- Timer `DAY_VOTING` selalu berjalan sampai habis meskipun seluruh pemain hidup telah mengunci suara.
- Resolusi malam hanya dijalankan setelah batas waktu `NIGHT` berakhir atau lewat transisi resmi dari Host.

---

## 13. Persistensi (MySQL dan JDBC)

Data yang disimpan ke database MySQL melalui layer `dao/` (kontrak interface CRUD di `dao/contracts/` dan implementasi turunan `BaseDao` di `dao/`):
- Data akun pemain dan hash password (`dao.contracts.PlayerDao` / `PlayerDaoImpl`).
- Riwayat pertandingan dan hasil akhir (`dao.contracts.MatchDao` / `MatchDaoImpl`).
- Statistik pemain dan data read-only untuk leaderboard (`dao.contracts.StatisticsDao` / `StatisticsDaoImpl`).

Ketentuan implementasi:
- Setiap interface DAO menyediakan kontrak CRUD (`insert`, `findById`, `findAll`, `update`, `delete`) ditambah query domain yang dibutuhkan.
- Seluruh query SQL disimpan sebagai konstanta `private static final String SQL_...` dan dieksekusi dengan `PreparedStatement` agar aman dari SQL Injection dan mudah dirawat.
- Primary key tabel memakai `INT AUTO_INCREMENT` agar langsung cocok dengan tipe `int` pada domain model.
- Hash password di `PasswordUtil` memakai `MessageDigest` (`SHA-256`) + `SecureRandom` (salt) + `Base64`, tidak pernah menyimpan password dalam plaintext.
- Jangan menyimpan setiap update UI sementara ke database; simpan hanya data akun, hasil match, dan ringkasan statistik.
- Jaga agar class `dao/` tidak bergantung pada `view/` atau `GameEngine`, sehingga lokasi database (lokal Host atau server bersama) mudah disesuaikan tanpa mengubah logika permainan.

---

## 14. Strategi Pengujian

- Pengujian unit (tanpa menjalankan Swing UI) untuk:
  - Validasi aksi malam 6 role MVP.
  - Algoritma perlindungan Guardian.
  - Resolusi investigasi Seer dan tanda Penyesat.
  - Voting Werewolf dan Day Voting (kuorum, konsentrasi, seri).
  - Antrean `DeathResolver` dan rantai pemicu Hunter.
  - Pemeriksaan kondisi menang Hero, Villain, dan Draw.
- Suntikkan instance `java.util.Random` dengan seed tetap saat menguji pembagian role agar hasil pengujian deterministik.
- Uji parsing `ProtocolParser` untuk pesan valid, pesan rusak (malformed), dan teks chat yang mengandung karakter `|`.
- Uji privasi untuk memastikan role tersembunyi, Werewolf Chat, dan Ghost Chat tidak pernah bocor ke penerima yang tidak berhak.

---

## 15. Batasan Desain (Design Constraints)

- Tidak boleh ada aturan inti permainan di dalam class `view/` (Swing).
- Tidak boleh ada mutasi `GameState` secara langsung dari thread socket tanpa melalui `GameEngine`.
- Tidak boleh ada panggilan JDBC/DAO di dalam class `Role` atau `view/`.
- Tidak boleh menggunakan `ObjectInputStream` / deserialisasi objek Java dari client.
- Hindari over-engineering (jangan membuat framework plugin kompleks untuk 6 role, hindari hierarki class berlebihan, dan jaga struktur tetap dalam 7 package `src/`).
- Utamakan transisi state yang eksplisit, alur kode yang mudah dibaca, dan data domain yang bertipe jelas.
