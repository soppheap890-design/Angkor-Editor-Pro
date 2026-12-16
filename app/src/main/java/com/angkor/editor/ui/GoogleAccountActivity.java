package com.angkor.editor.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import com.angkor.editor.auth.GoogleAuthManager;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;

public class GoogleAccountActivity extends AppCompatActivity {

    private GoogleAuthManager authManager;
    private TranslationManager tm;
    private TextView tvName;
    private TextView tvEmail;
    private TextView tvStatus;
    private Button btnSignIn;
    private Button btnSignOut;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_google_account);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.google_account_root));

        authManager = new GoogleAuthManager(this);
        tm = TranslationManager.getInstance(this);

        ((TextView) findViewById(R.id.tv_google_title)).setText(tm.get("google_account"));
        tvName = findViewById(R.id.tv_google_name);
        tvEmail = findViewById(R.id.tv_google_email);
        tvStatus = findViewById(R.id.tv_google_status);
        btnSignIn = findViewById(R.id.btn_google_sign_in);
        btnSignOut = findViewById(R.id.btn_google_sign_out);

        btnSignIn.setText(tm.get("sign_in_google"));
        btnSignOut.setText(tm.get("sign_out"));

        findViewById(R.id.btn_google_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnSignIn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tvStatus.setText("Connecting to Google...");
                authManager.signIn(GoogleAccountActivity.this, new GoogleAuthManager.AuthCallback() {
                    @Override
                    public void onSuccess(final String name, final String email, String photoUrl) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                tvStatus.setText("Signed in");
                                refreshUi();
                            }
                        });
                    }

                    @Override
                    public void onError(final String message) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                tvStatus.setText(message);
                                refreshUi();
                            }
                        });
                    }
                });
            }
        });

        btnSignOut.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                authManager.signOut(GoogleAccountActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                tvStatus.setText("Signed out");
                                refreshUi();
                            }
                        });
                    }
                });
            }
        });

        refreshUi();
    }

    private void refreshUi() {
        if (authManager.isSignedIn()) {
            tvName.setText(authManager.getDisplayName());
            tvEmail.setText(authManager.getEmail());
            btnSignIn.setVisibility(View.GONE);
            btnSignOut.setVisibility(View.VISIBLE);
        } else {
            tvName.setText("Not Signed In");
            tvEmail.setText("");
            btnSignIn.setVisibility(View.VISIBLE);
            btnSignOut.setVisibility(View.GONE);
            if (!GoogleAuthManager.isClientIdConfigured()) {
                tvStatus.setText("Set GOOGLE_WEB_CLIENT_ID in the AI Studio Secrets panel to enable Credential Manager Google Sign-In.");
            }
        }
    }
}
