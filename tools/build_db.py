#!/usr/bin/env python3
"""يبني bayanat.db من questions/questions.json.

قبل التشغيل: python3 tools/validate_questions.py
المخطط الحالي مطابق لما يتوقعه التطبيق (a1 = الإجابة الصحيحة دائماً).
"""
import json, sqlite3, sys, pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "questions" / "questions.json"
OUT = ROOT / "FunWithArabic_app" / "src" / "main" / "assets" / "bayanat.db"

# إصدار المخطط — يرفعه التطبيق عند الترقية (PRAGMA user_version)
DB_VERSION = 3

SCHEMA = """
CREATE TABLE android_metadata (locale TEXT DEFAULT 'ar_SA');

CREATE TABLE qa (
    _id   INTEGER PRIMARY KEY,
    q     TEXT NOT NULL,
    a1    TEXT NOT NULL,          -- الإجابة الصحيحة دائماً
    a2    TEXT NOT NULL,
    a3    TEXT NOT NULL,
    a4    TEXT NOT NULL,
    Used  INTEGER DEFAULT 0,
    cat   TEXT NOT NULL,          -- الفئة (جديد في v2)
    level TEXT NOT NULL,          -- المستوى (جديد في v2)
    hint  TEXT                    -- تلميح اختياري (جديد في v2)
);
CREATE INDEX idx_qa_cat_level ON qa(cat, level);

CREATE TABLE results (
    id        INTEGER PRIMARY KEY,
    name      TEXT DEFAULT 'لاعب',
    CA        INTEGER,
    WA        INTEGER,
    finalR    INTEGER,
    played_at TEXT,               -- تاريخ الجولة (v2)
    player_id INTEGER REFERENCES players(id)   -- (v3)
);

-- اللاعبون (v3): اسم + رمز تعبيري يميّز الطفل بصرياً
CREATE TABLE players (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    name       TEXT NOT NULL,
    emoji      TEXT NOT NULL DEFAULT '🐣',
    created_at TEXT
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
        con.execute(
            "INSERT INTO qa(_id,q,a1,a2,a3,a4,Used,cat,level,hint) VALUES (?,?,?,?,?,?,0,?,?,?)",
            (q["id"], q["q"], a[0], a[1], a[2], a[3], q["cat"], q["level"], q.get("hint")))
    con.execute(f"PRAGMA user_version = {DB_VERSION}")
    con.commit()

    n = con.execute("SELECT COUNT(*) FROM qa").fetchone()[0]
    ver = con.execute("PRAGMA user_version").fetchone()[0]
    gaps = con.execute("""
        WITH RECURSIVE s(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM s WHERE n < ?)
        SELECT COUNT(*) FROM s WHERE n NOT IN (SELECT _id FROM qa)
    """, (n,)).fetchone()[0]
    con.close()

    print(f"✓ بُني {OUT.name}: {n} سؤالاً، المخطط v{ver}" + ("، بلا فجوات" if gaps == 0 else f"، ⚠ {gaps} فجوة"))
    return 0 if gaps == 0 else 1

if __name__ == "__main__":
    sys.exit(main())
