# टेपब्रीफ: ऑफ़लाइन वॉइस टेक्स्ट

> **क्रैश-सुरक्षित ऑफ़लाइन वॉइस-टू-टेक्स्ट रिकॉर्डर और स्थानीय AI ब्रीफ स्टूडियो — शून्य विज्ञापन, शून्य मिनट सीमा, शून्य लॉगिन दीवार।**

> **भाषाएँ:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-TapeBrief-E84A27?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.tapebrief)
[![F-Droid](https://img.shields.io/badge/F--Droid-TapeBrief-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.tapebrief/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-TapeBrief-7FB7A6?logo=android&logoColor=111317)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.tapebrief)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1D2128?logo=github&logoColor=white)](https://github.com/maansinghsidhu/tapebrief/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D9B26F.svg)](../../LICENSE)

टेपब्रीफ (TapeBrief) एक नेटिव Kotlin + Jetpack Compose Android ऐप है जिसे **एनालॉग टेप और प्रिसिजन स्टूडियो** डिज़ाइन पहचान (`io.appfactory.tapebrief`) के इर्द-गिर्द तैयार किया गया है। लेक्चर, मीटिंग, इंटरव्यू और शांत देर रात के मेमो के लिए निर्मित, यह हर 5 सेकंड में डिस्क पर सहेजने वाली फ़ोरग्राउंड सेवा के माध्यम से भरोसेमंद ढंग से ऑडियो रिकॉर्ड करता है, पूरी तरह डिवाइस पर ट्रांसक्राइब करता है, और बिना क्लाउड अपलोड या सदस्यता के लंबी रिकॉर्डिंग को संरचित ब्रीफ में बदलता है।

---

## मुख्य क्षमताएँ: मुफ़्त बनाम प्रो

टेपब्रीफ मुफ़्त टियर में **असीमित रिकॉर्डिंग और ऑफ़लाइन ट्रांसक्रिप्शन** प्रदान करता है और **सेटिंग्स** में एक रनटाइम प्रो प्रीव्यू स्विचर शामिल करता है ताकि बिना किसी पेवॉल के हर प्रो क्षमता को पहले से आज़माया जा सके।

| क्षमता | मुफ़्त टियर | प्रो टियर |
| :--- | :--- | :--- |
| **क्रैश-सुरक्षित बैकग्राउंड रिकॉर्डर** | **5s डिस्क फ़्लश**, लाइव वेवफ़ॉर्म और टाइमस्टैम्प्ड बुकमार्क के साथ ForegroundService (`microphone\|dataSync`) | शामिल |
| **ऑन-डिवाइस स्पीच मॉडल** | RAM-आधारित मॉडल हब के माध्यम से **Vosk (Kaldi)** ऑफ़लाइन मॉडल + वैकल्पिक **whisper.cpp** इंजन | शामिल |
| **प्लेबैक व ट्रांसक्रिप्ट सिंक** | टैप-टू-सीक `[MM:SS]` ट्रांसक्रिप्ट पंक्तियाँ, फ़ॉस्फ़ोर-टील प्लेहेड स्क्रबर, हैप्टिक बुकमार्क और सन्नाटा छोड़ना | शामिल |
| **वॉल्ट खोज** | टाइमस्टैम्प जंप के साथ त्वरित Room **FTS** पूर्ण-पाठ कीवर्ड खोज | क्लिक करने योग्य `[MM:SS]` ऑडियो उद्धरणों पर आधारित **स्थानीय सिमेंटिक वॉइस वॉल्ट प्रश्नोत्तर** |
| **ओपन एक्सपोर्ट** | **Markdown (`.md`)**, **Subtitles (`.srt`)**, **Text (`.txt`)**, या **WAV (`.wav`)** के रूप में 1-टैप एक्सपोर्ट | शामिल + एक्शन आइटम के लिए **1-टैप `.ics` कैलेंडर एक्सपोर्ट** |
| **AI ब्रीफ और अध्ययन टूल** | पहली बार लॉन्च पर अंतर्निहित डेमो लेक्चर और मीटिंग बेंच | **ऑन-डिवाइस AI ब्रीफ**: कार्यकारी सारांश, लेक्चर अध्याय, मुख्य परिभाषा फ़्लैशकार्ड और नियत तिथि वाले एक्शन आइटम |
| **रात भर की कतार** | तत्काल या मैनुअल ऑन-डिवाइस ट्रांसक्रिप्शन | लंबी रिकॉर्डिंग के लिए **रात भर केवल-चार्जिंग बैचिंग** |

---

## डुअल-फ़्लेवर आर्किटेक्चर और सेवाएँ

टेपब्रीफ अपने `foss` और `play` उत्पाद फ़्लेवर के बीच सख्त कंपाइल-टाइम पृथक्करण लागू करता है:

| गारंटी | `foss` फ़्लेवर (F-Droid / IzzyOnDroid / GitHub) | `play` फ़्लेवर (Google Play) |
| :--- | :--- | :--- |
| **इंटरनेट / नेटवर्क एक्सेस** | ऑडियो कैप्चर और ट्रांसक्रिप्शन 100% ऑफ़लाइन हैं; `INTERNET` का उपयोग केवल उपयोगकर्ता द्वारा शुरू किए गए स्पष्ट स्पीच मॉडल डाउनलोड के लिए होता है | वही ऑफ़लाइन ऑडियो/ट्रांसक्रिप्शन; मॉडल डाउनलोड, Google Credential Manager और क्लाउड सिंक के लिए वैकल्पिक नेटवर्क |
| **एनालिटिक्स, विज्ञापन और ट्रैकर** | शून्य विज्ञापन, शून्य एनालिटिक्स, शून्य टेलीमेट्री | शून्य विज्ञापन, शून्य तृतीय-पक्ष विज्ञापन SDK |
| **बैकएंड व प्रमाणीकरण टेनेंट** | कोई नहीं | पृथक Firebase Auth टेनेंट (`tapebrief-a4gqx`), नामित Firestore DB (`tapebrief`), और Google Play बिलिंग / सदस्यताएं |
| **मालिकाना बाइनरी / GMS** | शून्य Play Services, शून्य Firebase, शून्य मालिकाना SDK | Google Credential Manager और Firebase Auth/Sync सख्ती से `src/play/` के अंतर्गत पृथक |
| **पुनः निर्माण योग्य बिल्ड** | `dependenciesInfo` बहिष्कृत; केवल Maven Central और Google Maven | अनप्रोविजन्ड होने पर स्वचालित स्थानीय प्रीव्यू फ़ॉलबैक के साथ सशर्त `google-services` प्लगइन |

---

## नेटिव Android सुपरपावर

- **क्विक सेटिंग्स टाइल (`InstantMemoTileService`)**: लॉकस्क्रीन से भी एक टैप में क्रैश-सुरक्षित रिकॉर्डर लॉन्च करने के लिए अपनी नोटिफ़िकेशन शेड में *त्वरित निजी मेमो* जोड़ें।
- **चालू रिकॉर्डिंग नोटिफ़िकेशन क्रियाएँ (`RecorderService`)**: ऐप स्विच किए बिना स्थायी रिकॉर्डिंग नोटिफ़िकेशन से सीधे **`+ बुकमार्क`**, **`रोकें` / `जारी रखें`**, या **`रोकें व सहेजें`** क्रिया करें।
- **Jetpack Glance होम-स्क्रीन विजेट (`BriefBoardWidgetReceiver`)**: *ब्रीफ बोर्ड* आपकी होम स्क्रीन पर एक ऑब्सीडियन स्टूडियो कार्ड में हाल के टेप और लंबित एक्शन आइटम दिखाता है।
- **स्टैटिक ऐप शॉर्टकट (`shortcuts.xml`)**: *नया निजी मेमो* या *वॉइस वॉल्ट से पूछें* के लिए लॉन्चर आइकन को दबाकर रखें।
- **Android ऑडियो शेयर लक्ष्य (`ACTION_SEND` / `ACTION_VIEW`)**: ऑफ़लाइन ट्रांसक्रिप्शन और ब्रीफिंग के लिए फ़ाइलों, वॉइस मेमो या मैसेजिंग ऐप से सीधे `audio/*` फ़ाइलें टेपब्रीफ में साझा करें या खोलें।

---

## स्रोत से बिल्ड करें

इसके लिए **JDK 17** और **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`) आवश्यक है।

```bash
# 100% ओपन-सोर्स FOSS डीबग APK बनाएं (शून्य Play Services / Firebase)
./gradlew assembleFossDebug

# FOSS के लिए स्थानीय JVM और Robolectric/Compose यूनिट टेस्ट चलाएं
./gradlew testFossDebugUnitTest

# Google Play फ़्लेवर डीबग APK बनाएं (google-services.json न होने पर स्वतः स्थानीय प्रीव्यू पर जाता है)
./gradlew assemblePlayDebug
```

पूर्ण स्टैटिक विश्लेषण, फ़ॉर्मेटिंग और परीक्षण गुणवत्ता गेट चलाने के लिए:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## लाइसेंस

टेपब्रीफ [Apache License, Version 2.0](../../LICENSE) के अंतर्गत लाइसेंस प्राप्त है।