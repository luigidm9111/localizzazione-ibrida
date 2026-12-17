package app.localizzazioneibrida;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import java.util.ArrayList;
import java.util.List;

/** Permessi runtime (Android 6+; Bluetooth su Android 12+). */
public final class Permissions {

    public static final int REQ_LOCATION = 10;
    public static final int REQ_BLUETOOTH = 11;

    private Permissions() { }

    public static String[] location() {
        return new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION};
    }

    public static String[] bluetooth() {
        if (Build.VERSION.SDK_INT >= 31) {
            return new String[]{Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN};
        }
        // fino ad Android 11 la scansione Bluetooth richiede il permesso di posizione
        return new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
    }

    public static boolean has(Context c, String[] perms) {
        for (String p : perms) {
            if (c.checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
                // per la posizione basta uno tra fine/coarse
                if (!(p.equals(Manifest.permission.ACCESS_COARSE_LOCATION)
                        && c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED)) {
                    return false;
                }
            }
        }
        return true;
    }

    public static boolean hasLocation(Context c) {
        return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Richiede i permessi mancanti; ritorna true se ne e' stata avviata la richiesta. */
    public static boolean request(Activity a, String[] perms, int code) {
        List<String> missing = new ArrayList<>();
        for (String p : perms) {
            if (a.checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) missing.add(p);
        }
        if (missing.isEmpty()) return false;
        a.requestPermissions(missing.toArray(new String[0]), code);
        return true;
    }
}
