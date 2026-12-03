# TapeBrief — Kebijakan Privasi

**Terakhir Diperbarui:** 2026-12-02 · **ID Paket:** `io.appfactory.tapebrief`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Perekaman Audio & Transkripsi di Perangkat
Semua perekaman mikrofon, penyimpanan disk PCM tahan-crash setiap 5 detik, analisis bentuk gelombang, dan transkripsi suara Vosk (Kaldi) atau opsional `whisper.cpp` berjalan **100% secara lokal di perangkat Anda**. TapeBrief tidak pernah mengunggah rekaman audio mentah.

## 2. Nol Iklan & Nol Pelacak
TapeBrief tidak berisi **SDK periklanan**, **analitik perilaku**, dan **pustaka pelacakan pihak ketiga**.

## 3. Mode Offline Sumber Terbuka (Varian `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) berisi nol Layanan Google Play, nol SDK Firebase, dan nol akun pengguna. Akses jaringan (`INTERNET`) hanya digunakan ketika Anda secara eksplisit memilih untuk mengunduh model suara offline di Pusat Model.

## 4. Sinkronisasi Cloud Opsional & BYOK Gemini (Varian `play`)
Masuk ke akun bersifat opsional sepenuhnya. Jika Anda memilih masuk dengan Google atau Email di build Google Play, hanya teks transkrip, penanda, dan ringkasan AI Anda yang dicadangkan ke ruang kerja cloud TapeBrief Anda yang terisolasi (basis data Firestore `tapebrief`) saat Anda mengetuk **Sinkronkan Sekarang**. File audio mentah tetap berada secara ketat di perangkat Anda. Jika Anda mengaktifkan penyempurnaan ringkasan Gemini BYOK opsional dengan kunci API Anda sendiri, kutipan transkrip dikirim langsung ke Gemini API.

## 5. Kontrol Penyimpanan Lokal & Portabilitas Data
Anda tetap memiliki kendali penuh atas data Anda setiap saat:
- Ekspor transkrip, penanda, dan ringkasan sebagai **Markdown (`.md`)**, **Takarir (`.srt`)**, **Teks Biasa (`.txt`)**, **WAV (`.wav`)**, **Acara Kalender (`.ics`)**, atau **Cadangan Studio JSON (`.json`)** portabel.
- Bersihkan file sementara ekspor dan impor dalam satu ketukan dari **Pengaturan**.
- Hapus permanen akun cloud dan cadangan tersinkronisasi Anda langsung di dalam **Pengaturan** tanpa menyentuh rekaman lokal di perangkat.

## 6. Pemberitahuan Persetujuan Perekaman
Anda bertanggung jawab untuk mematuhi hukum persetujuan perekaman dan privasi setempat yang berlaku saat merekam kuliah, rapat, atau percakapan.