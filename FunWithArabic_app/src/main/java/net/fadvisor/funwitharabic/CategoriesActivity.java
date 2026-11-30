package net.fadvisor.funwitharabic;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * اختيار الموضوع ثم المستوى — بطاقات كبيرة بأيقونة واسم وعدد الأسئلة.
 */
public class CategoriesActivity extends Activity {

    private static final String LEVEL_ALL = "";

    private DataBaseHelper myDB;
    private GridLayout grid;
    private LinearLayout levelRow;
    private String selectedLevel = LEVEL_ALL;
    private final Button[] levelButtons = new Button[4];
    private static final String[] LEVELS = {"", "مبتدئ", "متوسط", "متقدم"};
    private static final int[] LEVEL_LABELS = {
            R.string.level_all, R.string.level_beginner, R.string.level_mid, R.string.level_advanced
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categories);

        TextView title = findViewById(R.id.catTitle);
        title.setTypeface(Fonts.bold(this));

        grid = findViewById(R.id.catGrid);
        levelRow = findViewById(R.id.levelRow);

        myDB = new DataBaseHelper(this);
        myDB.openDataBase();

        buildLevelButtons();

        Button back = findViewById(R.id.btnBackCategories);
        back.setTypeface(Fonts.bold(this));
        back.setOnClickListener(v -> finish());

        rebuildCards();
    }

    private void buildLevelButtons() {
        Typeface bold = Fonts.bold(this);
        for (int i = 0; i < LEVELS.length; i++) {
            final int index = i;
            Button b = new Button(this);
            b.setText(LEVEL_LABELS[i]);
            b.setAllCaps(false);
            b.setTypeface(bold);
            b.setTextSize(14);
            b.setMinHeight(0);
            b.setMinimumHeight(0);
            b.setBackgroundResource(R.drawable.bg_button_secondary);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(index == LEVELS.length - 1 ? 0 : 8);
            b.setLayoutParams(lp);
            b.setPadding(4, 18, 4, 18);
            b.setOnClickListener(v -> {
                selectedLevel = LEVELS[index];
                tintLevelButtons();
                rebuildCards();
            });
            levelButtons[i] = b;
            levelRow.addView(b);
        }
        tintLevelButtons();
    }

    private void tintLevelButtons() {
        for (int i = 0; i < levelButtons.length; i++) {
            boolean selected = LEVELS[i].equals(selectedLevel);
            int color = getColorCompat(selected ? R.color.brand_primary : R.color.surface);
            levelButtons[i].setBackgroundTintList(ColorStateList.valueOf(color));
            levelButtons[i].setTextColor(getColorCompat(selected ? R.color.text_on_color : R.color.text_primary));
        }
    }

    private void rebuildCards() {
        grid.removeAllViews();
        List<String[]> cats = myDB.getCategoriesWithCounts(selectedLevel);
        Typeface bold = Fonts.bold(this);
        Typeface regular = Fonts.regular(this);

        if (cats.isEmpty()) {
            Toast.makeText(this, R.string.no_questions, Toast.LENGTH_SHORT).show();
            return;
        }

        int gridWidth = getResources().getDisplayMetrics().widthPixels
                - (int) (2 * getResources().getDimension(R.dimen.activity_horizontal_margin));

        for (String[] entry : cats) {
            final String cat = entry[0];
            final String count = entry[1];

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setBackgroundResource(R.drawable.bg_card);
            card.setPadding(12, 20, 12, 20);
            card.setClickable(true);
            card.setFocusable(true);
            card.setContentDescription(cat + "، " + count + " سؤالاً");

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = gridWidth / 2 - 8;
            lp.height = GridLayout.LayoutParams.WRAP_CONTENT;
            lp.setMargins(6, 6, 6, 6);
            card.setLayoutParams(lp);

            TextView emoji = new TextView(this);
            emoji.setText(emojiFor(cat));
            emoji.setTextSize(34);
            emoji.setGravity(Gravity.CENTER);
            card.addView(emoji);

            TextView name = new TextView(this);
            name.setText(cat);
            name.setTypeface(bold);
            name.setTextSize(17);
            name.setTextColor(getColorCompat(R.color.text_primary));
            name.setGravity(Gravity.CENTER);
            card.addView(name);

            TextView num = new TextView(this);
            num.setText(getString(R.string.category_count, count));
            num.setTypeface(regular);
            num.setTextSize(13);
            num.setTextColor(getColorCompat(R.color.text_muted));
            num.setGravity(Gravity.CENTER);
            card.addView(num);

            card.setOnClickListener(v -> startGame(cat));
            grid.addView(card);
        }
    }

    private void startGame(String cat) {
        Intent i = new Intent(this, GameActivity.class);
        i.putExtra("cat", cat);
        if (!selectedLevel.isEmpty()) {
            i.putExtra("level", selectedLevel);
        }
        startActivity(i);
        overridePendingTransition(R.animator.activity_anime1, R.animator.activity_anime2);
    }

    private String emojiFor(String cat) {
        switch (cat) {
            case "أفعال": return "🏃";
            case "حروف جر": return "🧭";
            case "ضمائر وإشارة": return "👆";
            case "صفات": return "🎨";
            case "أدوات": return "🧩";
            case "مفردات": return "📚";
            case "قرابة": return "👨‍👩‍👧";
            case "جمل اسمية": return "📝";
            case "إعراب": return "✏️";
            case "عكس ومرادف": return "🔁";
            case "إملاء": return "🔤";
            case "فهم مقروء": return "📖";
            case "أرقام وأيام": return "🔢";
            case "أمثال": return "💡";
            default: return "⭐";
        }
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
