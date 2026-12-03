# TapeBrief — Gizlilik Politikası

**Son Güncelleme:** 2026-12-02 · **Paket Kimliği:** `io.appfactory.tapebrief`

> **Diller:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | **Türkçe** | [العربية](PRIVACY_POLICY.ar.md)

## 1. Cihaz İçi Ses Yakalama ve Döküm
Tüm mikrofon kaydı, 5 saniyelik çökmeye dayanıklı PCM disk yazımları, dalga biçimi analizi ve Vosk (Kaldi) veya isteğe bağlı `whisper.cpp` konuşma dökümü **cihazınızda %100 yerel olarak** çalışır. TapeBrief ham ses kayıtlarını asla yüklemez.

## 2. Sıfır Reklam ve Sıfır İzleyici
TapeBrief **hiçbir reklam SDK'sı**, **hiçbir davranışsal analiz** ve **hiçbir üçüncü taraf izleme kütüphanesi** içermez.

## 3. Açık Kaynak Çevrimdışı Mod (`foss` Sürümü)
Açık kaynaklı `foss` derlemesi (F-Droid, IzzyOnDroid ve GitHub Releases üzerinden dağıtılır) sıfır Google Play Hizmeti, sıfır Firebase SDK'sı ve sıfır kullanıcı hesabı içerir. Ağ erişimi (`INTERNET`) yalnızca Model Merkezi'nde açıkça bir çevrimdışı konuşma modeli indirmeyi seçtiğinizde kullanılır.

## 4. İsteğe Bağlı Bulut Eşitleme ve BYOK Gemini (`play` Sürümü)
Hesap girişi tamamen isteğe bağlıdır. Google Play derlemesinde Google veya E-posta ile giriş yapmayı seçerseniz, **Şimdi Eşitle** düğmesine dokunduğunuzda yalnızca döküm metniniz, yer imleriniz ve yapay zeka özetleriniz yalıtılmış TapeBrief bulut çalışma alanınıza (`tapebrief` Firestore veritabanı) yedeklenir. Ham ses dosyaları kesinlikle cihazınızda kalır. Kendi API anahtarınızla isteğe bağlı BYOK Gemini özet iyileştirmesini etkinleştirirseniz, döküm alıntıları doğrudan Gemini API'ye gönderilir.

## 5. Yerel Depolama Kontrolü ve Veri Taşınabilirliği
Verileriniz üzerindeki tam kontrol her zaman sizdedir:
- Dökümleri, yer imlerini ve özetleri **Markdown (`.md`)**, **Altyazı (`.srt`)**, **Düz Metin (`.txt`)**, **WAV (`.wav`)**, **Takvim Etkinlikleri (`.ics`)** veya taşınabilir **JSON Stüdyo Yedekleri (`.json`)** olarak dışa aktarın.
- Geçici dışa aktarma ve içe aktarma dosyalarını **Ayarlar** içinden tek dokunuşla temizleyin.
- Cihazdaki yerel kayıtlara dokunmadan bulut hesabınızı ve eşitlenmiş yedeklerinizi doğrudan **Ayarlar** içinden kalıcı olarak silin.

## 6. Kayıt Onayı Bildirimi
Dersleri, toplantıları veya konuşmaları kaydederken yürürlükteki yerel kayıt onayı ve gizlilik yasalarına uymaktan siz sorumlusunuz.
