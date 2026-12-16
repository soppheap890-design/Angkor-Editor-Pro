package com.angkor.editor.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;

public class AboutMeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about_me);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.about_me_root));

        TranslationManager tm = TranslationManager.getInstance(this);
        ((TextView) findViewById(R.id.tv_about_title)).setText(tm.get("about_me"));

        String versionName = "1.0.2";
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (pi.versionName != null) versionName = pi.versionName;
        } catch (Exception ignored) {
        }

        TextView tvMeta = findViewById(R.id.tv_about_app_meta);
        tvMeta.setText("Angkor Editor v" + versionName + "\nPackage: " + getPackageName() + "\nTarget: Android 13+");

        findViewById(R.id.btn_about_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btn_social_telegram).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUrl("https://t.me/ur_pheap");
            }
        });
        findViewById(R.id.btn_social_youtube).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUrl("https://www.youtube.com");
            }
        });
        findViewById(R.id.btn_social_tiktok).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUrl("https://www.tiktok.com");
            }
        });
        findViewById(R.id.btn_social_facebook).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUrl("https://www.facebook.com");
            }
        });

        findViewById(R.id.btn_about_privacy).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(AboutMeActivity.this)
                        .setTitle("Privacy Policy & Terms")
                        .setMessage("Angkor Editor processes your video, photo, and audio media locally on your device. "
                                + "AI prompts are only sent to Gemini when you explicitly tap an AI generation button. "
                                + "Google Sign-In uses Android Credential Manager without storing passwords.")
                        .setPositiveButton("OK", null)
                        .show();
            }
        });
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, url, Toast.LENGTH_SHORT).show();
        }
    }
}
