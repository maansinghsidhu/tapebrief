# TapeBrief: Offline Voice Text

> **Çökmeye dayanıklı çevrimdışı sesten metne kaydedici ve yerel yapay zeka özet stüdyosu — sıfır reklam, sıfır dakika kotası, sıfır giriş zorunluluğu.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-TapeBrief-E84A27?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.tapebrief)
[![F-Droid](https://img.shields.io/badge/F--Droid-TapeBrief-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.tapebrief/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-TapeBrief-7FB7A6?logo=android&logoColor=111317)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.tapebrief)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1D2128?logo=github&logoColor=white)](https://github.com/maansinghsidhu/tapebrief/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D9B26F.svg)](../../LICENSE)

TapeBrief, **Analog Kaset ve Hassas Stüdyo** tasarım kimliği (`io.appfactory.tapebrief`) üzerine inşa edilmiş yerel bir Kotlin + Jetpack Compose Android uygulamasıdır. Dersler, toplantılar, röportajlar ve sessiz gece notları için tasarlanan uygulama; sesi her 5 saniyede bir diske yazan bir ön plan hizmetiyle güvenilir biçimde kaydeder, dökümü tamamen cihaz üzerinde çıkarır ve uzun kayıtları bulut yüklemesi ya da abonelik olmadan yapılandırılmış özetlere dönüştürür.

---

## Temel Yetenekler: Ücretsiz ve Pro

TapeBrief, ücretsiz katmanda **sınırsız kayıt ve çevrimdışı döküm** sunar; ayrıca **Ayarlar** içinde çalışma zamanında değiştirilebilen bir Pro önizleme anahtarı içerir, böylece her Pro özelliği ödeme duvarı olmadan önceden test edilebilir.

| Yetenek | Ücretsiz Katman | Pro Katmanı |
| :--- | :--- | :--- |
| **Çökmeye Dayanıklı Arka Plan Kaydedici** | **5 sn disk yazımı**, canlı dalga biçimi ve zaman damgalı yer imleriyle ForegroundService (`microphone\|dataSync`) | Dahil |
| **Cihaz İçi Konuşma Modelleri** | RAM katmanlı Model Merkezi üzerinden **Vosk (Kaldi)** çevrimdışı modelleri + isteğe bağlı **whisper.cpp** motoru | Dahil |
| **Oynatma ve Döküm Eşitlemesi** | Dokun-atla `[MM:SS]` döküm satırları, fosfor-turkuaz oynatma kaydırıcısı, dokunsal yer imi çentikleri ve sessizliği atlama | Dahil |
| **Kasa Araması** | Zaman damgası atlamalı anında Room **FTS** tam metin anahtar kelime araması | Tıklanabilir `[MM:SS]` ses alıntılarına dayalı **Yerel Anlamsal Ses Kasası Soru-Cevap** |
| **Açık Dışa Aktarımlar** | **Markdown (`.md`)**, **Altyazı (`.srt`)**, **Metin (`.txt`)** veya **WAV (`.wav`)** olarak tek dokunuşla dışa aktarma | Dahil + yapılacak işler için **tek dokunuşla `.ics` takvim dışa aktarımı** |
| **Yapay Zeka Özetleri ve Çalışma Araçları** | İlk açılışta yerleşik demo ders ve toplantı tezgahı | **Cihaz İçi Yapay Zeka Özetleri**: yönetici özetleri, ders bölümleri, anahtar tanım bilgi kartları ve tarihli yapılacak işler |
| **Gece Sırası** | Cihaz içi anında veya manuel döküm | Uzun kayıtlar için **Gece Yalnızca Şarjda Toplu İşlem** |

---

## Çift Sürüm (Dual-Flavor) Mimarisi ve Hizmetler

TapeBrief, `foss` ve `play` ürün sürümleri arasında katı derleme zamanı ayrımı uygular:

| Güvence | `foss` Sürümü (F-Droid / IzzyOnDroid / GitHub) | `play` Sürümü (Google Play) |
| :--- | :--- | :--- |
| **İnternet / Ağ Erişimi** | Ses yakalama ve döküm %100 çevrimdışıdır; `INTERNET` yalnızca kullanıcının açıkça başlattığı konuşma modeli indirmeleri için kullanılır | Aynı çevrimdışı ses/döküm; model indirmeleri, Google Credential Manager ve bulut eşitleme için isteğe bağlı ağ |
| **Analiz, Reklam ve İzleyiciler** | Sıfır reklam, sıfır analiz, sıfır telemetri | Sıfır reklam, sıfır üçüncü taraf reklam SDK'sı |
| **Arka Uç ve Kimlik Doğrulama Kiracısı** | Yok | Yalıtılmış Firebase Auth kiracısı (`tapebrief-a4gqx`), Adlandırılmış Firestore DB (`tapebrief`) ve Google Play Faturalandırma / Abonelikler |
| **Tescilli İkili Dosyalar / GMS** | Sıfır Play Hizmeti, sıfır Firebase, sıfır tescilli SDK | Google Credential Manager ve Firebase Auth/Sync kesin biçimde `src/play/` altında yalıtılmıştır |
| **Tekrarlanabilir Derlemeler** | `dependenciesInfo` hariç tutulmuştur; yalnızca Maven Central ve Google Maven | Yapılandırılmadığında otomatik Yerel Önizleme yedeğine sahip koşullu `google-services` eklentisi |

---

## Yerel Android Süper Güçleri

- **Hızlı Ayarlar Kartı (`InstantMemoTileService`)**: Kilit ekranından bile çökmeye dayanıklı kaydediciyi tek dokunuşla başlatmak için bildirim panelinize *Anında Özel Not* ekleyin.
- **Sürekli Kayıt Bildirimi Eylemleri (`RecorderService`)**: Uygulamalar arasında geçiş yapmadan kalıcı kayıt bildiriminden doğrudan **`+ Yer İmi`**, **`Duraklat` / `Sürdür`** veya **`Durdur`** eylemini kullanın.
- **Jetpack Glance Ana Ekran Widget'ı (`BriefBoardWidgetReceiver`)**: *Özet Panosu*, ana ekranınızdaki obsidyen stüdyo kartında son kasetleri ve bekleyen görevleri gösterir.
- **Statik Uygulama Kısayolları (`shortcuts.xml`)**: *Yeni özel sesli not* veya *Ses Kasasına sor* için başlatıcı simgesine uzun basın.
- **Android Ses Paylaşım Hedefi (`ACTION_SEND` / `ACTION_VIEW`)**: Çevrimdışı döküm ve özetleme için `audio/*` dosyalarını doğrudan dosya yöneticilerinden, sesli notlardan veya mesajlaşma uygulamalarından TapeBrief'e paylaşın ya da açın.

---

## Kaynaktan Derleme

**JDK 17** ve **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`) gerektirir.

```bash
# %100 açık kaynaklı FOSS hata ayıklama APK'sını derle (sıfır Play Hizmeti / Firebase)
./gradlew assembleFossDebug

# FOSS için yerel JVM ve Robolectric/Compose birim testlerini çalıştır
./gradlew testFossDebugUnitTest

# Google Play sürümü hata ayıklama APK'sını derle (google-services.json yoksa otomatik olarak Yerel Önizleme'ye döner)
./gradlew assemblePlayDebug
```

Tam statik analiz, biçimlendirme ve test kalite kapısını çalıştırmak için:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Lisans

TapeBrief, [Apache License, Version 2.0](../../LICENSE) kapsamında lisanslanmıştır.
