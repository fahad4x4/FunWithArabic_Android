package net.fadvisor.funwitharabic;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * «من يلعب؟» — بطاقات اللاعبين المحفوظين، أو لاعب جديد، أو ضيف.
 * الطفل لا يكتب شيئاً هنا: يختار بطاقته فقط؛ والكتابة مرة واحدة للأب.
 */
public class PlayerActivity extends Activity {

    private static final String[] EMOJIS = {"🐣", "🦁", "🐼", "🐱", "🦊", "🐢"};

    private DataBaseHelper myDB;
    private GridLayout grid;
    private String pendingEmoji = EMOJIS[0];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_players);

        TextView title = findViewById(R.id.playersTitle);
        title.setTypeface(Fonts.bold(this));

        grid = findViewById(R.id.playersGrid);

        myDB = new DataBaseHelper(this);
        myDB.openDataBase();

        Button back = findViewById(R.id.btnBackPlayers);
        back.setTypeface(Fonts.bold(this));
        back.setOnClickListener(v -> finish());

        Button guest = findViewById(R.id.btnGuest);
        guest.setTypeface(Fonts.bold(this));
        guest.setOnClickListener(v -> chooseGuest());

        buildCards();
    }

    private void buildCards() {
        grid.removeAllViews();
        List<String[]> players = myDB.getPlayers();

        int width = getResources().getDisplayMetrics().widthPixels
                - (int) (2 * getResources().getDimension(R.dimen.activity_horizontal_margin));

        for (String[] p : players) {
            final long id = Long.parseLong(p[0]);
            final String name = p[1];
            final String emoji = p[2] == null || p[2].isEmpty() ? "🐣" : p[2];
            grid.addView(makeCard(emoji, name, () -> choosePlayer(id, name, emoji), width));
        }

        grid.addView(makeCard("➕", getString(R.string.new_player), this::askNewPlayer, width));
    }

    private LinearLayout makeCard(String emoji, String label, Runnable onClick, int gridWidth) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(12, 18, 12, 18);
        card.setClickable(true);
        card.setFocusable(true);
        card.setContentDescription(label);

        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = gridWidth / 2 - 8;
        lp.height = GridLayout.LayoutParams.WRAP_CONTENT;
        lp.setMargins(6, 6, 6, 6);
        card.setLayoutParams(lp);

        TextView e = new TextView(this);
        e.setText(emoji);
        e.setTextSize(38);
        e.setGravity(Gravity.CENTER);
        card.addView(e);

        TextView t = new TextView(this);
        t.setText(label);
        t.setTypeface(Fonts.bold(this));
        t.setTextSize(17);
        t.setTextColor(getColorCompat(R.color.text_primary));
        t.setGravity(Gravity.CENTER);
        card.addView(t);

        card.setOnClickListener(v -> onClick.run());
        return card;
    }

    private void choosePlayer(long id, String name, String emoji) {
        Prefs.setPlayerId(this, id);
        Prefs.setPlayerName(this, name);
        Prefs.setPlayerEmoji(this, emoji);
        goToCategories();
    }

    private void chooseGuest() {
        Prefs.setPlayerId(this, -1);
        Prefs.setPlayerName(this, getString(R.string.guest_name));
        Prefs.setPlayerEmoji(this, "🐣");
        goToCategories();
    }

    private void goToCategories() {
        startActivity(new Intent(this, CategoriesActivity.class));
        overridePendingTransition(R.animator.activity_anime1, R.animator.activity_anime2);
    }

    /**
     * حوار إنشاء لاعب — تخطيط مستقل بلا AlertDialog، حتى لا تغطّي لوحة المفاتيح
     * زرّ «إضافة». وبعد الحفظ تُحدَّث القائمة فوراً ثم ننتقل.
     */
    private void askNewPlayer() {
        pendingEmoji = EMOJIS[0];
        View view = getLayoutInflater().inflate(R.layout.dialog_new_player, null);

        final EditText name = view.findViewById(R.id.inputName);
        LinearLayout emojiRow = view.findViewById(R.id.emojiRow);

        final Dialog dialog = new Dialog(this);
        dialog.setContentView(view);
        dialog.setCanceledOnTouchOutside(true);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_card);
            dialog.getWindow().setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.92),
                    WindowManager.LayoutParams.WRAP_CONTENT);
        }

        final TextView[] choices = new TextView[EMOJIS.length];
        for (int i = 0; i < EMOJIS.length; i++) {
            final String emoji = EMOJIS[i];
            TextView tv = new TextView(this);
            tv.setText(emoji);
            tv.setTextSize(26);
            tv.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tv.setLayoutParams(lp);
            tv.setPadding(4, 10, 4, 10);
            tv.setOnClickListener(v -> {
                pendingEmoji = emoji;
                tintEmojiChoices(choices, emoji);
            });
            choices[i] = tv;
            emojiRow.addView(tv);
        }
        tintEmojiChoices(choices, pendingEmoji);

        view.findViewById(R.id.btnCancelPlayer).setOnClickListener(v -> dialog.dismiss());
        view.findViewById(R.id.btnSavePlayer).setOnClickListener(v -> {
            String n = name.getText().toString().trim();
            if (n.isEmpty()) {
                Toast.makeText(this, R.string.player_name_hint, Toast.LENGTH_SHORT).show();
                return;
            }
            long id = myDB.addPlayer(n, pendingEmoji);
            buildCards();                 // يظهر اللاعب فوراً
            dialog.dismiss();
            choosePlayer(id, n, pendingEmoji);
        });

        dialog.show();
        name.requestFocus();
    }

    private void tintEmojiChoices(TextView[] choices, String selected) {
        for (TextView c : choices) {
            boolean on = c.getText().toString().equals(selected);
            c.setBackgroundResource(R.drawable.bg_button_secondary);
            c.setBackgroundTintList(ColorStateList.valueOf(
                    getColorCompat(on ? R.color.surface_muted : R.color.surface)));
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
