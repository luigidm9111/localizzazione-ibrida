package app.localizzazioneibrida;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Typeface;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.Projection;
import org.osmdroid.views.overlay.Overlay;

import app.localizzazioneibrida.core.AreaCalibration;

/**
 * Cursore della posizione (tesi, par. 3.3.2 "Rappresentazione del cursore sulla mappa"):
 * cursore azzurro nella zona di interesse (coordinate corrette), rosso all'esterno; cerchio
 * di precisione centrato sulla posizione reale; segnaposto "Aula di prova".
 */
public class FixedMyLocationOverlay extends Overlay {

    private final Paint accuracyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private final Point center = new Point();
    private final Point forced = new Point();
    private final Point left = new Point();
    private final Point aula = new Point();

    private final GeoPoint aulaTest = new GeoPoint(40.96878, 14.20880);
    private GeoPoint real;
    private double latCorr;
    private double lonCorr;
    private float accuracy;

    public FixedMyLocationOverlay(float density) {
        this.density = density;
        accuracyPaint.setStrokeWidth(2f * density);
        textPaint.setColor(0xFFFFFFFF);
        textPaint.setTextSize(15f * density);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        outlinePaint.setColor(0xFF000000);
        outlinePaint.setStyle(Paint.Style.STROKE);
        outlinePaint.setStrokeWidth(3f * density);
        outlinePaint.setTextSize(15f * density);
        outlinePaint.setTypeface(Typeface.DEFAULT_BOLD);
    }

    /** Aggiorna posizione reale e accuratezza (metri); null = nessun fix. */
    public void setLocation(GeoPoint realPosition, float accuracyMeters) {
        this.real = realPosition;
        this.accuracy = accuracyMeters;
        if (realPosition != null) {
            AreaCalibration.Result r =
                    AreaCalibration.evaluate(realPosition.getLatitude(), realPosition.getLongitude());
            latCorr = r.latitude;
            lonCorr = r.longitude;
        }
    }

    public GeoPoint getMyLocation() { return real; }

    @Override
    public void draw(Canvas canvas, MapView mapView, boolean shadow) {
        if (shadow) return;
        Projection pj = mapView.getProjection();

        // segnaposto "Aula di prova"
        pj.toPixels(aulaTest, aula);
        drawLabel(canvas, "Aula", aula.x + 8 * density, aula.y - 4 * density);
        drawLabel(canvas, "di prova", aula.x + 8 * density, aula.y + 14 * density);

        if (real == null) return;
        pj.toPixels(real, center);

        // cerchio di precisione centrato sulla posizione reale
        GeoPoint leftGeo = real.destinationPoint(Math.max(accuracy, 1f), 270);
        pj.toPixels(leftGeo, left);
        float radius = Math.abs(center.x - left.x);
        accuracyPaint.setColor(0xff6666ff);
        accuracyPaint.setStyle(Paint.Style.STROKE);
        canvas.drawCircle(center.x, center.y, radius, accuracyPaint);
        accuracyPaint.setColor(0x186666ff);
        accuracyPaint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(center.x, center.y, radius, accuracyPaint);

        AreaCalibration.Result r =
                AreaCalibration.evaluate(real.getLatitude(), real.getLongitude());
        if (r.inside) { // cursore azzurro sulle coordinate corrette
            pj.toPixels(new GeoPoint(latCorr, lonCorr), forced);
            drawCursor(canvas, forced.x, forced.y, 0xFF33B5E5);
        } else { // cursore rosso sulla posizione reale
            drawCursor(canvas, center.x, center.y, 0xFFE0211B);
        }
    }

    private void drawCursor(Canvas c, float x, float y, int color) {
        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(0x55000000);
        c.drawCircle(x, y + 1.5f * density, 9f * density, dotPaint);
        dotPaint.setColor(0xFFFFFFFF);
        c.drawCircle(x, y, 9f * density, dotPaint);
        dotPaint.setColor(color);
        c.drawCircle(x, y, 6.5f * density, dotPaint);
    }

    private void drawLabel(Canvas c, String s, float x, float y) {
        c.drawText(s, x, y, outlinePaint);
        c.drawText(s, x, y, textPaint);
    }
}
