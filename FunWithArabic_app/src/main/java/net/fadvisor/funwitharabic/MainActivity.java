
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

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // TODO: maybe check the DB and copy/update at this stage, could be a thread!

        // زر تجريبي (Play Games لم يُنفَّذ) — يظهر في نسخة التطوير فقط
        View debugBtn = findViewById(R.id.btnPlayGames);
        if (debugBtn != null && !isDebuggable()) {
            debugBtn.setVisibility(View.GONE);
        }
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

    public void buttonsOnClick(View v) {
        switch (v.getId()) {
            case R.id.btnStart:
                Intent intent = new Intent(this, GameActivity.class);
                startActivity(intent);

                // Activity animation
                overridePendingTransition(R.animator.activity_anime1, R.animator.activity_anime2);
                break;
            case R.id.btnAboutUs:
                showAbout();
                break;
            case R.id.resultsbtn:
                startActivity(new Intent(this,Results.class));
                break;
            case R.id.btnExit:
                finish();
                break;
            default: //do nothing
                break;
        }
    }

}
