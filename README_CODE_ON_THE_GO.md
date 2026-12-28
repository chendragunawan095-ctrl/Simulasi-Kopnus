# Panduan Build di Code on the Go v26.51

Proyek **Simulasi Kredit Kopnus** sudah dioptimalkan agar ringan dan cepat dibangun langsung di HP menggunakan **Code on the Go v26.51** (`org.appdevforall.codeonthego`):

- Seluruh dependensi cloud/jaringan yang tidak dipakai (Firebase, Retrofit, OkHttp, Moshi) sudah dinonaktifkan sehingga **sinkronisasi jauh lebih cepat**, **hemat kuota**, dan **ukuran APK lebih kecil**.
- `gradle.properties` sudah disesuaikan ke `-Xmx2g`, `workers.max=2`, dan strategi kompiler Kotlin `in-process` agar ramah RAM HP.
- Arsitektur **32-bit dan 64-bit** (`armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64`) sudah aktif.

## 1. Membuka Proyek di Code on the Go v26.51

1. Push proyek ini ke GitHub (`chendragunawan095-ctrl/Simulasi-Kopnus`).
2. Di **Code on the Go v26.51**, pilih **Clone Repository** (atau ekstrak ZIP proyek ke folder `CodeOnTheGoProjects/`).
3. Buka proyek tersebut, lalu biarkan **Gradle Sync** berjalan sampai selesai (pastikan koneksi internet aktif pada sync pertama untuk mengunduh Room, CameraX, ML Kit OCR, dan ZXing).

## 2. Siapkan Keystore Sebelum Build Pertama

Karena `debug.keystore` diabaikan oleh `.gitignore`, jalankan perintah ini **sekali** di terminal bawaan Code on the Go di dalam folder proyek:

```bash
base64 -d debug.keystore.base64 > debug.keystore
```

Jika file `debug.keystore.base64` tidak ada, buat *debug keystore* baru:

```bash
keytool -genkeypair -noprompt -keystore debug.keystore \
  -storepass android -alias androiddebugkey -keypass android \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"
```

## 3. Penyesuaian Jika Muncul Pesan Versi SDK / Kotlin di CoGo v26.51

Toolchain bawaan Code on the Go v26.51 mendukung Gradle hingga **9.6.1**, AGP hingga **9.3.1**, dan Kotlin bawaan **2.3.21**. Proyek ini memakai Gradle `9.3.1` dan AGP `9.1.1` (sudah cocok).

Jika muncul pesan *SDK 37 belum terinstal* atau ketidakcocokan versi Kotlin di perangkat Anda:

1. **Ubah `compileSdk` & `targetSdk` di `app/build.gradle.kts`** dari `37` ke `36` (sesuai SDK yang terinstal di CoGo):
   ```kotlin
   compileSdk = 36
   defaultConfig {
     targetSdk = 36
   }
   ```
2. **Jika versi Kotlin `2.4.21` ditolak**, ubah di `gradle/libs.versions.toml`:
   - `kotlin = "2.3.21"` (gunakan versi bawaan CoGo v26.51)
   - Pastikan versi `googleDevtoolsKsp` sesuai dengan Kotlin `2.3.x`.

## 4. Build APK Siap Instal

- Untuk **APK langsung instal**: tekan tombol **Build / Run** di Code on the Go, atau jalankan:
  ```bash
  ./gradlew :app:assembleDebug
  ```
  Hasil APK ada di:
  `app/build/outputs/apk/debug/app-debug.apk`

- Untuk **APK rilis (keystore pribadi)**, buat dulu file `my-upload-key.jks` dengan `keytool`, lalu jalankan:
  ```bash
  export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
  export STORE_PASSWORD="password_keystore_anda"
  export KEY_PASSWORD="password_key_anda"
  ./gradlew :app:assembleRelease
  ```
  Hasil APK rilis ada di:
  `app/build/outputs/apk/release/app-release.apk`
