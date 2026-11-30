package net.fadvisor.funwitharabic;

import android.content.Context;
import android.graphics.Typeface;

/** تحميل الخطوط مرة واحدة (يعمل على API 21 أيضاً، بخلاف fontFamily في XML). */
public final class Fonts {

    private static Typeface regular;
    private static Typeface bold;
    private static Typeface naskh;

    private Fonts() {
    }

    public static Typeface regular(Context c) {
        if (regular == null) {
            regular = Typeface.createFromAsset(c.getAssets(), "fonts/Tajawal-Regular.ttf");
        }
        return regular;
    }

    public static Typeface bold(Context c) {
        if (bold == null) {
            bold = Typeface.createFromAsset(c.getAssets(), "fonts/Tajawal-Bold.ttf");
        }
        return bold;
    }

    public static Typeface naskh(Context c) {
        if (naskh == null) {
            naskh = Typeface.createFromAsset(c.getAssets(), "fonts/NotoNaskhArabicUI-Regular.ttf");
        }
        return naskh;
    }
}
