# JUDY AI — دستیار صوتی فارسی اندروید

Kotlin + Jetpack Compose • هدف: ARM64 • اندروید ۸ تا ۱۶ (targetSdk 35، compileSdk 36)

## وضعیت صادقانه
این پروژه **کامپایل و روی دستگاه تست نشده** (محیط ساخت، Android SDK و دستگاه نداشت). کد با دقت نوشته شده،
اما ممکن است در اولین بیلد خطای کامپایل کوچکی داشته باشد؛ متن خطا را از لاگ GitHub Actions بفرست تا اصلاح شود.
چک‌لیست تست در `docs/TEST_CHECKLIST.md` است. تا وقتی آن را نگذرانی، هیچ قابلیتی «تأییدشده» نیست.

## معماری
| پوشه | کار |
|---|---|
| `ui/` | Compose: خانه، تاریخچه، تنظیمات (تم بنفش/صورتی، RTL) |
| `service/WakeWordService` | سرویس پیش‌زمینه (microphone) + حلقه گوش‌دادن |
| `speech/` | Vosk آفلاین فارسی، SpeechRecognizer سیستم، TTS، نرمال‌سازی فارسی |
| `commands/` | ساعت، تاریخ شمسی، باز کردن برنامه، آلارم |
| `ai/` | کلاینت سازگار با OpenAI + مدیریت قطع اینترنت |
| `data/` | تنظیمات رمزنگاری‌شده (EncryptedSharedPreferences)، تاریخچه محلی (JSON) |

## جریان کار
1. Vosk مدام گوش می‌دهد (آفلاین). با شنیدن «جودی» بوق کوتاه می‌زند.
2. جمله بعدی (یا بقیه همان جمله) فرمان است.
3. اول فرمان‌های آفلاین؛ اگر نبود و اینترنت/کلید API بود → هوش مصنوعی.
4. جواب با TTS فارسی خوانده و در تاریخچه ذخیره می‌شود.

## ساخت APK فقط با گوشی (GitHub Actions)
1. در گوشی **Termux** را از F-Droid نصب کن. سپس:
```
pkg update && pkg install -y git unzip
termux-setup-storage
cd ~ && unzip ~/storage/downloads/JudyAI.zip && cd JudyAI
git init -b main && git add -A && git commit -m "Judy AI"
```
2. در github.com (مرورگر گوشی) یک مخزن خالی بساز، و در Settings → Developer settings یک
   Personal Access Token (دسترسی repo + workflow) بگیر.
3. ```
git remote add origin https://github.com/USERNAME/REPO.git
git push -u origin main
```
(نام کاربری و توکن را به‌جای رمز وارد کن.)
4. در GitHub برو Actions → «Build JUDY AI APK» → صبر کن سبز شود (حدود ۵ تا ۱۰ دقیقه، مدل فارسی خودکار دانلود می‌شود).
5. وارد اجرا شو، پایین صفحه Artifacts → `JudyAI-debug-apk` را دانلود کن، zip را باز کن و `app-debug.apk` را نصب کن
   (اجازه «نصب از منابع ناشناس» را بده).

## راه‌اندازی اولیه
1. برنامه را باز کن، روی دایره بزن، مجوز میکروفون و اعلان را بده.
2. تنظیمات → «خاموش کردن بهینه‌سازی باتری» و «نمایش روی سایر برنامه‌ها».
3. تنظیمات → «تنظیمات TTS گوشی»: یک موتور با صدای فارسی نصب/انتخاب کن، سپس «ذخیره و تست صدا».
4. (اختیاری) کلید API را برای مکالمه آنلاین وارد کن.

راهنمای کلمه بیدارباش: `docs/WAKEWORD.md`
