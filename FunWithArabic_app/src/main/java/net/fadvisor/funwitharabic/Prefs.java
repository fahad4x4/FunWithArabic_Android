package net.fadvisor.funwitharabic;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * إعدادات اللاعب — محلية على الجهاز فقط، بلا أي مزامنة.
 */
public final class Prefs {

    private static final String FILE = "app_settings";
    public static final String KEY_SOUND = "sound";
    public static final String KEY_TASHKEEL = "tashkeel";
    public static final String KEY_LONG_ROUND = "long_round";
    public static final String KEY_PLAYER_ID = "player_id";
    public static final String KEY_PLAYER_NAME = "player_name";
    public static final String KEY_PLAYER_EMOJI = "player_emoji";

    private Prefs() {
    }

    private static SharedPreferences get(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static boolean isSoundOn(Context c) {
        return get(c).getBoolean(KEY_SOUND, true);
    }

    public static void setSoundOn(Context c, boolean value) {
        get(c).edit().putBoolean(KEY_SOUND, value).apply();
    }

    /** إظهار التشكيل — مفعّل افتراضياً لأن الهدف تعليمي. */
    public static boolean isTashkeelOn(Context c) {
        return get(c).getBoolean(KEY_TASHKEEL, true);
    }

    public static void setTashkeelOn(Context c, boolean value) {
        get(c).edit().putBoolean(KEY_TASHKEEL, value).apply();
    }

    public static void setLongRound(Context c, boolean value) {
        get(c).edit().putBoolean(KEY_LONG_ROUND, value).apply();
    }

    public static long getPlayerId(Context c) {
        return get(c).getLong(KEY_PLAYER_ID, -1);
    }

    public static void setPlayerId(Context c, long id) {
        get(c).edit().putLong(KEY_PLAYER_ID, id).apply();
    }

    public static String getPlayerName(Context c) {
        return get(c).getString(KEY_PLAYER_NAME, "");
    }

    public static void setPlayerName(Context c, String name) {
        get(c).edit().putString(KEY_PLAYER_NAME, name).apply();
    }

    public static String getPlayerEmoji(Context c) {
        return get(c).getString(KEY_PLAYER_EMOJI, "🐣");
    }

    public static void setPlayerEmoji(Context c, String emoji) {
        get(c).edit().putString(KEY_PLAYER_EMOJI, emoji).apply();
    }

    public static int questionsPerRound(Context c) {
        return get(c).getBoolean(KEY_LONG_ROUND, false) ? 10 : 5;
    }
}
