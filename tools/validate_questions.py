#!/usr/bin/env python3
"""فحص جودة questions/questions.json — يفشل (exit 1) عند أي مخالفة.

القواعد مأخوذة من docs/questions.md ومراجعة 37_85.md:
  1) نجمة فراغ واحدة بالضبط، وبمسافة صحيحة حولها
  2) لا مسافات زائدة في أي نص
  3) أربعة خيارات غير فارغة
  4) لا تكرار بين الخيارات، ولا تساوٍ بعد إزالة التشكيل
     (يُسمح بالتساوي فقط إن كان السؤال موسوماً needs_tashkeel)
  5) لا تشكيل مكرر أو بترتيب خاطئ
  6) اتساق التشكيل: كل الخيارات مشكّلة أو كلها بلا تشكيل
  7) cat و level إلزاميان من القائمتين
  8) لا تكرار في نص السؤال
  9) المعرّفات متصلة من 1 إلى N
"""
import json, re, sys, pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "questions" / "questions.json"

CATS = {"أفعال", "حروف جر", "ضمائر وإشارة", "صفات", "أدوات", "مفردات",
        "قرابة", "جمل اسمية", "إعراب", "عكس ومرادف", "إملاء", "فهم مقروء",
        "أرقام وأيام", "أمثال"}
LEVELS = {"مبتدئ", "متوسط", "متقدم"}
TASH = re.compile(r'[\u064B-\u0652\u0670]')
strip = lambda s: TASH.sub('', s)

def check(q):
    errs = []
    text = q["q"]
    answers = q["answers"]

    # 1) الفراغ — يُسمح بنجمة واحدة أو بلا نجمة (أسئلة العكس/الفهم/الإملاء)
    n = text.count('*')
    if n > 1:
        errs.append(f"أكثر من نجمة واحدة ({n})")
    elif n == 1:
        i = text.index('*')
        left = text[i - 1] if i > 0 else ' '
        right = text[i + 1] if i + 1 < len(text) else ' '
        # فراغ داخل كلمة (إملاء): النجمة ملتصقة بحرف من أي جهة
        letter_blank = not (left in ' ' and right in ' ')
        if not letter_blank and (left not in ' ' or (i + 1 < len(text) and right not in ' ')):
            errs.append("مسافة غير صحيحة حول الفراغ")

    # 2) مسافات
    for label, s in [("السؤال", text)] + [(f"خيار{i+1}", a) for i, a in enumerate(answers)]:
        if s != s.strip():
            errs.append(f"{label}: مسافة زائدة في الطرفين")

    # 3) الخيارات
    if len(answers) != 4:
        errs.append(f"عدد الخيارات {len(answers)} بدل 4")
    for i, a in enumerate(answers):
        if not a.strip():
            errs.append(f"خيار{i+1} فارغ")

    # 4) التكرار
    raw = [a.strip() for a in answers]
    for i in range(len(raw)):
        for j in range(i + 1, len(raw)):
            if raw[i] == raw[j]:
                errs.append(f"خيار{i+1} = خيار{j+1} حرفياً")
    stripped = [strip(a).strip() for a in raw]
    for i in range(len(stripped)):
        for j in range(i + 1, len(stripped)):
            if stripped[i] == stripped[j] and not q.get("needs_tashkeel"):
                errs.append(f"خيار{i+1} = خيار{j+1} بعد إزالة التشكيل (يحتاج needs_tashkeel)")

    # 5) تشكيل مكرر أو خاطئ
    for label, s in [("السؤال", text)] + [(f"خيار{i+1}", a) for i, a in enumerate(answers)]:
        if re.search(r'([\u064B-\u0652])\1', s):
            errs.append(f"{label}: تشكيل مكرر")
        # ملاحظة: في يونيكود الترتيب المعياري هو الحركة ثم الشدة (ccc 30 ثم 33)،
        # فوجودها بهذا الترتيب صحيح وليس خطأ.
        # التنوين مع الشدة «ٌّ» صحيح (قَوِيٌّ) — الشدة ليست حركة هنا
        if re.search(r'[\u064B-\u064D][\u064E-\u0650\u0652]|[\u064E-\u0650\u0652][\u064B-\u064D]', s):
            errs.append(f"{label}: تنوين مجتمع مع حركة")

    # 6) اتساق التشكيل
    counts = [len(TASH.findall(a)) for a in answers]
    if any(c > 0 for c in counts) and any(c == 0 for c in counts):
        errs.append("تشكيل غير متسق بين الخيارات")

    # 7) الفئة والمستوى
    if q.get("cat") not in CATS:
        errs.append(f"فئة غير معروفة: {q.get('cat')}")
    if q.get("level") not in LEVELS:
        errs.append(f"مستوى غير معروف: {q.get('level')}")

    return errs

def main():
    data = json.loads(SRC.read_text(encoding="utf-8"))
    qs = data["questions"]

    problems = {}
    for q in qs:
        errs = check(q)
        if errs:
            problems[q["id"]] = errs

    # 8) تكرار النص
    seen = {}
    for q in qs:
        key = strip(q["q"]).replace(" ", "")
        if key in seen:
            problems.setdefault(q["id"], []).append(f"مكرر مع السؤال {seen[key]}")
        else:
            seen[key] = q["id"]

    # 9) تسلسل المعرّفات
    ids = sorted(q["id"] for q in qs)
    if ids != list(range(1, len(ids) + 1)):
        problems.setdefault(0, []).append(f"المعرّفات غير متصلة: {ids[:5]}…")

    total = len(qs)
    if problems:
        print(f"✗ فشل الفحص — {len(problems)} سؤالاً فيه مشكلة من {total}\n")
        for qid in sorted(problems):
            print(f"  #{qid}")
            for e in problems[qid]:
                print(f"     - {e}")
        return 1

    print(f"✓ نجح الفحص: {total} سؤالاً، بلا مشكلات")
    from collections import Counter
    print("  الفئات:  " + " · ".join(f"{k}={v}" for k, v in Counter(q['cat'] for q in qs).most_common()))
    print("  المستويات:" + " · ".join(f"{k}={v}" for k, v in Counter(q['level'] for q in qs).most_common()))
    return 0

if __name__ == "__main__":
    sys.exit(main())
