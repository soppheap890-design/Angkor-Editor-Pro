package com.angkor.editor.ui;

import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import com.angkor.editor.media.BackgroundRemoverHelper;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BackgroundRemoverActivity extends AppCompatActivity {

    private ImageView ivBefore;
    private ImageView ivAfter;
    private SwitchCompat swGreenScreen;
    private RadioButton rbTransparent;
    private RadioButton rbBlur;

    private Bitmap sourceBitmap;
    private Bitmap processedBitmap;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<PickVisualMediaRequest> imagePicker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), new ActivityResultCallback<Uri>() {
                @Override
                public void onActivityResult(Uri uri) {
                    if (uri == null) return;
                    try {
                        InputStream is = getContentResolver().openInputStream(uri);
                        if (is == null) return;
                        Bitmap raw = BitmapFactory.decodeStream(is);
                        is.close();
                        if (raw != null) {
                            int maxDim = 960;
                            int w = raw.getWidth();
                            int h = raw.getHeight();
                            if (w > maxDim || h > maxDim) {
                                float scale = Math.min((float) maxDim / w, (float) maxDim / h);
                                sourceBitmap = Bitmap.createScaledBitmap(raw, Math.round(w * scale), Math.round(h * scale), true);
                            } else {
                                sourceBitmap = raw;
                            }
                            ivBefore.setImageBitmap(sourceBitmap);
                            ivAfter.setImageBitmap(null);
                            processedBitmap = null;
                        }
                    } catch (Exception e) {
                        Toast.makeText(BackgroundRemoverActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bg_remover);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.bg_remover_root));

        TranslationManager tm = TranslationManager.getInstance(this);
        ((TextView) findViewById(R.id.tv_bg_title)).setText(tm.get("bg_remover"));

        ivBefore = findViewById(R.id.iv_bg_before);
        ivAfter = findViewById(R.id.iv_bg_after);
        swGreenScreen = findViewById(R.id.sw_bg_greenscreen);
        rbTransparent = findViewById(R.id.rb_bg_transparent);
        rbBlur = findViewById(R.id.rb_bg_blur);

        findViewById(R.id.btn_bg_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btn_bg_pick_image).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                imagePicker.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
            }
        });

        findViewById(R.id.btn_bg_process).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (sourceBitmap == null) {
                    Toast.makeText(BackgroundRemoverActivity.this, "Select an image first", Toast.LENGTH_SHORT).show();
                    return;
                }
                final boolean green = swGreenScreen.isChecked();
                final boolean useBlur = rbBlur.isChecked();
                final boolean useAlpha = rbTransparent.isChecked();
                executor.execute(new Runnable() {
                    @Override
                    public void run() {
                        final Bitmap out = useBlur
                                ? BackgroundRemoverHelper.blurBackgroundComposite(sourceBitmap, green)
                                : BackgroundRemoverHelper.removeBackgroundChromaOrSubject(sourceBitmap, green, Color.parseColor("#08090D"), useAlpha);
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                processedBitmap = out;
                                ivAfter.setImageBitmap(out);
                            }
                        });
                    }
                });
            }
        });

        findViewById(R.id.btn_bg_save_gallery).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (processedBitmap == null) {
                    Toast.makeText(BackgroundRemoverActivity.this, "Process an image first", Toast.LENGTH_SHORT).show();
                    return;
                }
                savePngToGallery(processedBitmap);
            }
        });
    }

    private void savePngToGallery(final Bitmap bmp) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String name = "Angkor_Cutout_" + System.currentTimeMillis() + ".png";
                    Uri collection = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                            ? MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                            : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                    cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/AngkorEditor");
                        cv.put(MediaStore.Images.Media.IS_PENDING, 1);
                    }
                    Uri uri = getContentResolver().insert(collection, cv);
                    if (uri == null) throw new IllegalStateException("Insert failed");
                    OutputStream os = getContentResolver().openOutputStream(uri);
                    if (os == null) throw new IllegalStateException("Stream failed");
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
                    os.close();
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ContentValues done = new ContentValues();
                        done.put(MediaStore.Images.Media.IS_PENDING, 0);
                        getContentResolver().update(uri, done, null, null);
                    }
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(BackgroundRemoverActivity.this, "Saved PNG to Gallery", Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(BackgroundRemoverActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        });
    }
}
