# Krinea Android (Local Embedded Python Server)

مشروع أندرويد متكامل يشغّل محرك بايثون الحقيقي لمشروع **Krinea** (`krinea_core` + `review_db.py`) داخل خلفية التطبيق كسيرفر محلي (`http://127.0.0.1:8765`) باستخدام **Chaquopy** و**Flask**، ويفتح الواجهة داخل **WebView** — يعمل **أوفلاين بالكامل** وبياناته محفوظة دائماً على الهاتف (SQLite).

## خطوات استخراج ملف الـ APK مجاناً في 3 دقائق (بدون Android Studio)
1. أنشئ مستودعاً (Repository) جديداً على **GitHub** وارفع بداخله ملفات هذا المشروع (بعد فك الضغط).
2. افتح تبويب **Actions** في المستودع واضغط على workflow باسم **Build Krinea Local-Python APK** ثم **Run workflow** (أو هيعمل Build أوتوماتيك مع أول Push على `main`).
3. بعد انتهاء البناء (3–5 دقائق)، انزل لأسفل الصفحة في قسم **Artifacts** وحمّل **krinea-local-python-apk** — بداخله ملف `app-debug.apk` جاهز للتثبيت على أندرويد.

## البناء محلياً عبر Android Studio
1. افتح مجلد `krinea-android-python` في **Android Studio**.
2. انتظر حتى ينتهي Gradle Sync وتحميل حزم Chaquopy (Python 3.11 + Flask + Pandas + OpenPyXL + PyPDF).
3. من قائمة **Build** اختر **Build Bundle(s) / APK(s)** ثم **Build APK(s)**.
