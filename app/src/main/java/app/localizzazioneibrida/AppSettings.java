package app.localizzazioneibrida;

import android.content.Context;
import android.content.SharedPreferences;

/** Impostazioni persistenti: server (host/porta), lettore RFID Bluetooth scelto, tipo di mappa. */
public final class AppSettings {

    /** Segnaposto: va configurato dall'utente nelle impostazioni. */
    public static final String DEFAULT_HOST = "server.example.org";
    public static final int DEFAULT_PORT = 20000;

    private static final String PREFS = "localizzazione_ibrida";

    private AppSettings() { }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String host(Context c) { return p(c).getString("host", DEFAULT_HOST); }

    public static int port(Context c) { return p(c).getInt("port", DEFAULT_PORT); }

    public static void setServer(Context c, String host, int port) {
        p(c).edit().putString("host", host).putInt("port", port).apply();
    }

    public static boolean satellite(Context c) { return p(c).getBoolean("satellite", true); }

    public static void setSatellite(Context c, boolean v) {
        p(c).edit().putBoolean("satellite", v).apply();
    }

    public static String readerAddress(Context c) { return p(c).getString("reader_address", null); }

    public static String readerName(Context c) { return p(c).getString("reader_name", null); }

    public static void setReader(Context c, String address, String name) {
        p(c).edit().putString("reader_address", address).putString("reader_name", name).apply();
    }
}
