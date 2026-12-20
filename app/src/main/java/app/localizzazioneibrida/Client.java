package app.localizzazioneibrida;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import app.localizzazioneibrida.core.ChatProtocol;

/**
 * Service di invio dei dati (tesi, par. 3.5): mantiene la socket TCP verso il server di
 * tracciamento e invia periodicamente le coordinate GPS e l'ultimo tag RFID ricevuti dalle
 * Activity tramite Broadcast ("ToService"). Host e porta provengono dalle impostazioni.
 */
public class Client extends Service {

    public static final String ACTION_STRING_SERVICE = "ToService";
    public static final String ACTION_STRING_ACTIVITY = "ToActivity";
    public static final int CONNECT_TIMEOUT_MS = 8000;

    public interface ConnectionListener {
        /** Sempre sul thread principale. */
        void onConnectionChanged(boolean connected, String error);
    }

    public class LocalBinder extends Binder {
        public Client getService() { return Client.this; }
    }

    private final IBinder binder = new LocalBinder();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    public volatile String latitudine;
    public volatile String longitudine;
    public volatile String RFID;

    private volatile Socket socket;
    private volatile boolean connected;
    private volatile boolean loggedIn;
    private volatile ConnectionListener listener;
    private Timer timer1;
    private Timer timer2;

    // STEP1: creazione del broadcast receiver
    private final BroadcastReceiver serviceReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent.hasExtra("latitudine")) {
                latitudine = intent.getStringExtra("latitudine");
                longitudine = intent.getStringExtra("longitudine");
            }
            if (intent.hasExtra("RFID")) {
                RFID = intent.getStringExtra("RFID");
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        // STEP2: registrazione del ricevitore (solo broadcast interni all'app)
        IntentFilter filter = new IntentFilter(ACTION_STRING_SERVICE);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(serviceReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(serviceReceiver, filter);
        }
    }

    @Override public IBinder onBind(Intent intent) { return binder; }

    @Override
    public void onDestroy() {
        pausaTimer1();
        pausaTimer2();
        closeSocket();
        unregisterReceiver(serviceReceiver);
        io.shutdownNow();
        super.onDestroy();
    }

    public void setConnectionListener(ConnectionListener l) { this.listener = l; }

    public boolean isConnected() { return connected; }

    public boolean isLoggedIn() { return loggedIn; }

    public void setLoggedIn(boolean v) { loggedIn = v; }

    /** Tasto CONNETTI: apre la socket (ClientThread). */
    public void stateConnect() {
        final String host = AppSettings.host(this);
        final int port = AppSettings.port(this);
        io.execute(new ClientThread(host, port));
    }

    /** Tasto DISCONNETTI: chiude la socket. */
    public void stateDisconnect() {
        io.execute(this::closeSocket);
    }

    public class ClientThread implements Runnable {
        private final String host;
        private final int port;

        ClientThread(String host, int port) {
            this.host = host;
            this.port = port;
        }

        @Override
        public void run() {
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
                socket = s;
                connected = true;
                notifyListener(true, null);
                startReader(s);
            } catch (Exception e) {
                connected = false;
                notifyListener(false, e.getClass().getSimpleName() + ": " + e.getMessage());
            }
        }
    }

    /** Legge (e scarta) le risposte del server; rileva la chiusura della connessione. */
    private void startReader(final Socket s) {
        Thread t = new Thread(() -> {
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8))) {
                while (r.readLine() != null) {
                    // risposte del server (login ok, nickname in uso, ...): non mostrate a video
                }
            } catch (IOException ignored) {
                // socket chiusa
            }
            if (socket == s) {
                connected = false;
                loggedIn = false;
                notifyListener(false, null);
            }
        }, "client-reader");
        t.setDaemon(true);
        t.start();
    }

    private void closeSocket() {
        Socket s = socket;
        socket = null;
        connected = false;
        loggedIn = false;
        if (s != null) {
            try { s.close(); } catch (IOException ignored) { }
        }
        notifyListener(false, null);
    }

    private void notifyListener(final boolean c, final String err) {
        final ConnectionListener l = listener;
        if (l != null) main.post(() -> l.onConnectionChanged(c, err));
    }

    /** Invia una riga (terminata da CRLF) al server, fuori dal thread UI. */
    public void send(final String msg) {
        io.execute(() -> {
            Socket s = socket;
            if (s != null && s.isConnected() && !s.isClosed()) {
                try {
                    OutputStream out = s.getOutputStream();
                    out.write((msg + "\r\n").getBytes(StandardCharsets.UTF_8));
                    out.flush();
                } catch (IOException e) {
                    connected = false;
                    notifyListener(false, e.getMessage());
                }
            }
        });
    }

    // ---- timer di invio: avviati dalle Activity, fermati in onPause ----

    public synchronized void avvia_timer1(int secondi) {
        pausaTimer1();
        Toast.makeText(this, "Frequenza GPS=" + secondi, Toast.LENGTH_SHORT).show();
        timer1 = new Timer("timer-gps", true);
        timer1.scheduleAtFixedRate(new TimerTask() {
            @Override public void run() {
                String lat = latitudine;
                String lon = longitudine;
                // si inviano solo coordinate valide (la tesi inviava "0.0 0.0" in assenza di fix)
                if (connected && lat != null && lon != null) send(ChatProtocol.gps(lat, lon));
            }
        }, 0, secondi * 1000L);
    }

    public synchronized void pausaTimer1() {
        if (timer1 != null) { timer1.cancel(); timer1 = null; }
    }

    public synchronized void avvia_timer2(int secondi) {
        pausaTimer2();
        Toast.makeText(this, "Frequenza RFID=" + secondi, Toast.LENGTH_SHORT).show();
        timer2 = new Timer("timer-rfid", true);
        timer2.scheduleAtFixedRate(new TimerTask() {
            @Override public void run() {
                String id = RFID;
                if (connected && id != null) send(ChatProtocol.rfid(id));
            }
        }, 0, secondi * 1000L);
    }

    public synchronized void pausaTimer2() {
        if (timer2 != null) { timer2.cancel(); timer2 = null; }
    }

    /** Broadcast verso il Service (coordinate). */
    public static void sendPosition(Context c, double lat, double lon) {
        Intent i = new Intent(ACTION_STRING_SERVICE).setPackage(c.getPackageName());
        i.putExtra("latitudine", Double.toString(lat));
        i.putExtra("longitudine", Double.toString(lon));
        c.sendBroadcast(i);
    }

    /** Broadcast verso il Service (tag RFID). */
    public static void sendTag(Context c, String tag) {
        Intent i = new Intent(ACTION_STRING_SERVICE).setPackage(c.getPackageName());
        i.putExtra("RFID", tag);
        c.sendBroadcast(i);
    }
}
