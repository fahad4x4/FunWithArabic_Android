/*
 * Copyright (c) 2015. Fahad Alduraibi
 *
 * http://www.fadvisor.net
 */

package net.fadvisor.funwitharabic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * شاشة اللعب — جولة من أسئلة بلا تكرار، تقدّم بالنجوم، وتغذية راجعة لطيفة.
 */
public class GameActivity extends Activity {

    private static final int MAX_STREAMS = 2;

    private TextView txtQ;
    private TextView feedback;
    private final Button[] btnA = new Button[4];
    private Button btnNext;
    private LinearLayout starsRow;

    private int correctA;                 // موضع الزر الذي يحمل الإجابة الصحيحة
    private final List<Integer> rndList = new ArrayList<>();
    private Random rndValue;
    private DataBaseHelper myDB;

    private SoundPool mySoundPool;
    private int sound_correct, sound_wrong, sound_select, sound_celebrate;
    private boolean loaded_correct, loaded_wrong, loaded_select, loaded_celebrate;
    private boolean soundOn;

    private int totalQuestions;           // 5 أو 10 حسب الإعدادات، وبحدّ عدد أسئلة الفئة
    private int answeredCount;
    private int correctCount;
    private int wrongCount;
    private boolean answered;             // هل أُجيب على السؤال الحالي؟
    private boolean tashkeelOn;

    /** معرّفات الأسئلة المرشّحة (فئة/مستوى) بترتيب عشوائي — بلا تكرار داخل الجولة */
    private final List<Integer> pool = new ArrayList<>();
    private int poolIndex;
    private String filterCat;
    private String filterLevel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        soundOn = Prefs.isSoundOn(this);
        tashkeelOn = Prefs.isTashkeelOn(this);
        totalQuestions = Prefs.questionsPerRound(this);

        initSounds();

        txtQ = findViewById(R.id.txtQ);
        feedback = findViewById(R.id.feedback);
        btnNext = findViewById(R.id.btnNext);
        starsRow = findViewById(R.id.starsRow);

        Typeface naskh = Fonts.naskh(this);
        Typeface bold = Fonts.bold(this);
        txtQ.setTypeface(naskh);
        feedback.setTypeface(bold);
        btnNext.setTypeface(bold);
        btnNext.setOnClickListener(v -> onNextPressed());

        int[] ids = {R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3};
        for (int i = 0; i < 4; i++) {
            btnA[i] = findViewById(ids[i]);
            btnA[i].setTypeface(bold);
            final int index = i;
            btnA[i].setOnClickListener(v -> onAnswer(index));
        }

        for (int i = 0; i < 4; i++) {
            rndList.add(i);
        }
        rndValue = new Random();

        myDB = new DataBaseHelper(this);
        myDB.openDataBase();

        filterCat = getIntent().getStringExtra("cat");
        filterLevel = getIntent().getStringExtra("level");
        pool.addAll(myDB.getQuestionIds(filterCat, filterLevel));
        Collections.shuffle(pool);

        if (pool.isEmpty()) {
            Toast.makeText(this, R.string.no_questions, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        buildStarsRow();
        startNewGame();
    }

    private void initSounds() {
        if (Build.VERSION.SDK_INT < 21) {
            mySoundPool = new SoundPool(MAX_STREAMS, AudioManager.STREAM_MUSIC, 0);
        } else {
            AudioAttributes attr = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            mySoundPool = new SoundPool.Builder().setAudioAttributes(attr)
                    .setMaxStreams(MAX_STREAMS).build();
        }

        mySoundPool.setOnLoadCompleteListener((soundPool, sampleId, status) -> {
            if (sampleId == sound_correct) loaded_correct = true;
            else if (sampleId == sound_wrong) loaded_wrong = true;
            else if (sampleId == sound_select) loaded_select = true;
            else if (sampleId == sound_celebrate) loaded_celebrate = true;
        });

        sound_correct = mySoundPool.load(this, R.raw.sound_correct, 1);
        sound_wrong = mySoundPool.load(this, R.raw.sound_wrong, 1);
        sound_select = mySoundPool.load(this, R.raw.sound_select, 1);
        sound_celebrate = mySoundPool.load(this, R.raw.sound_celebrate, 1);
    }

    private void play(int soundId, boolean loaded) {
        if (soundOn && loaded) {
            mySoundPool.play(soundId, 1, 1, 1, 0, 1);
        }
    }

    /** صفّ النجوم: نجمة لكل سؤال في الجولة. */
    private void buildStarsRow() {
        starsRow.removeAllViews();
        int size = (int) getResources().getDimension(R.dimen.space_l);
        for (int i = 0; i < totalQuestions; i++) {
            ImageView star = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMarginStart(2);
            star.setLayoutParams(lp);
            star.setImageResource(R.drawable.star_empty);
            star.setContentDescription(getString(R.string.cd_star));
            starsRow.addView(star);
        }
    }

    private void refreshStars() {
        for (int i = 0; i < starsRow.getChildCount(); i++) {
            ((ImageView) starsRow.getChildAt(i))
                    .setImageResource(i < answeredCount ? R.drawable.star_filled : R.drawable.star_empty);
        }
    }

    private void startNewGame() {
        Collections.shuffle(pool);
        poolIndex = 0;
        totalQuestions = Math.max(1, Math.min(Prefs.questionsPerRound(this), pool.size()));
        buildStarsRow();
        answeredCount = 0;
        correctCount = 0;
        wrongCount = 0;
        refreshStars();
        fetchNewQ();
    }

    private void fetchNewQ() {
        answered = false;
        feedback.setVisibility(View.INVISIBLE);
        btnNext.setVisibility(View.INVISIBLE);

        for (int i = 0; i < 4; i++) {
            btnA[i].setEnabled(true);
            btnA[i].setBackgroundTintList(ColorStateList.valueOf(answerColor(i)));
            btnA[i].setText("");
        }

        Cursor mCursor = myDB.getData(String.valueOf(nextId()));
        if (mCursor.moveToFirst()) {
            String question = mCursor.getString(1);
            txtQ.setText(tashkeelOn ? qParser(question) : qtParser(qParser(question)));

            Collections.shuffle(rndList);
            correctA = rndList.get(0);                       // a1 هو الصحيح دائماً
            btnA[correctA].setText(mCursor.getString(2));
            btnA[rndList.get(1)].setText(mCursor.getString(3));
            btnA[rndList.get(2)].setText(mCursor.getString(4));
            btnA[rndList.get(3)].setText(mCursor.getString(5));
        }
        mCursor.close();
    }

    private int answerColor(int index) {
        int[] colors = {R.color.answer_1, R.color.answer_2, R.color.answer_3, R.color.answer_4};
        return getColorCompat(colors[index]);
    }

    private int getColorCompat(int resId) {
        return Build.VERSION.SDK_INT >= 23
                ? getResources().getColor(resId, getTheme())
                : getResources().getColor(resId);
    }

    private void onAnswer(int index) {
        if (answered) {
            return;                                          // نقرة ثانية لا تُحتسب
        }
        answered = true;
        for (int i = 0; i < 4; i++) {
            btnA[i].setEnabled(false);
        }

        boolean isCorrect = index == correctA;
        if (isCorrect) {
            correctCount++;
            feedback.setText(R.string.correct_feedback);
            feedback.setTextColor(getColorCompat(R.color.brand_success));
            play(sound_correct, loaded_correct);
        } else {
            wrongCount++;
            feedback.setText(R.string.wrong_feedback);
            feedback.setTextColor(getColorCompat(R.color.brand_secondary));
            play(sound_wrong, loaded_wrong);
        }

        // إبراز الصحيح دائماً، وتخفيت الباقي — بلا ✘ حمراء صارمة
        for (int i = 0; i < 4; i++) {
            int color = (i == correctA)
                    ? getColorCompat(R.color.answer_correct)
                    : getColorCompat(R.color.answer_dim);
            btnA[i].setBackgroundTintList(ColorStateList.valueOf(color));
            btnA[i].setTextColor(i == correctA ? Color.WHITE : getColorCompat(R.color.text_muted));
        }

        answeredCount++;
        refreshStars();
        feedback.setVisibility(View.VISIBLE);
        btnNext.setVisibility(View.VISIBLE);
        btnNext.setText(answeredCount >= totalQuestions ? R.string.round_finished : R.string.next);
    }

    private void onNextPressed() {
        play(sound_select, loaded_select);
        if (answeredCount >= totalQuestions) {
            finishTheGame();
        } else {
            fetchNewQ();
        }
    }

    /** 1–3 نجوم حسب نسبة الإجابات الصحيحة — لا أرقام سالبة. */
    private int earnedStars() {
        if (answeredCount == 0) return 1;
        double ratio = (double) correctCount / answeredCount;
        if (ratio >= 0.8) return 3;
        if (ratio >= 0.5) return 2;
        return 1;
    }

    private void finishTheGame() {
        play(sound_celebrate, loaded_celebrate);
        int stars = earnedStars();

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(android.view.Gravity.CENTER);
        content.setPadding(0, 32, 0, 8);

        LinearLayout starsView = new LinearLayout(this);
        starsView.setGravity(android.view.Gravity.CENTER);
        int size = (int) getResources().getDimension(R.dimen.space_xl);
        for (int i = 0; i < 3; i++) {
            ImageView star = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMarginStart(6);
            star.setLayoutParams(lp);
            star.setImageResource(i < stars ? R.drawable.star_filled : R.drawable.star_empty);
            starsView.addView(star);
        }
        content.addView(starsView);

        TextView message = new TextView(this);
        message.setText(getString(R.string.round_result, correctCount, totalQuestions));
        message.setTypeface(Fonts.regular(this));
        message.setTextSize(18);
        message.setPadding(0, 16, 0, 0);
        message.setGravity(android.view.Gravity.CENTER);
        content.addView(message);

        new AlertDialog.Builder(this)
                .setTitle(R.string.round_finished)
                .setView(content)
                .setPositiveButton(R.string.play_again, (d, w) -> startNewGame())
                .setNeutralButton(R.string.save_score, (d, w) -> saveResult(stars))
                .setNegativeButton(R.string.go_home, (d, w) -> finish())
                .setCancelable(false)
                .show();
    }

    private void saveResult(final int stars) {
        final EditText name = new EditText(this);
        name.setHint(R.string.player_name_hint);
        name.setTypeface(Fonts.regular(this));

        new AlertDialog.Builder(this)
                .setTitle(R.string.save_score)
                .setView(name)
                .setCancelable(false)
                .setNegativeButton(R.string.about_close, null)
                .setPositiveButton(R.string.save, (d, w) -> {
                    myDB.addResult(name.getText().toString(), correctCount, wrongCount, stars);
                    finish();
                })
                .show();
    }

    /** التالي في المجموعة، ويُعاد الخلط عند نفادها */
    private int nextId() {
        if (poolIndex >= pool.size()) {
            Collections.shuffle(pool);
            poolIndex = 0;
        }
        return pool.get(poolIndex++);
    }

    private String qParser(String strQ) {
        return strQ.replace("*", "......");
    }

    /** إزالة التشكيل — يُستخدم عند إيقاف «إظهار التشكيل» في الإعدادات. */
    private String qtParser(String strQ) {
        return strQ.replaceAll("[\\u064B-\\u0653]", "");
    }

    @Override
    public void onBackPressed() {
        finish();
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.animator.activity_anime2reverse, R.animator.activity_anime1reverse);
    }

    @Override
    protected void onDestroy() {
        if (myDB != null) myDB.close();
        if (mySoundPool != null) mySoundPool.release();
        super.onDestroy();
    }
}
