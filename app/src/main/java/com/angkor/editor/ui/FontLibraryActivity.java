package com.angkor.editor.ui;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.TextLayerItem;
import com.angkor.editor.util.FontManager;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;
import java.util.List;

public class FontLibraryActivity extends AppCompatActivity {

    private TextView tvSample;
    private LinearLayout llList;
    private TranslationManager tm;
    private ProjectRepository repo;

    private final ActivityResultLauncher<String[]> fontPicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), new ActivityResultCallback<Uri>() {
                @Override
                public void onActivityResult(Uri uri) {
                    if (uri == null) return;
                    FontManager.FontEntry imported = FontManager.importFontUri(FontLibraryActivity.this, uri);
                    if (imported != null) {
                        Toast.makeText(FontLibraryActivity.this, imported.displayName, Toast.LENGTH_SHORT).show();
                        renderFontList();
                    } else {
                        Toast.makeText(FontLibraryActivity.this, "Failed to import font", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_font_library);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.font_library_root));

        tm = TranslationManager.getInstance(this);
        repo = ProjectRepository.getInstance(this);
        tvSample = findViewById(R.id.tv_font_preview_sample);
        llList = findViewById(R.id.ll_font_list_container);

        ((TextView) findViewById(R.id.tv_font_lib_title)).setText(tm.get("font_library"));
        ((Button) findViewById(R.id.btn_import_custom_font)).setText(tm.get("import_font"));

        findViewById(R.id.btn_font_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btn_import_custom_font).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fontPicker.launch(new String[]{"font/*", "application/x-font-ttf", "application/font-sfnt", "*/*"});
            }
        });

        renderFontList();
    }

    private void renderFontList() {
        llList.removeAllViews();
        List<FontManager.FontEntry> entries = FontManager.getAllFonts(this);
        for (int i = 0; i < entries.size(); i++) {
            final FontManager.FontEntry entry = entries.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setBackgroundResource(R.drawable.bg_glass_card);
            card.setPadding(24, 18, 24, 18);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = 14;
            card.setLayoutParams(lp);

            TextView tv = new TextView(this);
            tv.setText(entry.displayName);
            tv.setTextColor(0xFFFFFFFF);
            tv.setTextSize(16f);
            tv.setTypeface(FontManager.resolveTypeface(this, entry.key, entry.filePath, "REGULAR"));
            LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tv.setLayoutParams(tvLp);
            card.addView(tv);

            Button btnApply = new Button(this);
            btnApply.setText(tm.get("ok"));
            btnApply.setMinHeight(144);
            btnApply.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    tvSample.setTypeface(FontManager.resolveTypeface(FontLibraryActivity.this, entry.key, entry.filePath, "REGULAR"));
                    List<TextLayerItem> texts = repo.getActiveProject().textLayers;
                    if (texts.isEmpty()) {
                        texts.add(new TextLayerItem("Angkor Editor"));
                    }
                    texts.get(0).fontKey = entry.key;
                    texts.get(0).customFontPath = entry.isCustom ? entry.filePath : "";
                    repo.autoSaveActive();
                    Toast.makeText(FontLibraryActivity.this, entry.displayName, Toast.LENGTH_SHORT).show();
                }
            });
            card.addView(btnApply);

            if (entry.isCustom) {
                Button btnDel = new Button(this);
                btnDel.setText(tm.get("delete"));
                btnDel.setTextColor(0xFFFF304F);
                btnDel.setMinHeight(144);
                btnDel.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        FontManager.deleteCustomFont(entry.filePath);
                        renderFontList();
                    }
                });
                card.addView(btnDel);
            }
            llList.addView(card);
        }
    }
}
