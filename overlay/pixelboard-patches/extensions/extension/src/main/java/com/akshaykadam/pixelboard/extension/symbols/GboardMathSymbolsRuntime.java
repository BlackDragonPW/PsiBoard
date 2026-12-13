/**
 * PixelBoard - Gboard Enhancement Mod
 *
 * Licensed under the GNU General Public License v3.0 (GPLv3)
 */
package com.akshaykadam.pixelboard.extension.symbols;

import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.inputmethodservice.InputMethodService;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputConnection;
import android.widget.PopupWindow;

import java.util.Map;
import java.util.WeakHashMap;

import com.akshaykadam.pixelboard.extension.keyboard.KeyboardThemeColors;

/** Opens the categorized panel over Gboard when its dedicated keyboard type is selected. */
public final class GboardMathSymbolsRuntime {
    private static final String TAG = "PixelBoardMathSymbols";
    private static final String PANEL_KEYBOARD_TYPE = "mathpanel";
    private static final Map<View, PopupWindow> OPEN_PANELS =
            new WeakHashMap<View, PopupWindow>();
    private static final Map<View, Runnable> PENDING_SHOWS =
            new WeakHashMap<View, Runnable>();

    private GboardMathSymbolsRuntime() {
    }

    public static void onKeyboardTypeView(Object keyboardType, View keyboardView) {
        if (!PANEL_KEYBOARD_TYPE.equals(String.valueOf(keyboardType))) {
            dismissOpenPanels();
            return;
        }
        if (keyboardView == null) {
            return;
        }
        try {
            PanelShowRequest request = new PanelShowRequest(keyboardView);
            Runnable previous;
            synchronized (OPEN_PANELS) {
                previous = PENDING_SHOWS.put(keyboardView, request);
            }
            if (previous != null) {
                keyboardView.removeCallbacks(previous);
            }
            if (!keyboardView.post(request)) {
                synchronized (OPEN_PANELS) {
                    if (PENDING_SHOWS.get(keyboardView) == request) {
                        PENDING_SHOWS.remove(keyboardView);
                    }
                }
                Log.w(TAG, "Failed to schedule math panel");
            }
        } catch (Throwable throwable) {
            Log.w(TAG, "Failed to schedule math panel", throwable);
        }
    }

    private static void showPanel(final View keyboardView) {
        try {
            if (!keyboardView.isAttachedToWindow() || keyboardView.getWindowToken() == null) {
                return;
            }
            synchronized (OPEN_PANELS) {
                PopupWindow existing = OPEN_PANELS.get(keyboardView);
                if (existing != null && existing.isShowing()) {
                    return;
                }
            }

            Context context = keyboardView.getContext();
            int background = KeyboardThemeColors.extractKeyboardBackgroundColor(keyboardView);
            if (background == 0) {
                background = 0xFFF3F0F7;
            }
            int foreground = KeyboardThemeColors.extractForegroundColor(keyboardView);
            if (foreground == 0) {
                foreground = KeyboardThemeColors.isDark(background) ? Color.WHITE : 0xFF202124;
            }
            int accent = resolveAccent(context);
            GboardMathSymbolsPanel panel = new GboardMathSymbolsPanel(
                    context, new PanelInserter(keyboardView), background, foreground, accent);

            View root = keyboardView.getRootView();
            int width = root.getWidth() > 0
                    ? root.getWidth() : context.getResources().getDisplayMetrics().widthPixels;
            int height = keyboardView.getHeight() > 0
                    ? keyboardView.getHeight() : dp(context, 280);
            final PopupWindow popup = new PopupWindow(panel, width, height, false);
            popup.setBackgroundDrawable(new ColorDrawable(background));
            popup.setClippingEnabled(false);
            popup.setOnDismissListener(() -> {
                synchronized (OPEN_PANELS) {
                    if (OPEN_PANELS.get(keyboardView) == popup) {
                        OPEN_PANELS.remove(keyboardView);
                    }
                }
            });
            popup.showAtLocation(keyboardView, Gravity.BOTTOM | Gravity.START, 0, 0);
            synchronized (OPEN_PANELS) {
                OPEN_PANELS.put(keyboardView, popup);
            }
        } catch (Throwable throwable) {
            Log.w(TAG, "Failed to show math panel", throwable);
        }
    }

    private static void dismissOpenPanels() {
        PopupWindow[] panels;
        Map<View, Runnable> pendingShows;
        synchronized (OPEN_PANELS) {
            panels = OPEN_PANELS.values().toArray(new PopupWindow[0]);
            pendingShows = new WeakHashMap<View, Runnable>(PENDING_SHOWS);
            PENDING_SHOWS.clear();
            OPEN_PANELS.clear();
        }
        for (Map.Entry<View, Runnable> entry : pendingShows.entrySet()) {
            entry.getKey().removeCallbacks(entry.getValue());
        }
        for (PopupWindow panel : panels) {
            if (panel != null) {
                try {
                    panel.dismiss();
                } catch (Throwable throwable) {
                    Log.w(TAG, "Failed to dismiss math panel", throwable);
                }
            }
        }
    }

    private static int resolveAccent(Context context) {
        android.util.TypedValue value = new android.util.TypedValue();
        if (context.getTheme().resolveAttribute(android.R.attr.colorAccent, value, true)) {
            if (value.resourceId != 0) {
                try {
                    return context.getResources().getColor(value.resourceId);
                } catch (Throwable ignored) {
                    // Use the resolved color value below when resource lookup is unavailable.
                }
            }
            if (value.data != 0) {
                return value.data;
            }
        }
        return 0xFF6750A4;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static final class PanelShowRequest implements Runnable {
        private final View keyboardView;

        PanelShowRequest(View keyboardView) {
            this.keyboardView = keyboardView;
        }

        @Override
        public void run() {
            synchronized (OPEN_PANELS) {
                if (PENDING_SHOWS.get(keyboardView) != this) {
                    return;
                }
                PENDING_SHOWS.remove(keyboardView);
                showPanel(keyboardView);
            }
        }
    }

    private static InputConnection currentInputConnection(Context context) {
        Context current = context;
        while (current != null) {
            if (current instanceof InputMethodService) {
                return ((InputMethodService) current).getCurrentInputConnection();
            }
            if (!(current instanceof ContextWrapper)) {
                return null;
            }
            Context next = ((ContextWrapper) current).getBaseContext();
            if (next == current) {
                return null;
            }
            current = next;
        }
        return null;
    }

    private static final class PanelInserter implements GboardMathSymbolsPanel.Inserter {
        private final View keyboardView;

        PanelInserter(View keyboardView) {
            this.keyboardView = keyboardView;
        }

        @Override
        public void insert(String text) {
            InputConnection connection = currentInputConnection(keyboardView.getContext());
            if (connection == null) {
                Log.w(TAG, "Cannot insert math text: no current input connection");
                return;
            }
            if (!connection.commitText(text, 1)) {
                Log.w(TAG, "Gboard rejected math text insertion");
            }
        }

        @Override
        public void backspace() {
            InputConnection connection = currentInputConnection(keyboardView.getContext());
            if (connection == null) {
                Log.w(TAG, "Cannot delete math text: no current input connection");
                return;
            }
            if (!connection.deleteSurroundingText(1, 0)) {
                Log.w(TAG, "Gboard rejected math backspace");
            }
        }

        @Override
        public void close() {
            synchronized (OPEN_PANELS) {
                PopupWindow popup = OPEN_PANELS.get(keyboardView);
                if (popup != null) {
                    popup.dismiss();
                }
            }
        }
    }
}
