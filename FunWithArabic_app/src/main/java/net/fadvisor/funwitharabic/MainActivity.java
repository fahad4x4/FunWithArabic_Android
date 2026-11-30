/*
 * Copyright (c) 2015. Fahad Alduraibi
 *
 * http://www.fadvisor.net
 */

package net.fadvisor.funwitharabic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TextView title = findViewById(R.id.appTitle);
        TextView subtitle = findViewById(R.id.subtitle);
        Button play = findViewById(R.id.btnPlay);
        Button results = findViewById(R.id.btnResults);
        Button settings = findViewById(R.id.btnSettings);
        Button about = findViewById(R.id.btnAbout);

        title.setTypeface(Fonts.bold(this));
        subtitle.setTypeface(Fonts.regular(this));
        play.setTypeface(Fonts.bold(this));
        results.setTypeface(Fonts.bold(this));
        settings.setTypeface(Fonts.bold(this));
        about.setTypeface(Fonts.bold(this));

        play.setOnClickListener(v -> {
            startActivity(new Intent(this, CategoriesActivity.class));
            overridePendingTransition(R.animator.activity_anime1, R.animator.activity_anime2);
        });
        results.setOnClickListener(v -> startActivity(new Intent(this, Results.class)));
        settings.setOnClickListener(v -> startActivity(new Intent(this, Settings.class)));
        about.setOnClickListener(v -> showAbout());
    }

    private boolean isDebuggable() {
        return (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
    }

    /** «عن البرنامج»: الاسم والإصدار وشكر المؤلف الأصلي ورابط الترخيص. */
    private void showAbout() {
        String version = "";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
            // اسم الحزمة ثابت، لكن نتجاهل الخطأ بدل إسقاط الشاشة
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.about_title)
                .setMessage(getString(R.string.about_message, version))
                .setPositiveButton(R.string.about_license, (dialog, which) -> {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW,
                                Uri.parse(getString(R.string.about_license_url))));
                    } catch (Exception ignored) {
                        // لا يوجد متصفح — نتجاهل بهدوء
                    }
                })
                .setNegativeButton(R.string.about_close, null)
                .show();
    }
}
