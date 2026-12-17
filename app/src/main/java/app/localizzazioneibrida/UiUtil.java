package app.localizzazioneibrida;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ImageView;
import android.widget.NumberPicker;
import android.widget.TextView;

import java.lang.reflect.Field;

/** Utilita' UI: intestazione stile Holo (barra nera + filetto azzurro), insets, NumberPicker. */
public final class UiUtil {

    private UiUtil() { }

    /** Imposta titolo e (opzionale) icona azione a destra nell'intestazione inclusa. */
    public static void header(Activity a, int titleRes, int actionIconRes, View.OnClickListener l,
                              CharSequence actionDescription) {
        ((TextView) a.findViewById(R.id.header_title)).setText(titleRes);
        ImageView action = a.findViewById(R.id.header_action);
        if (action != null) {
            if (actionIconRes != 0) {
                action.setImageResource(actionIconRes);
                action.setVisibility(View.VISIBLE);
                action.setOnClickListener(l);
                action.setContentDescription(actionDescription);
            } else {
                action.setVisibility(View.GONE);
            }
        }
    }

    /** Edge-to-edge (obbligatorio da Android 15): spazio per barra di stato/navigazione. */
    public static void applyInsets(Activity a) {
        final View root = a.findViewById(R.id.root);
        final View header = a.findViewById(R.id.header_container);
        if (root == null) return;
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top;
            int bottom;
            int left;
            int right;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top = i.top; bottom = i.bottom; left = i.left; right = i.right;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
            }
            if (header != null) header.setPadding(left, top, right, 0);
            v.setPadding(0, 0, 0, bottom);
            return insets;
        });
        root.requestApplyInsets();
    }

    /** Divisore azzurro (Holo blue) del NumberPicker, dove il sistema lo consente. */
    public static void styleNumberPicker(NumberPicker np) {
        try {
            Field f = NumberPicker.class.getDeclaredField("mSelectionDivider");
            f.setAccessible(true);
            f.set(np, new ColorDrawable(0xFF33B5E5));
        } catch (Throwable ignored) {
            // API non pubblica: si usa il tema del sistema
        }
    }
}
