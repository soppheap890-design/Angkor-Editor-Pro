package com.angkor.editor.model;

import com.example.R;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

public class StickerOverlayItem {
    public String id;
    public String stickerKey;
    public int drawableResId;
    public float scale;
    public float normX;
    public float normY;

    public StickerOverlayItem() {
        this.id = UUID.randomUUID().toString();
        this.stickerKey = "crown";
        this.drawableResId = R.drawable.ic_sticker_angkor_crown;
        this.scale = 1.0f;
        this.normX = 0.5f;
        this.normY = 0.35f;
    }

    public StickerOverlayItem(String stickerKey, int drawableResId) {
        this();
        this.stickerKey = stickerKey;
        this.drawableResId = drawableResId;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("stickerKey", stickerKey);
        obj.put("scale", (double) scale);
        obj.put("normX", (double) normX);
        obj.put("normY", (double) normY);
        return obj;
    }

    public static StickerOverlayItem fromJson(JSONObject obj) {
        StickerOverlayItem item = new StickerOverlayItem();
        item.id = obj.optString("id", UUID.randomUUID().toString());
        item.stickerKey = obj.optString("stickerKey", "crown");
        item.drawableResId = resolveDrawable(item.stickerKey);
        item.scale = (float) obj.optDouble("scale", 1.0);
        item.normX = (float) obj.optDouble("normX", 0.5);
        item.normY = (float) obj.optDouble("normY", 0.35);
        return item;
    }

    public static int resolveDrawable(String key) {
        if ("star".equals(key)) {
            return R.drawable.ic_sticker_neon_star;
        } else if ("rec".equals(key)) {
            return R.drawable.ic_sticker_rec_live;
        } else if ("fire".equals(key)) {
            return R.drawable.ic_sticker_fire;
        } else if ("heart".equals(key)) {
            return R.drawable.ic_sticker_heart;
        } else if ("frame".equals(key)) {
            return R.drawable.ic_sticker_cinema_frame;
        }
        return R.drawable.ic_sticker_angkor_crown;
    }
}
