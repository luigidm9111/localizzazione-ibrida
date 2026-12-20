package app.localizzazioneibrida.shots;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import app.localizzazioneibrida.*;

/** Genera gli screenshot dell'app (Robolectric, grafica nativa) in docs/screenshots/. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w360dp-h640dp-xhdpi")
public class ScreenshotTest {

    private static void shoot(Activity a, String name) throws Exception {
        ShadowLooper.idleMainLooper();
        View v = a.getWindow().getDecorView();
        int w = 720, h = 1280;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        // primo disegno: la MapView richiede le tile; poi attendo il caricamento e ridisegno
        for (int i = 0; i < 6; i++) {
            v.draw(new Canvas(bmp));
            Thread.sleep(300);
            ShadowLooper.idleMainLooper();
        }
        File dir = new File(System.getProperty("screenshot.dir", "docs/screenshots"));
        dir.mkdirs();
        try (FileOutputStream o = new FileOutputStream(new File(dir, name + ".png"))) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, o);
        }
    }

    @Test public void menu() throws Exception {
        MenuActivity a = Robolectric.buildActivity(MenuActivity.class).setup().get();
        ((android.widget.NumberPicker) a.findViewById(app.localizzazioneibrida.R.id.numberPicker2)).setValue(7);
        shoot(a, "menu");
    }

    /** Copia nella cache osmdroid le tile Esri World Imagery reali (scaricate una volta, src/test/resources/tiles). */
    private static void preloadTiles() throws Exception {
        File src = new File("src/test/resources/tiles");
        if (!src.isDirectory()) {
            System.out.println("ScreenshotTest: src/test/resources/tiles not found, skipping tile preload.");
            return;
        }
        File dst = new File(androidx.test.core.app.ApplicationProvider.getApplicationContext()
                .getCacheDir(), "osmdroid/tiles");
        java.nio.file.Path s = src.toPath();
        try (java.util.stream.Stream<java.nio.file.Path> st = java.nio.file.Files.walk(s)) {
            for (java.nio.file.Path f : (Iterable<java.nio.file.Path>) st.filter(java.nio.file.Files::isRegularFile)::iterator) {
                File o = new File(dst, s.relativize(f).toString());
                o.getParentFile().mkdirs();
                java.nio.file.Files.copy(f, o.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    @Test public void outdoor() throws Exception {
        preloadTiles();
        OutdoorActivity a = Robolectric.buildActivity(OutdoorActivity.class, new Intent()).setup().get();
        shoot(a, "outdoor");
    }

    @Test public void indoor() throws Exception {
        IndoorActivity a = Robolectric.buildActivity(IndoorActivity.class, new Intent()).setup().get();
        a.onTag("128000000000110" + "65"); // lettura del tag 5 (come Fig. 15 della tesi)
        ShadowLooper.idleMainLooper();
        shoot(a, "indoor");
    }
}
