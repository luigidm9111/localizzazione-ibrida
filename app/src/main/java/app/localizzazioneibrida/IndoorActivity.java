package app.localizzazioneibrida;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import app.localizzazioneibrida.core.TagRoomMap;
import app.localizzazioneibrida.rfid.RfidReader;
import app.localizzazioneibrida.rfid.RfidReaderFactory;

/**
 * Localizzazione indoor (tesi, par. 3.4): legge i tag RFID dal reader Bluetooth e mostra la
 * foto della stanza con il cursore gia' impresso. Ogni 3 secondi aggiorna e invia il tag.
 */
public class IndoorActivity extends Activity implements RfidReader.Listener {

    private static final int REQ_DEVICE = 200;

    private TextView myLabel;
    private ImageView foto;
    private final TagRoomMap mappa = TagRoomMap.defaultMap();
    private volatile String tag;
    private RfidReader reader;
    private Client servizio;
    private int timerRfid = 3;
    private boolean paused = true;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private final ServiceConnection conn = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName n, IBinder b) {
            if (!(b instanceof Client.LocalBinder)) return;
            servizio = ((Client.LocalBinder) b).getService();
            if (!paused) servizio.avvia_timer2(timerRfid);
        }

        @Override public void onServiceDisconnected(ComponentName n) { servizio = null; }
    };

    // thread di visualizzazione e invio del tag (ogni 3 secondi, come nella tesi)
    private final Runnable aggiorna = new Runnable() {
        @Override public void run() {
            aggiornaVista();
            ui.postDelayed(this, 3000);
        }
    };

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.indoor);
        UiUtil.applyInsets(this);
        UiUtil.header(this, R.string.titolo_indoor, 0, null, null);
        myLabel = findViewById(R.id.label);
        foto = findViewById(R.id.imageView1);
        timerRfid = getIntent().getIntExtra(MenuActivity.EXTRA_TIMER, 3);
        bindService(new Intent(this, Client.class), conn, Context.BIND_AUTO_CREATE);

        if (!Permissions.request(this, Permissions.bluetooth(), Permissions.REQ_BLUETOOTH)) {
            avviaReader();
        }
    }

    private void avviaReader() {
        if (reader != null) return;
        reader = RfidReaderFactory.create(this);
        if (reader == null) {
            startActivityForResult(new Intent(this, DeviceListActivity.class), REQ_DEVICE);
            return;
        }
        reader.setListener(this);
        reader.connect();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == Permissions.REQ_BLUETOOTH) {
            if (Permissions.has(this, Permissions.bluetooth())) {
                avviaReader();
            } else {
                Toast.makeText(this, R.string.permessi_bluetooth_negati, Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_DEVICE) {
            if (resultCode == RESULT_OK) avviaReader(); else finish();
        }
    }

    /** Metodo per mostrare la posizione: sfondo diverso (foto con cursore) per ogni tag. */
    public void mostraPosizione(String tagId) {
        TagRoomMap.Room room = mappa.lookup(tagId);
        if (room == null) return;
        int res = getResources().getIdentifier(room.drawableName, "drawable", getPackageName());
        if (res != 0) foto.setImageResource(res);
    }

    void aggiornaVista() {
        String t = tag;
        mostraPosizione(t);
        if (t == null) {
            myLabel.setText("Nessun tag rilevato");
        } else {
            TagRoomMap.Room room = mappa.lookup(t);
            myLabel.setText("Letto il tag " + (room != null ? String.valueOf(room.number) : t));
            Client.sendTag(this, t); // invio il codice tag al servizio
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        paused = false;
        if (servizio != null) servizio.avvia_timer2(timerRfid);
        ui.post(aggiorna);
    }

    @Override
    protected void onPause() {
        paused = true;
        ui.removeCallbacks(aggiorna);
        if (servizio != null) servizio.pausaTimer2();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (reader != null) {
            reader.setListener(null);
            reader.disconnect();
        }
        unbindService(conn);
        super.onDestroy();
    }

    // ---- RfidReader.Listener (thread in background) ----

    @Override
    public void onTag(String tagId) {
        tag = tagId; // salvo il codice letto
        ui.post(this::aggiornaVistaSoloTag);
    }

    private void aggiornaVistaSoloTag() {
        String t = tag;
        mostraPosizione(t);
        TagRoomMap.Room room = t == null ? null : mappa.lookup(t);
        if (t != null) myLabel.setText("Letto il tag " + (room != null ? String.valueOf(room.number) : t));
    }

    @Override
    public void onState(final RfidReader.State state, final String detail) {
        ui.post(() -> {
            if (isFinishing()) return;
            if (state == RfidReader.State.CONNECTED) {
                Toast.makeText(this, R.string.lettore_connesso, Toast.LENGTH_SHORT).show();
            } else if (state == RfidReader.State.ERROR) {
                Toast.makeText(this, getString(R.string.lettore_errore), Toast.LENGTH_SHORT).show();
            } else if (state == RfidReader.State.DISCONNECTED && detail != null) {
                Toast.makeText(this, R.string.lettore_disconnesso, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
