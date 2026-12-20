package app.localizzazioneibrida.rfid;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

/**
 * Driver generico per reader RFID Bluetooth che espongono un profilo seriale SPP (RFCOMM) ed
 * emettono un ID tag per riga (ASCII decimale/esadecimale). Connessione e lettura avvengono in
 * un thread dedicato; se il collegamento cade viene ritentato con attesa crescente.
 */
public class SppRfidReader implements RfidReader {

    /** UUID del Serial Port Profile (lo stesso usato nella tesi). */
    public static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    public static final int MAX_RETRIES = 5;

    private final BluetoothDevice device;
    private final BluetoothAdapter adapter;
    private volatile Listener listener;
    private volatile State state = State.IDLE;
    private volatile boolean stopped;
    private volatile BluetoothSocket socket;
    private Thread thread;

    public SppRfidReader(BluetoothAdapter adapter, BluetoothDevice device) {
        this.adapter = adapter;
        this.device = device;
    }

    @Override public void setListener(Listener l) { this.listener = l; }

    @Override public State getState() { return state; }

    @Override
    public synchronized void connect() {
        if (thread != null && thread.isAlive()) return;
        stopped = false;
        thread = new Thread(this::run, "rfid-spp");
        thread.setDaemon(true);
        thread.start();
    }

    @Override
    public synchronized void disconnect() {
        stopped = true;
        closeQuietly();
        if (thread != null) thread.interrupt();
        setState(State.DISCONNECTED, null);
    }

    private void setState(State s, String detail) {
        state = s;
        Listener l = listener;
        if (l != null) l.onState(s, detail);
    }

    @SuppressLint("MissingPermission")
    private void run() {
        int attempt = 0;
        while (!stopped && attempt <= MAX_RETRIES) {
            setState(State.CONNECTING, device.getAddress());
            try {
                if (adapter != null && adapter.isDiscovering()) adapter.cancelDiscovery();
                socket = openSocket(attempt);
                socket.connect();
                attempt = 0;
                setState(State.CONNECTED, device.getAddress());
                InputStream in = socket.getInputStream();
                TagStreamReader.pump(in, new RfidTagParser(), listener);
                // EOF: il reader ha chiuso il canale
                if (!stopped) setState(State.DISCONNECTED, "stream chiuso");
            } catch (IOException | SecurityException e) {
                if (!stopped) setState(State.ERROR, String.valueOf(e.getMessage()));
            } finally {
                closeQuietly();
            }
            if (stopped) break;
            attempt++;
            try {
                Thread.sleep(2000L * Math.min(attempt, 5));
            } catch (InterruptedException ie) {
                break;
            }
        }
        if (!stopped) setState(State.DISCONNECTED, "riconnessione fallita");
    }

    @SuppressLint("MissingPermission")
    private BluetoothSocket openSocket(int attempt) throws IOException {
        if (attempt % 2 == 1) {
            // alcuni moduli SPP economici non pubblicano il record SDP: canale RFCOMM 1 diretto
            try {
                return (BluetoothSocket) device.getClass()
                        .getMethod("createRfcommSocket", int.class).invoke(device, 1);
            } catch (Exception ignored) {
                // si ricade sul metodo standard
            }
        }
        return device.createRfcommSocketToServiceRecord(SPP_UUID);
    }

    private void closeQuietly() {
        BluetoothSocket s = socket;
        socket = null;
        if (s != null) {
            try { s.close(); } catch (IOException ignored) { }
        }
    }
}
