# الأصول البصرية والترخيص

## القاعدة

كل ما في هذا المستودع — كوداً وصوراً — **من تأليف أصلي** أو مرخّص بما يتوافق مع GPL-3.0.

## الشخصية المرافقة «سعد»

`res/drawable/mascot_lion.xml` — أسد كرتوني مرسوم بـ `VectorDrawable` (41 مساراً، ~6KB).
رُسم من الصفر داخل هذا المشروع، ولا يعتمد على أي صورة جاهزة أو أصل مرخّص من طرف ثالث.

## الخطوط

| الملف | الرخصة |
|---|---|
| `assets/fonts/NotoNaskhArabicUI-Regular.ttf` | SIL Open Font License 1.1 |
| `assets/fonts/Tajawal-Regular.ttf` / `Tajawal-Bold.ttf` | SIL Open Font License 1.1 (نصّها في `assets/fonts/OFL-Tajawal.txt`) |

## ما لا يدخل المستودع

- `/vector/` و`*.eps` — ملفات متجهات من Shutterstock اشتراها صاحب المشروع لاستخدامها كمرجع تصميم.
  **لا تُرفع** إلى مستودع عام لأن رخصتها تمنع إعادة التوزيع، وهي غير متوافقة مع GPL-3.0.
  (محجوبة في `.gitignore`.)
- `keystore.properties` و`*.jks` و`local.properties` — أسرار التوقيع.

## الأصوات

- `res/raw/sound_correct.mp3` · `sound_wrong.mp3` · `sound_select.mp3` — من العمل الأصلي.
- `res/raw/sound_celebrate.wav` — مولّد برمجياً داخل المشروع (نغمات جيبية متتابعة)، بلا حقوق طرف ثالث.
