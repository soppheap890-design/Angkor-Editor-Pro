package com.angkor.editor.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import androidx.appcompat.app.AppCompatActivity;

import com.angkor.editor.util.WindowInsetsHelper;
import com.example.R;

public class SplashActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable navigateRunnable = new Runnable() {
        @Override
        public void run() {
            Intent intent = new Intent(SplashActivity.this, HomeActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        View root = findViewById(R.id.splash_root);
        WindowInsetsHelper.enableDarkEdgeToEdge(this, root);

        ((android.widget.TextView) findViewById(R.id.tv_splash_subtitle))
                .setText(com.angkor.editor.util.TranslationManager.get(this, "studio_subtitle"));
        ((android.widget.TextView) findViewById(R.id.tv_splash_loading))
                .setText(com.angkor.editor.util.TranslationManager.get(this, "splash_loading"));
        com.angkor.editor.util.TranslationManager.applyAdaptiveFonts(this, root);

        View card = findViewById(R.id.splash_center_card);
        card.setScaleX(0.86f);
        card.setScaleY(0.86f);
        card.setAlpha(0f);
        card.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(650L)
                .setInterpolator(new OvershootInterpolator(1.05f))
                .start();

        handler.postDelayed(navigateRunnable, 1500L);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(navigateRunnable);
    }
}
