package com.angkor.editor.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;

import androidx.media3.common.VideoFrameProcessingException;
import androidx.media3.effect.BitmapOverlay;

import com.angkor.editor.model.EditorProject;

public class ExportAnimatedOverlay extends BitmapOverlay {

    private final Context context;
    private final EditorProject project;
    private final int width;
    private final int height;
    private Bitmap bufferA;
    private Bitmap bufferB;
    private Canvas canvasA;
    private Canvas canvasB;
    private boolean toggle = false;

    public ExportAnimatedOverlay(Context context, EditorProject project, int width, int height) {
        this.context = context.getApplicationContext();
        this.project = project;
        this.width = Math.max(2, width);
        this.height = Math.max(2, height);
    }

    @Override
    public Bitmap getBitmap(long presentationTimeUs) {
        if (bufferA == null || bufferA.isRecycled()) {
            bufferA = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            canvasA = new Canvas(bufferA);
        }
        if (bufferB == null || bufferB.isRecycled()) {
            bufferB = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            canvasB = new Canvas(bufferB);
        }

        toggle = !toggle;
        Bitmap activeBmp = toggle ? bufferA : bufferB;
        Canvas activeCanvas = toggle ? canvasA : canvasB;

        activeBmp.eraseColor(Color.TRANSPARENT);
        long timeMs = Math.max(0L, presentationTimeUs / 1000L);
        TextAnimationRenderer.drawProjectOverlaysAtTime(
                activeCanvas,
                context,
                project,
                width,
                height,
                timeMs,
                null,
                false,
                null
        );
        return activeBmp;
    }

    @Override
    public void release() throws VideoFrameProcessingException {
        super.release();
        if (bufferA != null && !bufferA.isRecycled()) {
            bufferA.recycle();
            bufferA = null;
        }
        if (bufferB != null && !bufferB.isRecycled()) {
            bufferB.recycle();
            bufferB = null;
        }
    }
}
