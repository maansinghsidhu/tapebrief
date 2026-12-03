# TapeBrief: Teks Suara Offline

> **Perekam suara-ke-teks offline tahan-crash dan studio ringkasan AI lokal — nol iklan, nol batas menit, nol dinding login.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-TapeBrief-E84A27?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.tapebrief)
[![F-Droid](https://img.shields.io/badge/F--Droid-TapeBrief-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.tapebrief/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-TapeBrief-7FB7A6?logo=android&logoColor=111317)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.tapebrief)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1D2128?logo=github&logoColor=white)](https://github.com/maansinghsidhu/tapebrief/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D9B26F.svg)](../../LICENSE)

TapeBrief adalah aplikasi Android Kotlin + Jetpack Compose native yang dirancang dengan identitas desain **Analog Tape & Precision Studio** (`io.appfactory.tapebrief`). Dibangun untuk kuliah, rapat, wawancara, dan memo larut malam yang tenang, aplikasi ini merekam audio secara andal melalui layanan latar depan yang menyimpan ke disk setiap 5 detik, mentranskripsi sepenuhnya di perangkat, dan menyarikan rekaman panjang menjadi ringkasan terstruktur tanpa unggahan cloud atau langganan.

---

## Kemampuan Utama: Gratis vs. Pro

TapeBrief menyediakan **perekaman dan transkripsi offline tanpa batas** di tingkat gratis serta menyertakan pengalih pratinjau Pro saat runtime di **Pengaturan** sehingga setiap kemampuan Pro dapat diuji sejak awal tanpa paywall.

| Kemampuan | Tingkat Gratis | Tingkat Pro |
| :--- | :--- | :--- |
| **Perekam Latar Belakang Tahan-Crash** | ForegroundService (`microphone\|dataSync`) dengan **simpan disk 5 dtk**, bentuk gelombang langsung & penanda berstempel waktu | Termasuk |
| **Model Suara di Perangkat** | Model offline **Vosk (Kaldi)** melalui Pusat Model bertingkat RAM + mesin opsional **whisper.cpp** | Termasuk |
| **Pemutaran & Sinkronisasi Transkrip** | Baris transkrip ketuk-untuk-lompat `[MM:SS]`, penggeser posisi putar phosphor-teal, penanda haptik & lewati hening | Termasuk |
| **Pencarian Brankas** | Pencarian kata kunci teks penuh Room **FTS** instan dengan lompat stempel waktu | **Tanya Jawab Brankas Suara Semantik Lokal** berbasis kutipan audio `[MM:SS]` yang dapat diklik |
| **Ekspor Terbuka** | Ekspor 1-ketuk sebagai **Markdown (`.md`)**, **Takarir (`.srt`)**, **Teks (`.txt`)**, atau **WAV (`.wav`)** | Termasuk + **ekspor kalender `.ics` 1-ketuk** untuk tugas tindakan |
| **Ringkasan AI & Alat Belajar** | Meja uji kuliah & rapat demo bawaan saat peluncuran pertama | **Ringkasan AI di Perangkat**: ringkasan eksekutif, bab kuliah, kartu flash definisi penting & tugas tindakan bertenggat |
| **Antrean Semalaman** | Transkripsi di perangkat langsung atau manual | **Pemrosesan Batch Khusus Pengisian Daya Semalaman** untuk rekaman panjang |

---

## Arsitektur & Layanan Dual-Flavor

TapeBrief menerapkan pemisahan ketat saat kompilasi antara varian produk `foss` dan `play`:

| Jaminan | Varian `foss` (F-Droid / IzzyOnDroid / GitHub) | Varian `play` (Google Play) |
| :--- | :--- | :--- |
| **Akses Internet / Jaringan** | Perekaman audio & transkripsi 100% offline; `INTERNET` hanya digunakan untuk unduhan model suara yang dimulai secara eksplisit oleh pengguna | Audio/transkripsi offline yang sama; jaringan opsional untuk unduhan model, Google Credential Manager, dan sinkronisasi cloud |
| **Analitik, Iklan & Pelacak** | Nol iklan, nol analitik, nol telemetri | Nol iklan, nol SDK iklan pihak ketiga |
| **Backend & Tenant Auth** | Tidak ada | Tenant Firebase Auth terisolasi (`tapebrief-a4gqx`), DB Firestore bernama (`tapebrief`), dan Google Play Billing / Langganan |
| **Biner Berpemilik / GMS** | Nol Layanan Play, nol Firebase, nol SDK berpemilik | Google Credential Manager & Firebase Auth/Sync terisolasi ketat di bawah `src/play/` |
| **Build Reproducible** | `dependenciesInfo` dikecualikan; hanya Maven Central & Google Maven | Plugin `google-services` kondisional dengan fallback Pratinjau Lokal otomatis saat tidak terkonfigurasi |

---

## Ekstra Android Native

- **Ubin Pengaturan Cepat (`InstantMemoTileService`)**: Tambahkan *Memo Privat Instan* ke panel notifikasi untuk meluncurkan perekam tahan-crash dalam satu ketukan, bahkan dari layar kunci.
- **Tindakan Notifikasi Perekaman Berkelanjutan (`RecorderService`)**: Lakukan tindakan **`+ Penanda`**, **`Jeda` / `Lanjutkan`**, atau **`Hentikan`** langsung dari notifikasi perekaman persisten tanpa berpindah aplikasi.
- **Widget Layar Beranda Glance (`BriefBoardWidgetReceiver`)**: *Papan Ringkasan* menampilkan pita terbaru dan tugas tindakan tertunda dalam kartu studio obsidian di layar beranda Anda.
- **Pintasan Aplikasi Statis (`shortcuts.xml`)**: Tekan lama ikon peluncur untuk *Memo privat baru* atau *Tanya Brankas Suara*.
- **Target Berbagi Audio Android (`ACTION_SEND` / `ACTION_VIEW`)**: Bagikan atau buka file `audio/*` langsung dari pengelola file, memo suara, atau aplikasi pesan ke TapeBrief untuk transkripsi offline dan pembuatan ringkasan.

---

## Bangun dari Kode Sumber

Memerlukan **JDK 17** dan **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Bangun APK debug FOSS 100% sumber terbuka (nol Layanan Play / Firebase)
./gradlew assembleFossDebug

# Jalankan pengujian unit JVM & Robolectric/Compose lokal untuk FOSS
./gradlew testFossDebugUnitTest

# Bangun APK debug varian Google Play (otomatis beralih ke Pratinjau Lokal jika google-services.json tidak ada)
./gradlew assemblePlayDebug
```

Untuk menjalankan pemeriksaan analisis statis, pemformatan, dan gerbang kualitas pengujian lengkap:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Lisensi

TapeBrief dilisensikan di bawah [Apache License, Version 2.0](../../LICENSE).