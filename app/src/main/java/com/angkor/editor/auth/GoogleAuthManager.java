package com.angkor.editor.auth;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialException;
import com.example.BuildConfig;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import java.util.concurrent.Executors;

public class GoogleAuthManager {

    private static final String PREFS = "angkor_google_auth";
    private static final String KEY_NAME = "name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_PHOTO = "photo";
    private static final String KEY_SIGNED_IN = "signed_in";

    public interface AuthCallback {
        void onSuccess(String name, String email, String photoUrl);
        void onError(String message);
    }

    private final SharedPreferences prefs;

    public GoogleAuthManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isSignedIn() {
        return prefs.getBoolean(KEY_SIGNED_IN, false);
    }

    public String getDisplayName() {
        return prefs.getString(KEY_NAME, "");
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public String getPhotoUrl() {
        return prefs.getString(KEY_PHOTO, "");
    }

    public static boolean isClientIdConfigured() {
        String id = BuildConfig.GOOGLE_WEB_CLIENT_ID;
        return id != null && !id.trim().isEmpty() && !"MY_GOOGLE_WEB_CLIENT_ID".equals(id.trim());
    }

    public void signIn(Context activityContext, final AuthCallback callback) {
        if (!isClientIdConfigured()) {
            callback.onError("GOOGLE_WEB_CLIENT_ID is not set. Configure GOOGLE_WEB_CLIENT_ID in the AI Studio Secrets panel.");
            return;
        }
        CredentialManager cm = CredentialManager.create(activityContext);
        GetGoogleIdOption googleIdOption = new GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build();

        cm.getCredentialAsync(
                activityContext,
                request,
                new CancellationSignal(),
                Executors.newSingleThreadExecutor(),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        Credential cred = response.getCredential();
                        if (cred instanceof CustomCredential
                                && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(cred.getType())) {
                            GoogleIdTokenCredential googleCred = GoogleIdTokenCredential.createFrom(cred.getData());
                            String name = googleCred.getDisplayName() != null ? googleCred.getDisplayName() : "Google User";
                            String email = googleCred.getId();
                            String photo = googleCred.getProfilePictureUri() != null
                                    ? googleCred.getProfilePictureUri().toString()
                                    : "";
                            prefs.edit()
                                    .putBoolean(KEY_SIGNED_IN, true)
                                    .putString(KEY_NAME, name)
                                    .putString(KEY_EMAIL, email)
                                    .putString(KEY_PHOTO, photo)
                                    .apply();
                            callback.onSuccess(name, email, photo);
                        } else {
                            callback.onError("Unexpected credential type");
                        }
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        callback.onError(e.getMessage() != null ? e.getMessage() : "Google Sign-In cancelled or failed");
                    }
                }
        );
    }

    public void signOut(Context activityContext, final Runnable onDone) {
        prefs.edit().clear().apply();
        CredentialManager cm = CredentialManager.create(activityContext);
        cm.clearCredentialStateAsync(
                new ClearCredentialStateRequest(),
                new CancellationSignal(),
                Executors.newSingleThreadExecutor(),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override
                    public void onResult(Void unused) {
                        if (onDone != null) onDone.run();
                    }

                    @Override
                    public void onError(@NonNull ClearCredentialException e) {
                        if (onDone != null) onDone.run();
                    }
                }
        );
    }
}
