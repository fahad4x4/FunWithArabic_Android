package net.fadvisor.funwitharabic;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;

/** شاشة الإعدادات: الأصوات، التشكيل، طول الجولة. */
public class Settings extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        TextView title = findViewById(R.id.settingsTitle);
        title.setTypeface(Fonts.bold(this));

        Switch sound = findViewById(R.id.switchSound);
        sound.setChecked(Prefs.isSoundOn(this));
        sound.setOnCheckedChangeListener((v, checked) -> Prefs.setSoundOn(this, checked));

        Switch tashkeel = findViewById(R.id.switchTashkeel);
        tashkeel.setChecked(Prefs.isTashkeelOn(this));
        tashkeel.setOnCheckedChangeListener((v, checked) -> Prefs.setTashkeelOn(this, checked));

        Switch longRound = findViewById(R.id.switchLongRound);
        longRound.setChecked(Prefs.questionsPerRound(this) == 10);
        longRound.setOnCheckedChangeListener((v, checked) -> Prefs.setLongRound(this, checked));

        Button back = findViewById(R.id.btnBackSettings);
        back.setTypeface(Fonts.bold(this));
        back.setOnClickListener(v -> finish());
    }
}
