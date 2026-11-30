#!/usr/bin/env python3
"""يبني bayanat.db من questions/questions.json.

قبل التشغيل: python3 tools/validate_questions.py
المخطط الحالي مطابق لما يتوقعه التطبيق (a1 = الإجابة الصحيحة دائماً).
"""
import json, sqlite3, sys, pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "questions" / "questions.json"
OUT = ROOT / "FunWithArabic_app" / "src" / "main" / "assets" / "bayanat.db"

SCHEMA = """
CREATE TABLE android_metadata (locale TEXT DEFAULT 'ar_SA');
CREATE TABLE qa (
    _id  INTEGER PRIMARY KEY,
    q    TEXT,
    a1   TEXT,
    a2   TEXT,
    a3   TEXT,
    a4   TEXT,
    Used INTEGER DEFAULT 0
);
CREATE TABLE results (
    id     INTEGER PRIMARY KEY,
    name   TEXT DEFAULT 'لاعب',
    CA     INTEGER,
    WA     INTEGER,
    finalR INTEGER
);
"""

def main():
    data = json.loads(SRC.read_text(encoding="utf-8"))
    qs = sorted(data["questions"], key=lambda q: q["id"])

    if OUT.exists():
        OUT.unlink()
    con = sqlite3.connect(OUT)
    con.executescript(SCHEMA)
    con.execute("INSERT INTO android_metadata(locale) VALUES ('ar_SA')")

    for q in qs:
        a = q["answers"]
        con.execute("INSERT INTO qa(_id,q,a1,a2,a3,a4,Used) VALUES (?,?,?,?,?,?,0)",
                    (q["id"], q["q"], a[0], a[1], a[2], a[3]))
    con.commit()

    n = con.execute("SELECT COUNT(*) FROM qa").fetchone()[0]
    gaps = con.execute("""
        WITH RECURSIVE s(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM s WHERE n < ?)
        SELECT COUNT(*) FROM s WHERE n NOT IN (SELECT _id FROM qa)
    """, (n,)).fetchone()[0]
    con.close()

    print(f"✓ بُني {OUT.name}: {n} سؤالاً" + ("، بلا فجوات" if gaps == 0 else f"، ⚠ {gaps} فجوة"))
    return 0 if gaps == 0 else 1

if __name__ == "__main__":
    sys.exit(main())
