package app.localizzazioneibrida.rfid;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;

import app.localizzazioneibrida.AppSettings;

/** Crea il reader RFID per il dispositivo Bluetooth scelto nelle impostazioni. */
public final class RfidReaderFactory {

    public interface Provider {
        RfidReader create(Context context);
    }

    private static volatile Provider provider;

    private RfidReaderFactory() { }

    /** Punto di iniezione usato dai test automatici (non esposto all'utente). */
    public static void setProvider(Provider p) { provider = p; }

    /** @return il reader oppure null se nessun dispositivo e' stato scelto / Bluetooth assente. */
    @SuppressLint("MissingPermission")
    public static RfidReader create(Context context) {
        Provider p = provider;
        if (p != null) return p.create(context);
        String address = AppSettings.readerAddress(context);
        if (address == null || address.isEmpty()) return null;
        BluetoothManager bm = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter adapter = bm == null ? null : bm.getAdapter();
        if (adapter == null || !BluetoothAdapter.checkBluetoothAddress(address)) return null;
        BluetoothDevice device = adapter.getRemoteDevice(address);
        return new SppRfidReader(adapter, device);
    }

    public static boolean isConfigured(Context context) {
        if (provider != null) return true;
        String a = AppSettings.readerAddress(context);
        return a != null && !a.isEmpty();
    }
}
