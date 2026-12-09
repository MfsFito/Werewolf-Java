<div align="center">

<img src="resources/Werewolf%20Hollow%20Night%20Logo.png" alt="Werewolf: Hollow Night Logo" width="520" />

# Werewolf: Hollow Night

*Saat kabut malam menyelimuti desa, tidak semua yang tersenyum di siang hari adalah teman.*

**Permainan deduksi sosial berbasis desktop: pertarungan kecerdasan, manipulasi, dan kepercayaan untuk 6 hingga 12 pemain.**

![Java](https://img.shields.io/badge/Java-JDK%2011%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Swing](https://img.shields.io/badge/GUI-Java%20Swing-2C3E50?style=for-the-badge)
![MySQL](https://img.shields.io/badge/Database-MySQL%20%2B%20JDBC-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![Players](https://img.shields.io/badge/Pemain-6--12%20Orang-8E1616?style=for-the-badge)
![Status](https://img.shields.io/badge/Status-In%20Development-1F6F5F?style=for-the-badge)

[Tentang Game](#tentang-game) | [Siklus Permainan](#siklus-permainan) | [Mode & Fitur](#mode-permainan) | [Daftar Peran](#daftar-peran) | [Arsitektur & Teknis](#arsitektur-teknis) | [Cara Menjalankan](#cara-menjalankan)

</div>

---

<a id="tentang-game"></a>

## Tentang Permainan

**Werewolf: Hollow Night** adalah game desktop deduksi sosial yang membawa ketegangan malam berburu langsung ke layar komputer Anda.

Di sebuah desa terpencil, kawanan **Serigala** bersembunyi di antara **Warga Desa** biasa. Tidak ada seorang pun yang tahu identitas pemain lain: setiap pemain hanya dapat melihat peran rahasianya sendiri. Ketika malam tiba, desa tenggelam dalam **tema gelap** dan para pemegang peran khusus bergerak diam-diam. Saat fajar menyingsing, layar berubah menjadi **tema terang**: korban diumumkan, kecurigaan bermunculan di ruang diskusi, dan seluruh warga yang masih hidup harus memilih siapa yang akan dieksekusi sebelum terlambat.

### Apa yang Membuatnya Seru?

- **Kerahasiaan Peran Mutlak**: Kartu pemain lain tidak pernah membocorkan peran mereka hingga permainan berakhir atau mereka dieksekusi.
- **Atmosfer Malam & Siang Dinamis**: Transisi visual otomatis antara **tema gelap (Fase Malam)** dan **tema terang (Fase Siang)** lengkap dengan timer hitung mundur yang memicu adrenalin.
- **Bisa Main Sendiri atau Ramai-Ramai**: Latih strategi melawan **Bot** secara offline, atau ajak teman bermain bersama lewat **LAN / Hotspot** dalam satu jaringan.
- **Rekam Jejak & Persaingan**: Setiap kemenangan tercatat di database untuk membangun **Statistik Peran**, **Riwayat Pertandingan**, dan posisi di **Leaderboard**.

---

<a id="siklus-permainan"></a>

## Siklus Permainan

Permainan berlangsung dalam putaran **Malam -> Siang** secara bergantian hingga salah satu kubu memenuhi syarat kemenangan:

```mermaid
flowchart LR
    Prep["1. Persiapan (Bagi Peran Acak)"] --> Night["2. Fase Malam (Tema Gelap - Aksi Peran)"]
    Night --> Dawn["3. Fajar (Pengumuman Korban)"]
    Dawn --> Day["4. Fase Siang (Diskusi Chat & Voting)"]
    Day --> Check{"Ada Kubu Menang?"}
    Check -- "Belum" --> Night
    Check -- "Ya" --> End["5. Akhir Game (Ungkap Semua Peran)"]
```

1. **Persiapan**: Host memulai permainan (6-12 pemain). Sistem membagi peran secara acak dan rahasia.
2. **Fase Malam (Tema Gelap)**: Pemain dengan peran khusus menjalankan aksinya secara rahasia sebelum timer habis.
3. **Pengumuman Fajar**: Hasil kejadian malam diumumkan di awal pagi.
4. **Fase Siang - Diskusi & Voting (Tema Terang)**: Pemain yang masih hidup berdiskusi lewat chat, lalu memberikan suara untuk mengeksekusi tersangka. Suara terbanyak dieksekusi dan perannya diungkap; jika seri, tidak ada yang dieksekusi.
5. **Kondisi Kemenangan**:
   - **Desa Menang** apabila seluruh **Serigala** berhasil disingkirkan.
   - **Serigala Menang** apabila jumlah **Serigala hidup** sama dengan atau melebihi jumlah **Warga hidup**.

---

<a id="mode-permainan"></a>

## Mode Permainan & Fitur Utama

### Mode Permainan

| Mode                             | Deskripsi                                                                                                                                                      | Target Tahap           |
| :------------------------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------- | :--------------------- |
| **Lawan Bot (Solo)**       | Satu pemain manusia di satu komputer melawan 5-11 bot otomatis yang berjalan di thread masing-masing dengan jeda keputusan acak. Tanpa butuh koneksi jaringan. | Tahap 1 *(Wajib)*    |
| **Online (LAN / Hotspot)** | Bermain bersama teman di beberapa laptop dalam satu Wi-Fi/hotspot. Host sekaligus bertindak sebagai server (menampilkan IP & Port untuk bergabung).            | Tahap 3 *(Opsional)* |

### Fitur Pendukung

- **Akun & Profil Pemain**: Registrasi, login (password hash SHA-256 + salt), serta statistik pribadi (total main, total menang, dan kemenangan per peran).
- **Room & Lobby Fleksibel**: Host dapat mengatur jumlah pemain (6-12), durasi tiap fase, komposisi peran aktif, dan mengisi slot kosong dengan bot.
- **Riwayat & Leaderboard**: Lacak histori pertandingan pribadi dan bersaing menuju peringkat teratas.
- **Panel Admin** *(Tahap 2)*: Kelola daftar peran & aturan default, aktif/nonaktifkan akun, serta pantau statistik kemenangan global tiap kubu.

---

<a id="daftar-peran"></a>

## Daftar Peran Rahasia

> **Status: Belum Ditentukan (TBD)**
> Daftar peran, kemampuan khusus, serta komposisi per jumlah pemain belum ditentukan dan sedang menunggu keputusan final tim. Bagian ini akan diperbarui setelah daftar peran disepakati.

Secara garis besar, seluruh peran yang akan ditetapkan nantinya terbagi ke dalam dua kubu utama:

- **Kubu Desa**: Berusaha mengungkap dan menyingkirkan seluruh anggota kubu Serigala melalui deduksi, diskusi, dan voting.
- **Kubu Serigala**: Berusaha menyamar di antara warga dan mengeliminasi kubu Desa hingga jumlah mereka setara atau melebihi warga yang masih hidup.

---

<a id="arsitektur-teknis"></a>

## Di Balik Layar (Teknis & Proyek OOP)

Proyek ini dikembangkan untuk mata kuliah **Pemrograman Berorientasi Objek (OOP)** menggunakan **Plain Java (JDK 11+)** tanpa Maven/Gradle, menggabungkan prinsip **Clean Architecture (Uncle Bob)** dengan pola **MVC (`model`, `view`, `controller`)** yang sederhana dan dangkal.

```mermaid
flowchart LR
    View["view (Swing GUI / EDT)"] --> Controller["controller (MVC Controller)"]
    Controller --> Service["service (Use Cases & GameEngine)"]
    Service --> Model["model (Pure OOP Entities)"]
    Service --> DAO["dao (JDBC & DAO Pattern)"]
    Service --> Network["network (LAN Socket)"]
    DAO --> Model
    Network --> Model
    Controller -. "SwingUtilities.invokeLater" .-> View
```

### Struktur Folder

```text
Werewolf-java/
├── .gitignore
├── GEMINI.md                    # Aturan gaya penulisan repository
├── README.md
├── docs/                        # Dokumentasi & 3 Diagram UML (Use Case, ERD, Class Diagram)
│   └── README.md
├── lib/                         # Driver eksternal (mysql-connector-j-*.jar - di-track Git)
├── resources/                   # Aset (logo, ikon) & konfigurasi koneksi DB
│   ├── Werewolf Hollow Night Logo.png
│   └── db.properties.example    # Template konfigurasi MySQL lokal
├── sql/                         # Skrip DDL skema tabel & seed data MySQL
└── src/
    ├── model/                   # [M] Pure OOP Entities (Role, Player, Game, User, Phase)
    ├── service/                 # [Use Case] GameEngine, PhaseTimer, Bot Thread, Services
    ├── dao/                     # [DAO / JDBC] DatabaseConnection & DAO per tabel
    ├── controller/              # [C] Penghubung View <-> Service & dispatch ke EDT
    ├── view/                    # [V] GUI javax.swing (JFrame, JPanel, JDialog, PlayerCard)
    ├── network/                 # [LAN Socket] GameServer, ClientHandler, GameClient, Message
    └── util/                    # Helper (PasswordUtil SHA-256, ConfigUtil, ThemeUtil)
```

<details>
<summary><strong>Pemetaan Konsep OOP, JDBC, Multithreading & GUI Swing</strong></summary>

| Konsep                          | Penerapan di Werewolf: Hollow Night                                                                                                                                                                                                                                   |
| :------------------------------ | :-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Abstraction**           | `abstract class Role` dan `abstract class Player` dengan method abstrak (`nightAction()`, `onDeath()`, `chooseTarget()`), serta kontrak DAO.                                                                                                                |
| **Inheritance**           | Setiap subclass peran yang ditetapkan tim mewarisi `Role`; `HumanPlayer` dan `BotPlayer` mewarisi `Player`.                                                                                                                                                   |
| **Polymorphism**          | `GameEngine` memanggil aksi peran dan pemilihan target secara polimorfik melalui referensi `Role` dan `Player`, serta evaluasi kondisi menang per kubu.                                                                                                         |
| **Encapsulation**         | Status hidup, peran rahasia, dan perolehan suara bersifat `private` dan hanya diubah lewat method tervalidasi.                                                                                                                                                      |
| **JDBC & DAO**            | Driver `mysql-connector-j` di `lib/`, satu DAO per tabel, `PreparedStatement`, serta transaksi `commit` & `rollback`.                                                                                                                                       |
| **Multithreading**        | Thread terpisah untuk **Timer Fase**, **Bot**, dan **DAO/Network**; pengamanan shared state memakai **`synchronized`** & **`volatile`**; pembaruan komponen UI pada **EDT** melalui **`SwingUtilities.invokeLater`**. |
| **GUI (`javax.swing`)** | Komponen 3 lapis: top-level (`JFrame`, `JDialog`), intermediate (`JPanel`, `JTable`, `JTabbedPane`, `PlayerCard`), dan atomic (`JButton`, `JLabel`, `JProgressBar`).                                                                                |

</details>

### Dokumentasi UML ([`docs/`](docs/README.md))

- [ ] **Use Case Diagram**
- [ ] **Entity Relationship Diagram (ERD)**
- [ ] **Class Diagram**

---

<a id="cara-menjalankan"></a>

## Panduan Setup & Menjalankan

### Prasyarat

- **JDK 11 atau lebih baru** (direkomendasikan JDK 17 / JDK 21 LTS)
- **MySQL Server 8.0+**
- Driver JDBC **`mysql-connector-j-*.jar`** di dalam folder `lib/`

<details>
<summary><strong>Langkah Setup & Perintah Kompilasi (Windows / Linux / macOS)</strong></summary>

1. **Clone repository**

   ```bash
   git clone <url-repository>
   cd Werewolf-java
   ```
2. **Siapkan database MySQL**

   - Buat database `werewolf_db` di MySQL lokal.
   - Jalankan skrip DDL/seed yang tersedia di folder `sql/`.
3. **Konfigurasi koneksi database**

   - Salin [`resources/db.properties.example`](resources/db.properties.example) menjadi `resources/db.properties`.
   - Sesuaikan `db.url`, `db.username`, dan `db.password` *(file `resources/db.properties` sudah di-ignore Git)*.
4. **Kompilasi & Jalankan (setelah `src/Main.java` tersedia)**

   **Windows (PowerShell):**

   ```powershell
   New-Item -ItemType Directory -Force -Path bin | Out-Null
   $files = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
   javac -cp "lib/*" -d bin $files
   java -cp "bin;lib/*;resources" Main
   ```

   **Linux / macOS:**

   ```bash
   mkdir -p bin
   javac -cp "lib/*" -d bin $(find src -name "*.java")
   java -cp "bin:lib/*:resources" Main
   ```

</details>

---

## Pembagian Kerja Tim (Acuan PRD)

| Anggota             | Fokus Utama                                                                     | Package Terkait                         |
| :------------------ | :------------------------------------------------------------------------------ | :-------------------------------------- |
| **Anggota 1** | Model OOP, aturan peran, `GameEngine`, thread timer & bot, kondisi menang     | `model`, `service`                  |
| **Anggota 2** | Skema MySQL, JDBC & DAO, keamanan password, riwayat, leaderboard, & panel Admin | `sql`, `dao`, `util`, `service` |
| **Anggota 3** | GUI `javax.swing`, controller/EDT, integrasi modul, & mode online LAN         | `view`, `controller`, `network`   |
