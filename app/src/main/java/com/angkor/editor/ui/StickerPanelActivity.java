package com.angkor.editor.ui;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.angkor.editor.data.ProjectRepository;
import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.ImageLayerItem;
import com.angkor.editor.util.TranslationManager;
import com.angkor.editor.util.UiInsetsHelper;
import com.example.R;
import java.util.List;

public class StickerPanelActivity extends AppCompatActivity {

    private static final String[] CATEGORIES = new String[]{
            "Emoji", "Gaming", "Funny", "Neon", "Khmer", "Custom Stickers"
    };

    private ProjectRepository repo;
    private TranslationManager tm;
    private String selectedCat = "Emoji";

    private LinearLayout llCats;
    private LinearLayout llGrid;
    private LinearLayout llActiveList;

    private final ActivityResultLauncher<PickVisualMediaRequest> customPicker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), new ActivityResultCallback<Uri>() {
                @Override
                public void onActivityResult(Uri uri) {
                    if (uri == null) return;
                    repo.pushUndoSnapshot();
                    ImageLayerItem item = new ImageLayerItem(uri.toString(), "", true, "CUSTOM");
                    repo.getActiveProject().imageLayers.add(item);
                    repo.autoSaveActive();
                    renderActiveStickers();
                    Toast.makeText(StickerPanelActivity.this, tm.get("save"), Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sticker_panel);
        UiInsetsHelper.applySystemBarInsets(findViewById(R.id.sticker_panel_root));

        repo = ProjectRepository.getInstance(this);
        tm = TranslationManager.getInstance(this);

        ((TextView) findViewById(R.id.tv_sticker_panel_title)).setText(tm.get("sticker_panel"));
        llCats = findViewById(R.id.ll_sticker_cats);
        llGrid = findViewById(R.id.ll_sticker_grid);
        llActiveList = findViewById(R.id.ll_active_stickers_list);

        findViewById(R.id.btn_sticker_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btn_sticker_import_custom).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                customPicker.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
            }
        });

        renderCategories();
        renderGrid();
        renderActiveStickers();
    }

    private void renderCategories() {
        llCats.removeAllViews();
        for (int i = 0; i < CATEGORIES.length; i++) {
            final String cat = CATEGORIES[i];
            Button b = new Button(this);
            b.setText(cat);
            b.setTextColor(0xFFFFFFFF);
            b.setBackgroundColor(cat.equals(selectedCat) ? 0xFF287BFF : 0xFF191D28);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, 144);
            lp.rightMargin = 10;
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedCat = cat;
                    renderCategories();
                    renderGrid();
                }
            });
            llCats.addView(b);
        }
    }

    private void renderGrid() {
        llGrid.removeAllViews();
        String[] tokens;
        if ("Gaming".equals(selectedCat)) {
            tokens = new String[]{"🎮", "🏆", "⚔️", "🔥", "💎", "👾", "🕹️", "🚀"};
        } else if ("Funny".equals(selectedCat)) {
            tokens = new String[]{"😂", "🤣", "😎", "😜", "🤯", "🥳", "👻", "🤡"};
        } else if ("Neon".equals(selectedCat)) {
            tokens = new String[]{"⚡", "🌈", "💥", "💫", "🔮", "🎆", "🟣", "🔵"};
        } else if ("Khmer".equals(selectedCat)) {
            tokens = new String[]{"🇰🇭", "🙏", "🏛️", "🪷", "សួស្តី", "អង្គរ", "ស្នេហា", "ជយោ!"};
        } else if ("Custom Stickers".equals(selectedCat)) {
            tokens = new String[]{"🖼️", "✨", "🎨", "➕"};
        } else {
            tokens = new String[]{"😀", "❤️", "💯", "🎉", "🌟", "👑", "🎶", "👍"};
        }

        LinearLayout row = null;
        for (int i = 0; i < tokens.length; i++) {
            if (i % 4 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                llGrid.addView(row);
            }
            final String token = tokens[i];
            Button tile = new Button(this);
            tile.setText(token);
            tile.setTextSize(18f);
            tile.setTextColor(0xFFFFFFFF);
            tile.setBackgroundColor(0xFF10131B);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 144, 1f);
            lp.setMargins(6, 6, 6, 6);
            tile.setLayoutParams(lp);
            tile.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if ("Custom Stickers".equals(selectedCat) && "➕".equals(token)) {
                        customPicker.launch(new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                                .build());
                        return;
                    }
                    repo.pushUndoSnapshot();
                    ImageLayerItem item = new ImageLayerItem("", token, true, selectedCat.toUpperCase());
                    repo.getActiveProject().imageLayers.add(item);
                    repo.autoSaveActive();
                    renderActiveStickers();
                    Toast.makeText(StickerPanelActivity.this, "+ " + token, Toast.LENGTH_SHORT).show();
                }
            });
            if (row != null) row.addView(tile);
        }
    }

    private void renderActiveStickers() {
        llActiveList.removeAllViews();
        final EditorProject p = repo.getActiveProject();
        List<ImageLayerItem> items = p.imageLayers;
        boolean found = false;
        for (int i = 0; i < items.size(); i++) {
            final ImageLayerItem m = items.get(i);
            if (!m.isSticker) continue;
            found = true;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_glass_card);
            card.setPadding(24, 18, 24, 18);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = 14;
            card.setLayoutParams(lp);

            LinearLayout header = new LinearLayout(this);
            header.setOrientation(LinearLayout.HORIZONTAL);
            TextView tvName = new TextView(this);
            tvName.setText((m.stickerEmoji != null && !m.stickerEmoji.isEmpty()) ? m.stickerEmoji : "Custom Sticker");
            tvName.setTextColor(0xFFFFFFFF);
            tvName.setTextSize(17f);
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            Button btnDel = new Button(this);
            btnDel.setText(tm.get("delete"));
            btnDel.setTextColor(0xFFFF304F);
            btnDel.setMinHeight(144);
            btnDel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    repo.pushUndoSnapshot();
                    p.imageLayers.remove(m);
                    repo.autoSaveActive();
                    renderActiveStickers();
                }
            });
            header.addView(tvName);
            header.addView(btnDel);
            card.addView(header);

            TextView tvResize = new TextView(this);
            tvResize.setText("Size & Rotate");
            tvResize.setTextColor(0xFF9299A8);
            tvResize.setTextSize(12f);
            card.addView(tvResize);

            SeekBar sbScale = new SeekBar(this);
            sbScale.setMax(250);
            sbScale.setProgress(Math.max(0, Math.min(250, (int) (m.scale * 100f) - 30)));
            sbScale.setMinimumHeight(132);
            sbScale.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (!fromUser) return;
                    m.scale = Math.max(0.3f, (progress + 30) / 100f);
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                    repo.autoSaveActive();
                }
            });

            SeekBar sbRotate = new SeekBar(this);
            sbRotate.setMax(360);
            sbRotate.setProgress((int) (m.rotationDegrees + 180f));
            sbRotate.setMinimumHeight(132);
            sbRotate.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (!fromUser) return;
                    m.rotationDegrees = progress - 180f;
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                    repo.autoSaveActive();
                }
            });

            card.addView(sbScale);
            card.addView(sbRotate);
            llActiveList.addView(card);
        }

        if (!found) {
            TextView empty = new TextView(this);
            empty.setText("Tap any sticker above to add to your video.");
            empty.setTextColor(0xFF9299A8);
            llActiveList.addView(empty);
        }
    }
}
