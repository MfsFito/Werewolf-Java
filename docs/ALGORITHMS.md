# Werewolf: Hollow Night
## Algoritma Permainan dan Aturan Resolusi

**Status:** Draft spesifikasi algoritma  
**Dokumen terkait:** `PRD.md`, `ARCHITECTURE.md`

---

## 1. Aturan Umum

- Host adalah satu-satunya otoritas atas state permainan.
- Client hanya mengirim intensi aksi (action intent); Host yang memvalidasi dan menentukan hasilnya.
- Seluruh aksi role, eliminasi, dan investigasi terjadi pada fase Night, kecuali eksekusi Day Voting dan efek pemicu (triggered effect) yang disebabkan oleh eksekusi tersebut.
- Aksi malam pada dasarnya bersifat tertunda (deferred) dan diselesaikan dalam urutan yang deterministik.
- Arsitektur tetap menyiapkan dukungan aksi langsung (immediate action) untuk role di masa depan, tetapi belum ada role immediate-kill pada MVP.
- Efek pemicu (triggered effect) diproses melalui satu antrean event (event queue) bersama.
- Seluruh identifikasi entitas (match, ronde, fase, pemain, request) menggunakan ID integer (`int`) sederhana tanpa `UUID`, dan pengolahan data seperti daftar pemain, suara, serta aksi menggunakan `List` / `ArrayList` dengan iterasi manual tanpa `Map<>`.

## 2. State Machine Fase Permainan

```text
LOBBY
  |
  v
NIGHT
  |
  v
DAWN
  |
  v
DAY_DISCUSSION
  |
  v
DAY_VOTING
  |
  +---- jika sudah ada hasil akhir ---> FINISHED
  |
  +---- jika belum ada hasil akhir ---> NIGHT (ronde berikutnya)
```

### Syarat transisi fase

- Host membuat `phaseId` (integer auto-increment) dan batas waktu (deadline) yang bersifat otoritatif.
- Aksi yang berasal dari fase atau ronde sebelumnya ditolak.
- Fase Day Discussion dan Day Voting tidak menerima aksi eliminasi maupun investigasi role.
- Timer Day Voting selalu berjalan sampai habis meskipun seluruh pemain sudah memilih atau mengunci suara.
- Setelah Day Voting selesai, proses eksekusi dan efek pemicu diselesaikan terlebih dahulu sebelum memeriksa kondisi kemenangan.
- Jika belum ada hasil akhir pertandingan, mulai fase Night berikutnya.

## 3. Pengiriman Aksi Malam (Night Action Submission)

Setiap pengiriman aksi wajib menyertakan:
- `matchId` (`int`)
- `roundNumber` (`int`)
- `phaseId` (`int`)
- `actionType` (enum `ActionType`)
- `targetId` (`int`)
- `requestId` (`int`)

Host menentukan identitas pelaku (`actorId`) dari koneksi socket yang sudah terautentikasi, bukan dari input mentah client.

### Urutan validasi

1. Match ada dan berstatus aktif.
2. Fase saat ini adalah `NIGHT`.
3. Request sesuai dengan `matchId`, `roundNumber`, dan `phaseId` yang sedang berjalan.
4. Pelaku terautentikasi dan masih hidup.
5. Role pelaku mengizinkan `actionType` tersebut.
6. Target ada di daftar pemain dan masih hidup saat aksi dikirim.
7. Batasan target terpenuhi (misalnya boleh atau tidaknya memilih diri sendiri / rekan satu kubu).
8. Aturan pengulangan target dan penguncian aksi terpenuhi.
9. `requestId` duplikat ditolak atau dikembalikan secara idempoten.
10. Simpan aksi yang diterima ke daftar aksi malam dan kirim konfirmasi penerimaan ke client.

Aksi yang ditolak tidak boleh mengubah state permainan sebagian pun.

## 4. Algoritma Perlindungan Guardian

### Aturan
- Guardian memilih satu pemain yang masih hidup, termasuk dirinya sendiri.
- Pilihan valid pertama langsung terkunci.
- Guardian tidak dapat mengubah pilihan pada malam yang sama.
- Guardian tidak boleh memilih target yang sama dengan malam sebelumnya.
- Perlindungan berlaku sepanjang resolusi malam tersebut.
- Seluruh serangan yang memenuhi syarat terhadap target terlindungi pada malam aktif akan diblokir.
- Kematian Guardian pada malam yang sama tidak membatalkan perlindungan yang sudah diterima server.

### Pseudocode

```text
submitGuardianTarget(guardian, target):
    pastikan phase == NIGHT
    pastikan guardian masih hidup
    pastikan guardian.role == GUARDIAN
    pastikan target masih hidup
    pastikan belum ada pilihan valid Guardian pada malam ini
    pastikan target.id != guardian.previousNightProtectedTargetId

    simpan target perlindungan (target.id)
    kunci pilihan Guardian
    kirim konfirmasi diterima
```

Saat resolusi malam:

```text
activateProtection():
    jika ada pilihan valid Guardian:
        protection.active = true
        protection.expiresAfter = akhir resolusi Night
```

Pemeriksaan serangan:

```text
isAttackBlocked(target, attack, context):
    jika protection aktif
       dan protection.targetId == target.id
       dan serangan terjadi saat protection masih aktif:
        kembalikan true
    kembalikan false
```

Perlindungan yang sama memblokir lebih dari satu serangan. Perlindungan tidak habis setelah memblokir serangan pertama.

Setelah resolusi malam selesai:
- Nonaktifkan perlindungan.
- Simpan `target.id` sebagai `previousNightProtectedTargetId` milik Guardian untuk batasan malam berikutnya.

Aturan terbuka (open rule): jika Guardian tidak mengirim pilihan valid, tidak ada perlindungan pada malam tersebut. Ini adalah perilaku teknis default kecuali pemilik proyek menetapkan aturan lain.

## 5. Algoritma Investigasi Seer

### Aturan
- Seer memilih satu pemain hidup selain dirinya sendiri.
- Target boleh diulang pada malam berturut-turut.
- Hasil hanya `WEREWOLF` atau `NOT_WEREWOLF`.
- Penyesat selalu terbaca `NOT_WEREWOLF` jika diinvestigasi langsung.
- Target yang ditandai Penyesat pada malam yang sama akan terbaca `WEREWOLF`.
- Hasil investigasi bersifat privat dan hanya dikirim ke Seer.
- Investigasi valid yang sudah dikirim tetap diproses meskipun Seer tereliminasi pada malam yang sama.

### Pseudocode

```text
resolveInvestigation(seer, target, framerMarkTargetId):
    jika target.id == framerMarkTargetId:
        result = WEREWOLF
    selain jika target.role == PENYESAT:
        result = NOT_WEREWOLF
    selain jika target.role == WEREWOLF:
        result = WEREWOLF
    selain itu:
        result = NOT_WEREWOLF

    kirimHasilPrivat(seer.id, result)
```

Aturan terbuka (open rule): jika target masih hidup saat Seer mengirim aksi tetapi tereliminasi sebelum tahap resolusi investigasi, pemilik proyek perlu memutuskan apakah investigasi memakai snapshot awal malam atau dibatalkan. Jangan memutuskan perilaku ini secara diam-diam.

## 6. Algoritma Tanda Penyesat

### Aturan
- Penyesat memilih satu pemain hidup selain dirinya sendiri.
- Aksi valid pertama menjadi tanda (mark) untuk malam tersebut.
- Memilih target yang sama pada malam berturut-turut diperbolehkan.
- Tanda hanya berlaku pada malam yang bersangkutan.
- Tanda hanya memengaruhi hasil investigasi Seer; tanda tidak mengubah role asli, faksi, perhitungan menang, akses chat, maupun kelayakan menjadi target serangan.

### Pseudocode

```text
submitPenyesatMark(penyesat, target):
    pastikan phase == NIGHT
    pastikan penyesat.role == PENYESAT
    pastikan penyesat masih hidup
    pastikan target masih hidup
    pastikan target.id != penyesat.id

    simpan framerMarkTargetId = target.id untuk ronde ini
```

Tanda harus dihapus (di-reset menjadi `-1` / kosong) setelah resolusi malam selesai.

## 7. Algoritma Voting Kelompok Werewolf

### Aturan
- Setiap Werewolf yang masih hidup memiliki satu suara.
- Target suara harus berada di luar kelompok Werewolf.
- Werewolf boleh mengubah suaranya hingga batas waktu voting malam, jika UI mengizinkan perubahan.
- Tidak memberikan suara dianggap abstain.
- Target dengan jumlah suara terbanyak menjadi korban serangan.
- Jika jumlah suara tertinggi seri, tidak ada serangan.
- Jika tidak ada suara masuk, tidak ada serangan.
- Hasil voting bersifat rahasia dan hanya diketahui para Werewolf.

### Pseudocode (Iterasi Manual List tanpa Map)

```text
resolveWerewolfVote(daftarSuara, daftarPemain):
    validVotes = daftar suara yang dikirim Werewolf hidup
                 dengan target valid di luar kelompok Werewolf

    jika validVotes kosong:
        kembalikan NO_ATTACK

    maxCount = 0
    kandidatTeratas = list kosong

    untuk setiap pemain p di daftarPemain:
        jika p tidak hidup:
            lanjutkan

        jumlahSuara = 0
        untuk setiap suara v di validVotes:
            jika v.targetId == p.id:
                jumlahSuara = jumlahSuara + 1

        jika jumlahSuara > maxCount:
            maxCount = jumlahSuara
            kosongkan kandidatTeratas
            tambahkan p.id ke kandidatTeratas
        selain jika jumlahSuara == maxCount dan jumlahSuara > 0:
            tambahkan p.id ke kandidatTeratas

    jika ukuran kandidatTeratas != 1:
        kembalikan NO_ATTACK

    kembalikan ATTACK(kandidatTeratas[0])
```

Aturan terbuka (open rule): status apakah Penyesat boleh menjadi target yang sah harus dikonfirmasi. Frasa "di luar Werewolf" bisa berarti di luar role/kelompok Werewolf saja (Penyesat boleh dipilih), atau di luar seluruh faksi Villain (Penyesat dikecualikan). Pisahkan pengecekan kelayakan target dalam satu method kebijakan tersendiri hingga keputusan ditetapkan.

## 8. Algoritma Tanda dan Pemicu Hunter

### Aturan
- Hunter wajib memilih satu pemain hidup selain dirinya setiap malam.
- Pilihan target berlaku untuk malam tersebut dan menggantikan tanda dari malam sebelumnya.
- Hunter tidak boleh memilih dirinya sendiri.
- Jika Hunter tereliminasi, target dari pilihan malam terakhirnya otomatis menerima serangan pemicu Hunter.
- Aturan ini berlaku baik saat Hunter tereliminasi karena serangan malam maupun eksekusi Day Voting.
- Jika target sudah tereliminasi sebelum pemicu diproses, efek gagal dan tidak ada target pengganti.
- Perlindungan Guardian dapat memblokir serangan Hunter jika perlindungan masih aktif saat serangan diproses.
- Hunter tidak memilih target baru saat dirinya mati.

### Pseudocode

```text
submitHunterTarget(hunter, target):
    pastikan phase == NIGHT
    pastikan hunter.role == HUNTER
    pastikan hunter masih hidup
    pastikan target masih hidup
    pastikan target.id != hunter.id

    simpan hunter.currentNightHunterTargetId = target.id
```

Saat Hunter tereliminasi:

```text
onHunterEliminated(hunter):
    targetId = hunter.currentNightHunterTargetId

    jika targetId tidak valid (misalnya -1):
        kembalikan NO_EFFECT

    target = cariPemainById(targetId)
    jika target tidak ditemukan atau sudah tereliminasi:
        kembalikan NO_EFFECT

    masukkan ke antrean: AttackEvent(
        source = HUNTER_TRIGGER,
        targetId = targetId
    )
```

Catatan waktu eksekusi:
- Jika Hunter mati saat resolusi malam, pemicu diproses dalam antrean event malam tersebut.
- Jika Hunter mati saat Day Voting, pemicu terjadi pada resolusi siang. Perlindungan Guardian dari malam sebelumnya normalnya sudah berakhir di akhir Night. Apakah perlindungan malam sebelumnya bisa menutupi pemicu siang masih menjadi keputusan aturan yang belum final.
- Jika Hunter belum mengirim target pada malam berjalan, perilaku pastinya perlu dikonfirmasi. Fallback teknis default: tidak ada target tersimpan untuk malam itu (`-1`), sehingga tidak ada pemicu target dari malam tersebut.

## 9. Resolusi Serangan dan Perlindungan

Seluruh serangan harus melalui satu pintu masuk (entry point) yang sama:

```text
resolveAttack(attackEvent):
    target = cariPemainById(attackEvent.targetId)

    jika target tidak ditemukan atau target sudah tereliminasi:
        kembalikan INVALID_OR_ALREADY_ELIMINATED

    jika protectionService.blocks(target, attackEvent):
        catat BLOCKED
        kembalikan BLOCKED

    masukkan ke antrean: DeathEvent(target.id, attackEvent.cause)
    kembalikan ACCEPTED
```

Perlindungan Guardian memblokir seluruh serangan yang memenuhi syarat selama masih aktif. Perlindungan tidak habis setelah memblokir satu serangan.

Resolver serangan tidak boleh langsung mengubah status hidup pemain. Resolver hanya membuat `DeathEvent` dan menyerahkannya ke `DeathResolver`.

## 10. Antrean Event Kematian dan Rantai Hunter

Gunakan antrean eksplisit (misalnya `ArrayList<DeathEvent>` yang dibaca berurutan dari indeks awal) untuk memproses kematian berantai secara aman tanpa rekursi berlebih.

```text
resolveDeathEvents(initialEvents):
    antrean = salin initialEvents ke List baru
    hasilEvent = List kosong

    selama antrean tidak kosong:
        event = antrean.remove(0)
        target = cariPemainById(event.targetId)

        jika target tidak ditemukan atau sudah tereliminasi:
            lanjutkan

        jika event adalah serangan dan perlindungan aktif memblokirnya:
            catat event diblokir ke hasilEvent
            lanjutkan

        tandai target sebagai ELIMINATED
        ungkap role target sesuai aturan permainan
        catat event eliminasi ke hasilEvent

        jika target.role == HUNTER:
            hunterTargetId = target.currentNightHunterTargetId
            hunterTarget = cariPemainById(hunterTargetId)

            jika hunterTarget ditemukan dan masih hidup:
                antrean.add(
                    AttackEvent(HUNTER_TRIGGER, hunterTargetId)
                )

    kembalikan hasilEvent
```

Jika sebuah event adalah eksekusi siang (`DAY_EXECUTION`), bukan serangan, maka event tersebut tidak diblokir oleh Guardian. Guardian memblokir serangan, bukan eksekusi Day Voting. Serangan pemicu dari Hunter tetap diperiksa terhadap perlindungan yang masih aktif pada saat resolusi dijalankan.

## 11. Algoritma Day Voting

### Interaksi pemilihan suara
- Klik pertama mencatat pilihan target.
- Interaksi kedua:
  - klik target yang sama: mengunci suara;
  - klik target berbeda: mengganti target dan langsung mengunci suara.
- Suara yang sudah terkunci tidak dapat diubah lagi.
- Interaksi ketiga ditolak.
- Jika waktu habis tanpa memilih, pemain dianggap abstain.
- Timer selalu berjalan penuh sampai habis.

### Ambang batas eksekusi

Misalkan:
- `L` = jumlah pemain hidup saat voting dimulai/diselesaikan sesuai snapshot implementasi.
- `V` = jumlah suara valid non-abstain.
- `M` = jumlah suara terbanyak yang diperoleh satu target.

Syarat kuorum (Quorum):

```text
V >= ceil(L / 2)
```

Syarat konsentrasi (Concentration):

```text
M > V / 2
```

(Dalam operasi integer Java tanpa pecahan: `2 * V >= L` untuk kuorum dan `2 * M > V` untuk konsentrasi.)

Eksekusi hanya terjadi jika kedua syarat terpenuhi dan hanya ada tepat satu target dengan suara tertinggi (`M`). Perhitungan suara dilakukan dengan iterasi manual atas `List<VoteRecord>` dan `List<Player>` tanpa `Map<>`.

Contoh:
- 8 pemain hidup (`L = 8`), minimal 4 suara non-abstain (`V >= 4`).
- Distribusi suara 3-1 (`V = 4`, `M = 3`): eksekusi target dengan 3 suara (`3 > 2`).
- Distribusi suara 2-1-1 (`V = 4`, `M = 2`): tidak ada eksekusi karena 2 tidak lebih besar dari setengah dari 4.
- Distribusi suara 2-2 (`V = 4`, `M = 2`): tidak ada eksekusi karena seri.
- Kurang dari 4 suara non-abstain: tidak ada eksekusi.

Setelah eksekusi diputuskan:
1. Masukkan `DeathEvent` eksekusi ke antrean.
2. Proses pemicu Hunter jika pemain yang dieksekusi adalah Hunter.
3. Selesaikan seluruh event serangan/kematian lanjutan hingga antrean kosong.
4. Periksa kondisi kemenangan.

## 12. Otorisasi Chat

Server memvalidasi setiap pengiriman dan distribusi pesan chat:

```text
canRead(channel, player):
    PUBLIC   -> semua pemain
    WEREWOLF -> player.role == WEREWOLF
    GHOST    -> player.lifeStatus == ELIMINATED
```

```text
canWrite(channel, player, phase):
    PUBLIC   -> player masih hidup DAN phase == DAY_DISCUSSION
    WEREWOLF -> player.role == WEREWOLF DAN phase == NIGHT
    GHOST    -> player sudah tereliminasi
```

Jangan pernah mengirim (broadcast) pesan channel ke client yang tidak berhak. Public Chat dapat dibaca oleh pemain mati, tetapi hanya pemain hidup yang boleh menulis. Ghost Chat hanya untuk pemain tereliminasi. Werewolf Chat tidak dapat diakses oleh Penyesat.

## 13. Algoritma Kondisi Kemenangan

Setelah seluruh eliminasi dan efek pemicu pada satu tahap resolusi selesai diproses:

```text
checkWinCondition(daftarPemain, consecutiveFullRoundsWithoutDeath):
    livingWerewolves = hitung pemain hidup dengan role WEREWOLF
    livingVillain    = hitung pemain hidup dengan faksi VILLAIN
    livingHero       = hitung pemain hidup dengan faksi HERO

    jika livingWerewolves == 0:
        kembalikan HERO_WIN

    jika livingVillain >= livingHero:
        kembalikan VILLAIN_WIN

    jika consecutiveFullRoundsWithoutDeath >= 3:
        kembalikan DRAW

    kembalikan CONTINUE
```

Prioritas jika syarat Hero dan Villain terpenuhi secara bersamaan masih bersifat sementara dan perlu dikonfirmasi. Penghitung seri (Draw) diperbarui satu kali per putaran penuh (Night + Day), bukan setiap pergantian fase.

## 14. Pelacakan Ronde Tanpa Kematian

Di awal setiap putaran penuh (awal Night), catat jumlah pemain hidup (atau daftar ID pemain hidup). Di akhir putaran penuh (setelah Day Voting selesai), bandingkan apakah ada eliminasi yang terjadi sepanjang putaran tersebut.

- Jika tidak ada pemain yang tereliminasi sepanjang putaran penuh, tambah `consecutiveFullRoundsWithoutDeath` sebanyak 1.
- Jika ada minimal satu pemain yang tereliminasi, reset nilainya menjadi 0.
- Jika mencapai 3 putaran penuh berturut-turut tanpa kematian, kembalikan `DRAW` (kecuali kondisi kemenangan faksi sudah terpenuhi sesuai prioritas final yang disepakati).

## 15. Determinisme dan Idempotensi

- Gunakan nomor urut (`int sequenceNumber`) dari sisi server untuk setiap aksi yang diterima.
- Urutkan atau proses kelompok aksi simultan berdasarkan aturan yang eksplisit, bukan urutan kedatangan paket socket.
- Request jaringan yang duplikat tidak boleh menghasilkan suara ganda, kematian ganda, atau pesan chat ganda.
- Setiap fase memiliki `phaseId` unik (integer menaik); aksi usang dari fase sebelumnya ditolak.
- Gunakan penanganan seri yang stabil: hasil seri selalu berarti tidak ada eliminasi, tidak pernah dipilih acak.
- Pembagian role acak menggunakan `java.util.Random` dari sisi server; pengujian otomatis dapat menyuntikkan seed tetap agar hasilnya deterministik.
- Simpan log audit sederhana untuk aksi yang diterima/ditolak serta hasil resolusi guna mempermudah debugging.

## 16. Skenario Pengujian Wajib

### Guardian
- Dapat melindungi diri sendiri.
- Dapat melindungi pemain hidup lain.
- Tidak dapat mengubah pilihan setelah pilihan valid pertama terkunci.
- Tidak dapat melindungi target yang sama pada dua malam berturut-turut.
- Memblokir lebih dari satu serangan terhadap target yang sama pada malam tersebut.
- Kematian Guardian di malam yang sama tidak membatalkan perlindungan.
- Perlindungan berakhir setelah resolusi malam selesai.

### Seer dan Penyesat
- Seer tidak boleh memilih diri sendiri.
- Seer tidak boleh memilih pemain mati saat pengiriman aksi.
- Seer boleh mengulang target pada malam berturut-turut.
- Werewolf terbaca sebagai `WEREWOLF`.
- Hero terbaca sebagai `NOT_WEREWOLF`.
- Penyesat terbaca sebagai `NOT_WEREWOLF`.
- Target yang ditandai Penyesat terbaca sebagai `WEREWOLF`.
- Seer tetap menerima hasil privat meskipun Seer mati pada malam yang sama.

### Werewolf
- Setiap Werewolf hidup mendapat maksimal satu suara aktif.
- Werewolf tidak boleh menargetkan sesama Werewolf.
- Target dengan suara terbanyak terpilih.
- Suara seri menghasilkan tidak ada serangan.
- Tidak ada suara menghasilkan tidak ada serangan.
- Abstain tidak dihitung sebagai suara valid.
- Hasil voting tidak bocor ke pemain yang tidak berhak.

### Hunter
- Hunter wajib mengirim satu target setiap malam.
- Hunter tidak boleh menargetkan diri sendiri.
- Target malam sebelumnya digantikan oleh pilihan malam baru.
- Kematian Hunter memicu serangan ke target malam terakhirnya.
- Target yang sudah mati tidak menghasilkan target pengganti.
- Guardian dapat memblokir serangan Hunter selama perlindungan masih aktif.
- Kematian Hunter pada Day Voting tetap memicu serangan ke target tersimpan.

### Day Voting
- Klik pertama mencatat target.
- Klik kedua pada target sama mengunci suara.
- Klik kedua pada target berbeda mengganti target dan langsung mengunci suara.
- Interaksi ketiga ditolak.
- Timer berjalan penuh sampai selesai.
- Syarat kuorum dan syarat konsentrasi diuji secara terpisah.
- Hasil seri tidak menghasilkan eksekusi.

### Jaringan dan Privasi
- Client tidak dapat mengaku sebagai pemain lain.
- Client tidak dapat mengirim aksi di luar fase yang diizinkan.
- Client tidak dapat mengirim aksi yang tidak sesuai dengan rolenya.
- Role tersembunyi tidak bocor pada snapshot publik.
- Werewolf Chat tidak pernah sampai ke client non-Werewolf.
- Ghost Chat tidak pernah sampai ke pemain hidup.
- Public Chat dapat dibaca pemain mati, tetapi hanya bisa ditulis pemain hidup.

### Kondisi Kemenangan
- Hero menang saat seluruh Werewolf tereliminasi meskipun Penyesat masih hidup.
- Villain menang saat jumlah Villain hidup >= Hero hidup.
- Draw terjadi setelah tiga putaran penuh berturut-turut tanpa kematian.
- Pemeriksaan kemenangan baru dijalankan setelah seluruh event kematian berantai selesai diproses.
