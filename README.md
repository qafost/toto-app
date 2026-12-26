# توتو

مصدر تطبيقين أندرويد مكتوبين بـ Java (بدون Gradle: البناء بـ aapt2 + javac + d8 + apksigner):

| المجلد | التطبيق | Package | الوظيفة |
| --- | --- | --- | --- |
| `her/` | توتو (تطبيقها) | `com.toto.app` | الرئيسية، الذكريات، الصور، الألعاب، الإشعارات |
| `admin/` | تطبيق الإدارة | `com.toto.admin` | شاشة قفل، إدارة المحتوى والرسائل |
| `common/` | كود مشترك | — | الشبكة، التشفير، الإشعارات، التخزين، التحديث |
| `app/` | توتو (React Native) | `com.toto.app` | النسخة الجديدة: الحمامة الزاجل — TypeScript |

التطبيقان بيتكلموا مع بعض من خلال `ntfy.sh` كقناة تمرير، والرسائل متشفّرة AES-GCM بمفتاح في `common/com/toto/core/Cfg.java`.

## البناء

محتاج JDK 17 و Android SDK فيه build-tools 34 و platform 34.

```bash
./build.sh her   dist/toto-1.6.apk   12 1.6
./build.sh admin dist/admin-1.6.apk  12 1.6
```

الوسائط: `المجلد` `ملف الخروج` `versionCode` `versionName`.
المتغيرات الاختيارية: `ANDROID_SDK`، `BUILD_TOOLS`، `ANDROID_JAR`، `JAVA_HOME`، و`TOTO_KEYSTORE` مع `TOTO_KS_PASS` / `TOTO_KEY_PASS` للتوقيع (الافتراضي `~/.toto-signing/keystore.jks`).

## نسخة React Native (`app/`)

`app/` هو إعادة بناء توتو بـ React Native + TypeScript (فكرة الحمامة الزاجل). مش محتاج Gradle wrapper لملفات الجافا القديمة — ده مشروع RN عادي:

```bash
cd app
npm install
cd android && ./gradlew assembleRelease
```

قبل بناء release لازم متغيرات البيئة `TOTO_KS_PASS` و`TOTO_KEY_PASS` (كلمات مرور ملف التوقيع) — مش موجودة في الريبو، والبناء بيفشل من غيرها.

القناة على ntfy في `app/src/config.ts` (`TOPIC`) فاضية بالعمد كمان، زي `Cfg.java`.

## قبل ما تبني: القيم السرية

`common/com/toto/core/Cfg.java` (نسخة الجافا القديمة) فيه قيمتين فاضيتين بالعمد، مش موجودين في الريبو:

- `TOPIC` — اسم القناة الخاصة على ntfy.sh.
- `KEY_B64` — مفتاح التشفير (32 بايت، Base64).

لو بتبني نسخة خاصة بيك، حطّ القيم بتاعتك في الملف ده قبل البناء. التطبيقات اللي في Releases مبنيّة بالقيم الحقيقية بتاعة المشروع الأصلي، فمش هتتواصل مع نسخة تانية بمفتاح مختلف.

## التحديث من داخل التطبيق

`Cfg.UPDATE_JSON` (الجافا) و`VERSION_JSON` في `app/src/config.ts` (React Native) بيشاوروا على ملف JSON فيه آخر إصدار. لما ينزل إصدار جديد، حدّث الملف ده (أو غيّر الرابط) والتطبيق هيعرض التحديث.

## Releases

كل إصدار بيتنشر في صفحة Releases على الريبو ده، والـ APK بيتحمّل مباشرة من اللينك بتاعه.
