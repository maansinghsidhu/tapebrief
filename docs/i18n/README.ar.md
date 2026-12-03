# تيب بريف: تحويل الصوت إلى نص دون اتصال

> **مسجّل صوت إلى نص دون اتصال محمي من الأعطال واستوديو ملخصات ذكاء اصطناعي محلي — صفر إعلانات، صفر حدود للدقائق، صفر جدار تسجيل دخول.**

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![Google Play](https://img.shields.io/badge/Google%20Play-TapeBrief-E84A27?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.tapebrief)
[![F-Droid](https://img.shields.io/badge/F--Droid-TapeBrief-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.tapebrief/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-TapeBrief-7FB7A6?logo=android&logoColor=111317)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.tapebrief)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1D2128?logo=github&logoColor=white)](https://github.com/maansinghsidhu/tapebrief/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D9B26F.svg)](../../LICENSE)

تيب بريف (TapeBrief) هو تطبيق أندرويد أصلي مبني بـ Kotlin + Jetpack Compose حول هوية تصميم **الشريط التناظري والاستوديو الدقيق** (`io.appfactory.tapebrief`). صُمم للمحاضرات والاجتماعات والمقابلات والمذكرات الليلية الهادئة، حيث يلتقط الصوت بموثوقية عبر خدمة أمامية تحفظ البيانات على القرص كل 5 ثوانٍ، ويفرّغ الكلام نصياً بالكامل على الجهاز، ويلخص التسجيلات الطويلة إلى ملخصات منظمة دون رفع سحابي أو اشتراكات.

---

## القدرات الأساسية: المجاني مقابل Pro

يوفر تيب بريف **تسجيلاً وتفريغاً نصياً غير محدود دون اتصال** في الفئة المجانية، ويتضمن مبدّل معاينة Pro أثناء التشغيل في **الإعدادات** حتى يمكن تجربة كل قدرات Pro مسبقاً دون حواجز دفع.

| القدرة | الفئة المجانية | فئة Pro |
| :--- | :--- | :--- |
| **مسجّل خلفي محمي من الأعطال** | خدمة أمامية (`microphone\|dataSync`) مع **حفظ على القرص كل 5 ثوانٍ** وموجة صوتية مباشرة وعلامات مرجعية زمنية | مشمول |
| **نماذج الكلام على الجهاز** | نماذج **Vosk (Kaldi)** دون اتصال عبر مركز النماذج المصنّف حسب الذاكرة + محرك **whisper.cpp** الاختياري | مشمول |
| **التشغيل ومزامنة النص** | أسطر نصية بالنقر للانتقال `[MM:SS]`، وشريط تمرير باللون الفسفوري، وعلامات مرجعية لمسية، وتخطي الصمت | مشمول |
| **البحث في الخزنة** | بحث فوري في كامل النص عبر Room **FTS** مع الانتقال للطابع الزمني | **أسئلة وأجوبة خزنة الصوت الدلالية المحلية** موثقة باستشهادات صوتية قابلة للنقر `[MM:SS]` |
| **التصدير المفتوح** | تصدير بنقرة واحدة بصيغة **Markdown (`.md`)** أو **ترجمة فرعية (`.srt`)** أو **نص (`.txt`)** أو **WAV (`.wav`)** | مشمول + **تصدير تقويم `.ics` بنقرة واحدة** لعناصر العمل |
| **ملخصات الذكاء الاصطناعي وأدوات الدراسة** | منصة تجربة محاضرة واجتماع مدمجة عند التشغيل الأول | **ملخصات ذكاء اصطناعي على الجهاز**: ملخصات تنفيذية وفصول محاضرات وبطاقات تعريفات وعناصر عمل بمواعيد استحقاق |
| **قائمة الانتظار الليلية** | تفريغ فوري أو يدوي على الجهاز | **المعالجة الدفعية الليلية أثناء الشحن فقط** للتسجيلات الطويلة |

---

## البنية ثنائية الإصدارات والخدمات

يفرض تيب بريف فصلاً صارماً وقت الترجمة البرمجية بين إصدارَي المنتج `foss` و`play`:

| الضمان | إصدار `foss` (F-Droid / IzzyOnDroid / GitHub) | إصدار `play` (Google Play) |
| :--- | :--- | :--- |
| **الوصول إلى الإنترنت / الشبكة** | التقاط الصوت والتفريغ النصي دون اتصال 100%؛ يُستخدم `INTERNET` فقط لتنزيلات نماذج الكلام الصريحة التي يبدأها المستخدم | نفس الصوت/التفريغ دون اتصال؛ شبكة اختيارية لتنزيلات النماذج وGoogle Credential Manager والمزامنة السحابية |
| **التحليلات والإعلانات والمتتبعات** | صفر إعلانات، صفر تحليلات، صفر قياسات عن بُعد | صفر إعلانات، صفر حزم SDK إعلانية خارجية |
| **الخلفية ومستأجر المصادقة** | لا يوجد | مستأجر Firebase Auth معزول (`tapebrief-a4gqx`) وقاعدة Firestore مسماة (`tapebrief`) وفوترة واشتراكات Google Play |
| **الثنائيات المملوكة / GMS** | صفر خدمات Play، صفر Firebase، صفر حزم SDK مملوكة | Google Credential Manager وFirebase Auth/Sync معزولة بصرامة تحت `src/play/` |
| **بناءات قابلة لإعادة الإنتاج** | استبعاد `dependenciesInfo`؛ مستودعات Maven Central وGoogle Maven فقط | إضافة `google-services` الشرطية مع تراجع تلقائي إلى المعاينة المحلية عند عدم التهيئة |

---

## مزايا أندرويد الأصلية

- **لوحة الإعدادات السريعة (`InstantMemoTileService`)**: أضف *مذكرة خاصة فورية* إلى شريط الإشعارات لتشغيل المسجّل المحمي من الأعطال بنقرة واحدة، حتى من شاشة القفل.
- **إجراءات إشعار التسجيل المستمر (`RecorderService`)**: نفّذ إجراء **`+ علامة مرجعية`** أو **`إيقاف مؤقت` / `استئناف`** أو **`إيقاف`** مباشرة من إشعار التسجيل الدائم دون تبديل التطبيقات.
- **ودجت الشاشة الرئيسية Jetpack Glance (`BriefBoardWidgetReceiver`)**: تعرض *لوحة الملخصات* أحدث الأشرطة وعناصر العمل المعلقة في بطاقة استوديو داكنة على شاشتك الرئيسية.
- **اختصارات التطبيق الثابتة (`shortcuts.xml`)**: اضغط مطولاً على أيقونة المشغّل لفتح *مذكرة خاصة جديدة* أو *اسأل خزنة الصوت*.
- **هدف مشاركة الصوت في أندرويد (`ACTION_SEND` / `ACTION_VIEW`)**: شارك أو افتح ملفات `audio/*` مباشرة من مدير الملفات أو المذكرات الصوتية أو تطبيقات المراسلة داخل تيب بريف للتفريغ والتلخيص دون اتصال.

---

## البناء من المصدر

يتطلب **JDK 17** و**Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# بناء ملف APK للتصحيح مفتوح المصدر FOSS بنسبة 100% (صفر خدمات Play / Firebase)
./gradlew assembleFossDebug

# تشغيل اختبارات الوحدة المحلية JVM وRobolectric/Compose لإصدار FOSS
./gradlew testFossDebugUnitTest

# بناء ملف APK للتصحيح لإصدار Google Play (يتراجع تلقائياً للمعاينة المحلية إذا غاب google-services.json)
./gradlew assemblePlayDebug
```

لتشغيل التحليل الساكن الكامل وفحص التنسيق وبوابة جودة الاختبارات:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## الترخيص

تيب بريف مرخّص بموجب [رخصة Apache، الإصدار 2.0](../../LICENSE).