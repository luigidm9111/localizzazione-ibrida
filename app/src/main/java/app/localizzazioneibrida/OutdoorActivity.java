package app.localizzazioneibrida;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ServiceConnection;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.TextView;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.ITileSource;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.MapTileIndex;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.CopyrightOverlay;

import java.io.File;

import app.localizzazioneibrida.core.AreaCalibration;

/**
 * Localizzazione outdoor (tesi, par. 3.3): mappa, cursore, checkbox UNIVERSITA/POSIZIONE,
 * tre TextView con coordinate / contesto / ultimo fix GPS. Posizione da GPS e rete (Wi-Fi/UMTS).
 * La MapView di Google Maps v1 e' sostituita da osmdroid (OpenStreetMap).
 */
public class OutdoorActivity extends Activity {

    static final double UNI_LAT = 40.96880;
    static final double UNI_LON = 14.20850;
    static final int ZOOM = 19; // osmdroid arriva a 19 (Google Maps v1: 21)

    private MapView mapView;
    private FixedMyLocationOverlay myLocationOverlay;
    private CheckBox uni;
    private CheckBox casa;
    private TextView testo1;
    private TextView testo2;
    private TextView testo3;

    private double latitude;
    private double longitude;
    private GeoPoint currentPosition;
    private long timestamp;
    private int timerGps = 3;
    private boolean gpsDialogShown;
    private boolean askedIndoor;
    private boolean paused = true;
    private Client servizio;
    private boolean updatesActive;

    private final Handler ui = new Handler(Looper.getMainLooper());

    private final ServiceConnection conn = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName n, IBinder b) {
            if (!(b instanceof Client.LocalBinder)) return;
            servizio = ((Client.LocalBinder) b).getService();
            if (!paused) servizio.avvia_timer1(timerGps);
        }

        @Override public void onServiceDisconnected(ComponentName n) { servizio = null; }
    };

    private final LocationListener myLocationListener = new LocationListener() {
        @Override public void onLocationChanged(Location location) { setCurrentLocation(location); }

        @Override public void onProviderEnabled(String provider) { }

        @Override public void onProviderDisabled(String provider) { }

        @SuppressWarnings("deprecation")
        @Override public void onStatusChanged(String provider, int status, Bundle extras) { }
    };

    private final Runnable aggiornaTesti = new Runnable() {
        @Override public void run() {
            aggiornaUi();
            ui.postDelayed(this, 1000);
        }
    };

    /** Sorgente tile satellitare (Esri World Imagery): non richiede chiave API. */
    static final class SatelliteTileSource extends OnlineTileSourceBase {
        SatelliteTileSource() {
            super("EsriWorldImagery", 0, 19, 256, ".jpg",
                    new String[]{"https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"},
                    "Esri, Maxar, Earthstar Geographics");
        }

        @Override
        public String getTileURLString(long pMapTileIndex) {
            return getBaseUrl() + MapTileIndex.getZoom(pMapTileIndex) + "/"
                    + MapTileIndex.getY(pMapTileIndex) + "/" + MapTileIndex.getX(pMapTileIndex);
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().setUserAgentValue(getPackageName());
        Configuration.getInstance().setOsmdroidBasePath(new File(getCacheDir(), "osmdroid"));
        Configuration.getInstance().setOsmdroidTileCache(new File(getCacheDir(), "osmdroid/tiles"));
        setContentView(R.layout.main);
        UiUtil.applyInsets(this);
        UiUtil.header(this, R.string.titolo_outdoor, R.drawable.ic_mylocation,
                v -> casa.setChecked(true), getString(R.string.posizione));
        timerGps = getIntent().getIntExtra(MenuActivity.EXTRA_TIMER, 3);

        // estraggo la MapView dal layout
        mapView = findViewById(R.id.mapview);
        ITileSource src = AppSettings.satellite(this)
                ? new SatelliteTileSource() : TileSourceFactory.MAPNIK;
        mapView.setTileSource(src);
        mapView.setMultiTouchControls(true);
        mapView.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT);
        mapView.getController().setZoom((double) ZOOM);
        mapView.getOverlays().add(new CopyrightOverlay(this));
        // il cursore che indica la posizione dell'utente
        myLocationOverlay = new FixedMyLocationOverlay(getResources().getDisplayMetrics().density);
        mapView.getOverlays().add(myLocationOverlay);

        uni = findViewById(R.id.universita);
        casa = findViewById(R.id.Casa);
        testo1 = findViewById(R.id.textView1);
        testo2 = findViewById(R.id.textView2);
        testo3 = findViewById(R.id.textView3);

        final GeoPoint geoPointUni = new GeoPoint(UNI_LAT, UNI_LON);
        mapView.getController().setCenter(geoPointUni);

        // alla pressione dei checkbox cambio il centro della mappa (mutua esclusione)
        uni.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (isChecked) {
                    casa.setChecked(false);
                    mapView.getController().animateTo(geoPointUni);
                } else if (!casa.isChecked()) {
                    uni.setChecked(true);
                }
            }
        });
        casa.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (isChecked) {
                    uni.setChecked(false);
                    zoomToMyLocation();
                } else if (!uni.isChecked()) {
                    casa.setChecked(true);
                }
            }
        });

        // RICHIESTA ATTIVAZIONE GPS
        LocationManager manager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            buildAlertMessageNoGps();
        }

        Permissions.request(this, Permissions.location(), Permissions.REQ_LOCATION);

        Intent svc = new Intent(this, Client.class);
        bindService(svc, conn, Context.BIND_AUTO_CREATE);
    }

    private void zoomToMyLocation() {
        GeoPoint my = myLocationOverlay.getMyLocation();
        if (my != null) {
            mapView.getController().animateTo(my);
            mapView.getController().setZoom((double) ZOOM);
        }
    }

    public void buildAlertMessageNoGps() {
        if (gpsDialogShown) return;
        gpsDialogShown = true;
        final AlertDialog.Builder builder =
                new AlertDialog.Builder(this, AlertDialog.THEME_HOLO_DARK);
        builder.setMessage("Per rilevare la posizione devi abilitare il GPS")
                .setCancelable(false)
                .setPositiveButton("Abilita", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
                    }
                })
                .setNegativeButton("No", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) { dialog.cancel(); }
                });
        builder.create().show();
    }

    /** Ricerca della posizione: aggiorna le variabili di posizionamento (5 cifre decimali). */
    void setCurrentLocation(Location location) {
        latitude = AreaCalibration.arrotonda(location.getLatitude(), 5);
        longitude = AreaCalibration.arrotonda(location.getLongitude(), 5);
        currentPosition = new GeoPoint(latitude, longitude);
        long t = location.getTime();
        timestamp = t > 0 ? t : System.currentTimeMillis();
        myLocationOverlay.setLocation(new GeoPoint(location.getLatitude(), location.getLongitude()),
                location.hasAccuracy() ? location.getAccuracy() : 10f);
        if (casa != null && casa.isChecked()) zoomToMyLocation();
        mapView.postInvalidate();
    }

    @android.annotation.SuppressLint("MissingPermission")
    private void startUpdates() {
        if (updatesActive || !Permissions.hasLocation(this)) return;
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        try {
            for (String p : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
                if (lm.getAllProviders().contains(p) && lm.isProviderEnabled(p)) {
                    Location last = lm.getLastKnownLocation(p);
                    if (last != null && currentPosition == null) setCurrentLocation(last);
                    lm.requestLocationUpdates(p, 1000, 0, myLocationListener, Looper.getMainLooper());
                }
            }
            updatesActive = true;
        } catch (SecurityException ignored) {
            // permesso revocato nel frattempo
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        paused = false;
        mapView.onResume();
        startUpdates();
        if (servizio != null) servizio.avvia_timer1(timerGps);
        ui.post(aggiornaTesti);
    }

    @Override
    protected void onPause() {
        paused = true;
        ui.removeCallbacks(aggiornaTesti);
        if (servizio != null) servizio.pausaTimer1();
        ((LocationManager) getSystemService(Context.LOCATION_SERVICE)).removeUpdates(myLocationListener);
        updatesActive = false;
        mapView.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        unbindService(conn);
        mapView.onDetach();
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == Permissions.REQ_LOCATION) startUpdates();
    }

    /** Equivalente del TimerTask della tesi: aggiorna le tre TextView e invia le coordinate. */
    void aggiornaUi() {
        testo3.setText("Latitudine " + latitude + " Longitudine " + longitude);
        LocationManager manager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            testo1.setText("GPS non abilitato");
            testo2.setText("Informazioni non disponibili");
            return;
        }
        if (currentPosition == null) {
            testo1.setText("Informazioni non disponibili");
            testo2.setText("In attesa del segnale...");
            return;
        }
        long isGpsFix = Math.max(0, (System.currentTimeMillis() - timestamp) / 1000);
        if (isGpsFix > 30) {
            // fix perso da piu' di 30 secondi: le informazioni del sensore non sono piu' valide
            testo1.setText("GPS non abilitato");
        } else {
            long hours = isGpsFix / 3600;
            long minutes = (isGpsFix % 3600) / 60;
            long seconds = isGpsFix % 60;
            testo1.setText("Ultimo fix GPS effettuato " + (double) hours + "h" + (double) minutes
                    + "m" + (double) seconds + "s fa");
        }
        if (isGpsFix < 20) { // non ho perso il fix
            AreaCalibration.Result r = AreaCalibration.evaluate(latitude, longitude);
            testo2.setText(r.message);
            if (r.inside) {
                // invio le coordinate corrette solo quando mi trovo nella zona di interesse
                Client.sendPosition(this, r.latitude, r.longitude);
            }
            if (r.zone == AreaCalibration.Zone.TEST_ROOM) {
                proponiIndoor();
            } else {
                askedIndoor = false;
            }
        } else {
            testo2.setText("In attesa del segnale...");
        }
    }

    /** Cambio di contesto outdoor -> indoor, con conferma dell'utente (tesi, par. 4.4). */
    private void proponiIndoor() {
        if (askedIndoor || isFinishing()) return;
        askedIndoor = true;
        new AlertDialog.Builder(this, AlertDialog.THEME_HOLO_DARK)
                .setMessage("Sei entrato nella stanza di prova. Passare alla localizzazione Indoor?")
                .setNegativeButton("No", null)
                .setPositiveButton("S\u00ec", (d, i) -> {
                    Intent in = new Intent(this, IndoorActivity.class);
                    in.putExtra(MenuActivity.EXTRA_TIMER,
                            getIntent().getIntExtra(MenuActivity.EXTRA_TIMER_RFID, 3));
                    startActivity(in);
                    finish();
                }).show();
    }
}
