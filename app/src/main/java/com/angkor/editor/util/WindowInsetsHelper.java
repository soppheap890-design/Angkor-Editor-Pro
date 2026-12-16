package com.angkor.editor.util;

import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class WindowInsetsHelper {

    public static void enableDarkEdgeToEdge(AppCompatActivity activity, View rootView) {
        EdgeToEdge.enable(
                activity,
                SystemBarStyle.dark(0x0008090D),
                SystemBarStyle.dark(0x0008090D)
        );
        if (rootView != null) {
            final int baseLeft = rootView.getPaddingLeft();
            final int baseTop = rootView.getPaddingTop();
            final int baseRight = rootView.getPaddingRight();
            final int baseBottom = rootView.getPaddingBottom();

            ViewCompat.setOnApplyWindowInsetsListener(rootView, new OnApplyWindowInsetsListener() {
                @Override
                public WindowInsetsCompat onApplyWindowInsets(View v, WindowInsetsCompat insets) {
                    Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    v.setPadding(
                            baseLeft + bars.left,
                            baseTop + bars.top,
                            baseRight + bars.right,
                            baseBottom + bars.bottom
                    );
                    return insets;
                }
            });
        }
    }
}
