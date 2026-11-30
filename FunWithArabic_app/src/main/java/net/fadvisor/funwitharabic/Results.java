package net.fadvisor.funwitharabic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * النتائج: بطاقة لكل جولة فيها النجوم والاسم والتاريخ، مع إمكانية الحذف.
 */
public class Results extends Activity {

    private DataBaseHelper myDB;
    private LinearLayout list;
    private LinearLayout emptyState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_results);

        TextView title = findViewById(R.id.resultsTitle);
        title.setTypeface(Fonts.bold(this));

        list = findViewById(R.id.resultsList);
        emptyState = findViewById(R.id.emptyState);

        myDB = new DataBaseHelper(this);
        myDB.openDataBase();

        Button back = findViewById(R.id.btnBackResults);
        back.setTypeface(Fonts.bold(this));
        back.setOnClickListener(v -> finish());

        buildList();
    }

    /**
     * التاريخ يُعرض بأرقام لاتينية «28/11/2026» — أرقام عربية-هندية مع النص العربي
     * تنعكس بصرياً في RTL وتصير مربكة.
     */
    private String prettyDate(String iso) {
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso);
            if (d == null) return iso;
            return new SimpleDateFormat("d/M/yyyy", Locale.US).format(d);
        } catch (Exception e) {
            return iso;
        }
    }

    /** عدد النجوم من نسبة الصحيح — يعمل مع النتائج القديمة أيضاً. */
    private int starsFor(int correct, int wrong) {
        int total = correct + wrong;
        if (total == 0) return 1;
        double ratio = (double) correct / total;
        if (ratio >= 0.8) return 3;
        if (ratio >= 0.5) return 2;
        return 1;
    }

    private void buildList() {
        list.removeAllViews();
        List<String[]> rows = myDB.getAllResults();

        if (rows.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            return;
        }
        emptyState.setVisibility(View.GONE);

        Typeface bold = Fonts.bold(this);
        Typeface regular = Fonts.regular(this);

        for (String[] r : rows) {
            long id = Long.parseLong(r[0]);
            String name = r[1] == null || r[1].trim().isEmpty() ? getString(R.string.default_player) : r[1];
            int correct = Integer.parseInt(r[2]);
            int wrong = Integer.parseInt(r[3]);
            String date = r[5];

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card);
            card.setPadding(16, 14, 16, 14);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) getResources().getDimension(R.dimen.space_s);
            card.setLayoutParams(lp);

            // النجوم
            LinearLayout stars = new LinearLayout(this);
            stars.setOrientation(LinearLayout.HORIZONTAL);
            int size = (int) getResources().getDimension(R.dimen.space_m);
            int earned = starsFor(correct, wrong);
            for (int i = 0; i < 3; i++) {
                ImageView star = new ImageView(this);
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(size, size);
                slp.setMarginEnd(2);
                star.setLayoutParams(slp);
                star.setImageResource(i < earned ? R.drawable.star_filled : R.drawable.star_empty);
                star.setContentDescription(getString(R.string.cd_star));
                stars.addView(star);
            }
            card.addView(stars);

            // الاسم والتاريخ
            LinearLayout body = new LinearLayout(this);
            body.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            blp.setMarginStart(14);
            body.setLayoutParams(blp);

            TextView nameView = new TextView(this);
            nameView.setText(name);
            nameView.setTypeface(bold);
            nameView.setTextSize(17);
            nameView.setTextColor(getColorCompat(R.color.text_primary));
            body.addView(nameView);

            TextView meta = new TextView(this);
            String line = String.format(Locale.US, getString(R.string.result_line), correct, correct + wrong);
            if (!date.isEmpty()) line = line + " · " + prettyDate(date);
            meta.setText(line);
            meta.setTypeface(regular);
            meta.setTextSize(13);
            meta.setTextColor(getColorCompat(R.color.text_muted));
            body.addView(meta);

            card.addView(body);

            // حذف
            Button del = new Button(this);
            del.setText("🗑");
            del.setTextSize(18);
            del.setContentDescription(getString(R.string.delete_result));
            del.setBackgroundResource(R.drawable.bg_button_secondary);
            del.setBackgroundTintList(ColorStateList.valueOf(getColorCompat(R.color.surface)));
            del.setMinWidth(0);
            del.setMinimumWidth(0);
            del.setPadding(12, 4, 12, 4);
            del.setOnClickListener(v -> confirmDelete(id, name));
            card.addView(del);

            list.addView(card);
        }
    }

    private void confirmDelete(long id, String name) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_result)
                .setMessage(getString(R.string.delete_confirm, name))
                .setNegativeButton(R.string.about_close, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    myDB.deleteResult(id);
                    buildList();
                })
                .show();
    }

    private int getColorCompat(int resId) {
        return Build.VERSION.SDK_INT >= 23
                ? getResources().getColor(resId, getTheme())
                : getResources().getColor(resId);
    }

    @Override
    protected void onDestroy() {
        if (myDB != null) myDB.close();
        super.onDestroy();
    }
}
