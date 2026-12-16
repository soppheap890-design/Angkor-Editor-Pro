package com.angkor.editor.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AlphaAnimation;
import android.view.animation.AnimationSet;
import android.view.animation.ScaleAnimation;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import com.angkor.editor.util.TranslationManager;
import com.example.R;

public class SplashActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable launchMainRunnable = new Runnable() {
        @Override
        public void run() {
            startActivity(new Intent(SplashActivity.this, MainActivity.class));
            finish();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        TranslationManager tm = TranslationManager.getInstance(this);
        TextView tagline = findViewById(R.id.splash_tagline);
        tagline.setText(tm.get("splash_tagline"));

        ImageView logo = findViewById(R.id.splash_logo);
        AnimationSet animSet = new AnimationSet(true);
        AlphaAnimation fade = new AlphaAnimation(0.2f, 1.0f);
        fade.setDuration(750L);
        ScaleAnimation scale = new ScaleAnimation(0.84f, 1.0f, 0.84f, 1.0f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f, ScaleAnimation.RELATIVE_TO_SELF, 0.5f);
        scale.setDuration(750L);
        animSet.addAnimation(fade);
        animSet.addAnimation(scale);
        logo.startAnimation(animSet);

        handler.postDelayed(launchMainRunnable, 1300L);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(launchMainRunnable);
    }
}
