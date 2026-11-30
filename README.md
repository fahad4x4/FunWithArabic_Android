# تمتع مع العربية — Fun With Arabic

لعبة مسابقات أندرويد لتعليم الأطفال (5–9 سنوات) اللغة العربية: أسئلة بفئات ومستويات، نجوم بدل الأرقام، وشخصية مرافقة.
يعمل **بلا إنترنت، بلا حساب، وبلا أي صلاحية**.

> هذا المشروع نسخة مطوّرة من [fduraibi/FunWithArabic_Android](https://github.com/fduraibi/FunWithArabic_Android)
> للمؤلف **Fahad Alduraibi**، بترخيص **GPL-3.0**. الأصل مذكور داخل التطبيق في «عن البرنامج».

<p align="center">
  <img src="FunWithArabic_app/src/main/ic_launcher-web.png" width="120" alt="أيقونة التطبيق">
</p>

## المزايا

- **165 سؤالاً** في **14 فئة** (أفعال، مفردات، عكس ومرادف، إملاء، فهم مقروء، أرقام وأيام، أمثال…) و**3 مستويات**.
- **اختيار اللاعب**: بطاقات للأطفال المحفوظين برمز تعبيري لكل واحد، أو «لاعب جديد»، أو «ضيف».
- **جولة بلا ضغط**: نجوم للتقدّم، «أحسنت!» و«حاول مرة أخرى!»، بلا مؤقّت ولا نتيجة سالبة.
- **النتائج**: تُحفظ تلقائياً لكل لاعب، وتُعرض بالنجوم والتاريخ، مع إمكانية الحذف.
- **إعدادات**: الأصوات · إظهار التشكيل · جولة أطول (10 أسئلة).
- **التشكيل الكامل** ظاهر في كل سؤال وخياراته.
- **RTL كامل**، أزرار ≥ 64dp، ووصف صوتي لكل عنصر تفاعلي.


## لقطات الشاشة

| الرئيسية | من يلعب؟ | الفئات |
|---|---|---|
| ![الرئيسية](docs/screenshots/01-home.png) | ![اللاعبون](docs/screenshots/02-players.png) | ![الفئات](docs/screenshots/03-categories.png) |

| اللعب | تغذية راجعة | النتائج |
|---|---|---|
| ![اللعب](docs/screenshots/04-game.png) | ![تغذية راجعة](docs/screenshots/05-feedback.png) | ![النتائج](docs/screenshots/06-results.png) |

## البناء

**المتطلبات:** JDK 17 · Android SDK 35

```bash
./gradlew :FunWithArabic_app:assembleDebug     # نسخة التطوير
./gradlew :FunWithArabic_app:assembleRelease   # نسخة الإصدار
./gradlew :FunWithArabic_app:lintDebug         # فحص الجودة
```

### التوقيع

الملف `keystore.properties` **لا يُرفع** إلى المستودع. أنشئه في جذر المشروع:

```properties
storeFile=keystore/release.jks
storePassword=********
keyAlias=********
keyPassword=********
```

بدونه يُبنى المشروع بنجاح لكن الناتج `*-unsigned.apk` غير قابل للتثبيت.

## قاعدة الأسئلة

المصدر الوحيد للحقيقة هو `questions/questions.json`؛ لا تُعدَّل `bayanat.db` يدوياً.

```bash
python3 tools/validate_questions.py    # يفشل عند أي مخالفة (9 قواعد)
python3 tools/build_db.py              # يبني assets/bayanat.db
```

- `a1` في القاعدة = الإجابة الصحيحة دائماً، والتطبيق يخلط مواضع الأزرار.
- أي إضافة أسئلة تتطلب رفع `DB_VERSION` في `tools/build_db.py` و`DataBaseHelper.java`
  لتصل إلى المستخدمين الحاليين عبر الترحيل (الذي يحفظ نتائجهم).

التفاصيل الكاملة: [`docs/app-overview.md`](docs/app-overview.md) · [`tools/README.md`](tools/README.md)

## الترخيص

**GPL-3.0** — انظر [LICENSE](LICENSE). أي تعديل أو توزيع يبقى تحت الترخيص نفسه مع الإبقاء على إسناد المؤلف الأصلي.
الأصول البصرية والصوتية موثّقة في [`docs/ASSETS.md`](docs/ASSETS.md).
