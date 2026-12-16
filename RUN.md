# Compile & Run - Werewolf: Hollow Night

Jalankan perintah berikut dari folder root repository.

## Compile

**Windows (PowerShell):**

```powershell
New-Item -ItemType Directory -Force -Path bin | Out-Null
$files = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp "lib/*" -d bin $files
```

**Windows (CMD):**

```cmd
if not exist bin mkdir bin
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -cp "lib/*" -d bin @sources.txt
del sources.txt
```

**Linux / macOS:**

```bash
mkdir -p bin
javac -encoding UTF-8 -cp "lib/*" -d bin $(find src -name "*.java")
```

## Run

### Client / GUI (`Main`)

**Windows (PowerShell / CMD):**

```powershell
java -cp "bin;lib/*;resources" Main
```

**Linux / macOS:**

```bash
java -cp "bin:lib/*:resources" Main
```

### Dedicated Server (`ServerMain`)

**Windows (PowerShell / CMD):**

```powershell
java -cp "bin;lib/*;resources" ServerMain
```

**Linux / macOS:**

```bash
java -cp "bin:lib/*:resources" ServerMain
```

Tambahkan argumen port di akhir perintah jika ingin menggunakan port selain default `5000` (contoh: `ServerMain 5000`).
