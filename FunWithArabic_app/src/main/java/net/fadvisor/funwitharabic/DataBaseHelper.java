/*
 * Copyright (c) 2015. Fahad Alduraibi
 *
 * http://www.fadvisor.net
 */

package net.fadvisor.funwitharabic;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * القاعدة تُنسخ من assets إلى filesDir عند أول تشغيل.
 * إصدارها محفوظ في PRAGMA user_version؛ وعند وصول إصدار أحدث مع التطبيق
 * تُنقل نتائج اللاعبين ثم تُستبدل القاعدة — فلا يفقد أحد سجله.
 */
public class DataBaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "bayanat.db";
    /** إصدار المخطط المتوقّع — يجب أن يطابق DB_VERSION في tools/build_db.py */
    private static final int DB_VERSION = 4;

    private final String DB_PATH;
    private final Context myContext;
    private SQLiteDatabase myDataBase;

    public DataBaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        this.myContext = context;
        this.DB_PATH = context.getFilesDir().getAbsolutePath() + '/' + DB_NAME;
    }

    // ── فتح القاعدة ─────────────────────────────────────────────
    public void openDataBase() throws SQLException {
        File file = new File(DB_PATH);
        if (!file.exists()) {
            copyDataBase();
        } else {
            upgradeIfNeeded();
        }
        myDataBase = SQLiteDatabase.openDatabase(DB_PATH, null, SQLiteDatabase.OPEN_READWRITE);
    }

    /** إصدار القاعدة المضمّنة في التطبيق (من نسخة مؤقتة). */
    private int assetVersion() {
        File tmp = new File(myContext.getCacheDir(), "asset_version.db");
        SQLiteDatabase db = null;
        try {
            copyAssetTo(tmp);
            db = SQLiteDatabase.openDatabase(tmp.getPath(), null, SQLiteDatabase.OPEN_READONLY);
            return db.getVersion();
        } catch (Exception e) {
            return 0;
        } finally {
            if (db != null) db.close();
            //noinspection ResultOfMethodCallIgnored
            tmp.delete();
        }
    }

    /**
     * إن كان إصدار assets أحدث من إصدار الجهاز:
     * نحفظ النتائج في الذاكرة، نستبدل القاعدة، ثم نعيد إدخال النتائج.
     */
    private void upgradeIfNeeded() {
        int newVersion = assetVersion();

        SQLiteDatabase local;
        try {
            local = SQLiteDatabase.openDatabase(DB_PATH, null, SQLiteDatabase.OPEN_READONLY);
        } catch (Exception e) {
            copyDataBase();     // ملف تالف — نبدأ من نسخة سليمة
            return;
        }

        int oldVersion = local.getVersion();
        if (newVersion <= oldVersion) {
            local.close();
            return;
        }

        List<String[]> saved = new ArrayList<>();
        Cursor c = null;
        try {
            c = local.rawQuery("SELECT id, name, CA, WA, finalR FROM results", null);
            while (c.moveToNext()) {
                saved.add(new String[]{
                        String.valueOf(c.getLong(0)),
                        c.getString(1),
                        String.valueOf(c.getInt(2)),
                        String.valueOf(c.getInt(3)),
                        String.valueOf(c.getInt(4))
                });
            }
        } catch (Exception ignored) {
            // جدول نتائج غير موجود أو تالف — لا شيء يُنقل
        } finally {
            if (c != null) c.close();
            local.close();
        }

        //noinspection ResultOfMethodCallIgnored
        new File(DB_PATH).delete();
        copyDataBase();

        if (!saved.isEmpty()) {
            SQLiteDatabase fresh = null;
            try {
                fresh = SQLiteDatabase.openDatabase(DB_PATH, null, SQLiteDatabase.OPEN_READWRITE);
                fresh.beginTransaction();
                for (String[] r : saved) {
                    fresh.execSQL(
                            "INSERT OR REPLACE INTO results(id, name, CA, WA, finalR, played_at, player_id) "
                                    + "VALUES (?,?,?,?,?,?,NULL)",
                            new Object[]{r[0], r[1], r[2], r[3], r[4], today()});
                }
                // من كان له اسم في النتائج القديمة يصبح لاعباً محفوظاً
                fresh.execSQL("INSERT INTO players(name, emoji, created_at) "
                        + "SELECT DISTINCT r.name, '🐣', ? FROM results r "
                        + "WHERE r.name IS NOT NULL AND TRIM(r.name) <> '' "
                        + "AND r.name NOT IN (SELECT name FROM players)",
                        new Object[]{today()});
                fresh.setTransactionSuccessful();
            } finally {
                if (fresh != null) {
                    fresh.endTransaction();
                    fresh.close();
                }
            }
        }
    }

    // ── النسخ من assets ─────────────────────────────────────────
    private void copyDataBase() {
        File tmp = new File(DB_PATH);
        copyAssetTo(tmp);
    }

    private void copyAssetTo(File target) {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = myContext.getAssets().open(DB_NAME);
            out = new FileOutputStream(target);
            byte[] buffer = new byte[8192];
            int length;
            while ((length = in.read(buffer)) > 0) {
                out.write(buffer, 0, length);
            }
            out.flush();
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            try {
                if (out != null) out.close();
                if (in != null) in.close();
            } catch (IOException ignored) {
            }
        }
    }

    // ── استعلامات ───────────────────────────────────────────────
    public Cursor getData(String id) {
        return myDataBase.rawQuery("SELECT * FROM qa WHERE _id = ?", new String[]{id});
    }

    public int getTotalRecords() {
        Cursor c = myDataBase.rawQuery("SELECT COUNT(*) FROM qa", null);
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    /**
     * معرّفات الأسئلة المطابقة للفئة/المستوى.
     *
     * @param cat   الفئة، أو null لكل الفئات
     * @param level المستوى، أو null لكل المستويات
     */
    public List<Integer> getQuestionIds(String cat, String level) {
        StringBuilder sql = new StringBuilder("SELECT _id FROM qa WHERE 1=1");
        List<String> args = new ArrayList<>();
        if (cat != null && !cat.isEmpty()) {
            sql.append(" AND cat = ?");
            args.add(cat);
        }
        if (level != null && !level.isEmpty()) {
            sql.append(" AND level = ?");
            args.add(level);
        }
        sql.append(" ORDER BY _id");

        List<Integer> ids = new ArrayList<>();
        Cursor c = myDataBase.rawQuery(sql.toString(), args.toArray(new String[0]));
        while (c.moveToNext()) {
            ids.add(c.getInt(0));
        }
        c.close();
        return ids;
    }

    /** الفئات الموجودة فعلاً مع عدد أسئلتها (الأكثر أولاً). */
    public List<String[]> getCategoriesWithCounts(String level) {
        StringBuilder sql = new StringBuilder("SELECT cat, COUNT(*) FROM qa");
        List<String> args = new ArrayList<>();
        if (level != null && !level.isEmpty()) {
            sql.append(" WHERE level = ?");
            args.add(level);
        }
        sql.append(" GROUP BY cat ORDER BY COUNT(*) DESC, cat");

        List<String[]> list = new ArrayList<>();
        Cursor c = myDataBase.rawQuery(sql.toString(), args.toArray(new String[0]));
        while (c.moveToNext()) {
            list.add(new String[]{c.getString(0), String.valueOf(c.getInt(1))});
        }
        c.close();
        return list;
    }

    /** كل النتائج: {id, name, CA, WA, finalR, played_at} — الأحدث أولاً. */
    public List<String[]> getAllResults() {
        List<String[]> list = new ArrayList<>();
        Cursor c = myDataBase.rawQuery(
                "SELECT id, name, CA, WA, finalR, played_at FROM results ORDER BY id DESC", null);
        while (c.moveToNext()) {
            list.add(new String[]{
                    String.valueOf(c.getLong(0)),
                    c.getString(1),
                    String.valueOf(c.getInt(2)),
                    String.valueOf(c.getInt(3)),
                    String.valueOf(c.getInt(4)),
                    c.isNull(5) ? "" : c.getString(5)
            });
        }
        c.close();
        return list;
    }

    public void deleteResult(long id) {
        myDataBase.delete("results", "id=?", new String[]{String.valueOf(id)});
    }

    private static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    /** اللاعبون المحفوظون: {id, name, emoji} */
    public List<String[]> getPlayers() {
        List<String[]> list = new ArrayList<>();
        Cursor c = myDataBase.rawQuery("SELECT id, name, emoji FROM players ORDER BY id", null);
        while (c.moveToNext()) {
            list.add(new String[]{String.valueOf(c.getLong(0)), c.getString(1), c.getString(2)});
        }
        c.close();
        return list;
    }

    public String[] getPlayer(long id) {
        Cursor c = myDataBase.rawQuery("SELECT id, name, emoji FROM players WHERE id=?",
                new String[]{String.valueOf(id)});
        String[] player = null;
        if (c.moveToFirst()) {
            player = new String[]{String.valueOf(c.getLong(0)), c.getString(1), c.getString(2)};
        }
        c.close();
        return player;
    }

    public long addPlayer(String name, String emoji) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("emoji", emoji);
        v.put("created_at", today());
        return myDataBase.insert("players", null, v);
    }

    public void addResult(String name, int CA, int WA, int finalR) {
        addResult(name, CA, WA, finalR, -1);
    }

    public void addResult(String name, int CA, int WA, int finalR, long playerId) {
        ContentValues container = new ContentValues();
        container.put("name", name);
        container.put("CA", CA);
        container.put("WA", WA);
        container.put("finalR", finalR);
        container.put("played_at", today());
        if (playerId > 0) container.put("player_id", playerId);
        myDataBase.insert("results", null, container);
    }

    public ArrayList<String> getPlayerNames() {
        Cursor cursor = myDataBase.rawQuery(
                "SELECT name FROM results ORDER BY finalR DESC, id DESC", null);
        ArrayList<String> list = new ArrayList<>();
        int index = cursor.getColumnIndex("name");

        cursor.moveToFirst();
        while (!cursor.isAfterLast()) {
            list.add(cursor.getString(index));
            cursor.moveToNext();
        }
        cursor.close();
        return list;
    }

    public ArrayList<Long> getResultIds() {
        Cursor cursor = myDataBase.rawQuery(
                "SELECT id FROM results ORDER BY finalR DESC, id DESC", null);
        ArrayList<Long> list = new ArrayList<>();
        int index = cursor.getColumnIndex("id");

        cursor.moveToFirst();
        while (!cursor.isAfterLast()) {
            list.add(cursor.getLong(index));
            cursor.moveToNext();
        }
        cursor.close();
        return list;
    }

    /** نتيجة واحدة بمعرّفها — يمنع تصادم الأسماء المتكررة. */
    public int[] getResultById(long id) {
        Cursor cursor = myDataBase.rawQuery(
                "SELECT CA,WA,finalR FROM results WHERE id=?",
                new String[]{String.valueOf(id)});

        int results[] = new int[3];
        if (cursor.moveToFirst()) {
            // GET_COLUMN_INDEX قد يعيد -1 لو تغيّر المخطط — نقرأ بالفهارس الثابتة
            results[0] = cursor.getInt(cursor.getColumnIndexOrThrow("CA"));
            results[1] = cursor.getInt(cursor.getColumnIndexOrThrow("WA"));
            results[2] = cursor.getInt(cursor.getColumnIndexOrThrow("finalR"));
        }
        cursor.close();
        return results;
    }

    @Override
    public synchronized void close() {
        if (myDataBase != null) myDataBase.close();
        super.close();
    }

    // لا نستخدم onCreate/onUpgrade: النسخ والترقية يجريان يدوياً في openDataBase
    @Override
    public void onCreate(SQLiteDatabase db) {
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    }
}
