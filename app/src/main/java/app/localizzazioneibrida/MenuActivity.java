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
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.NumberPicker;
import android.widget.Toast;

import app.localizzazioneibrida.core.ChatProtocol;
import app.localizzazioneibrida.rfid.RfidReaderFactory;

/** Menu principale ("Menu_iniziale" nella tesi, par. 3.2): connessione, login, frequenza, avvio. */
public class MenuActivity extends Activity implements Client.ConnectionListener {

    public static final String EXTRA_TIMER = "contatore_timer";
    public static final String EXTRA_TIMER_RFID = "contatore_timer_rfid";
    private static final int REQ_DEVICE = 100;

    private Client servizio;
    private Button connessione;
    private Button login;
    private EditText nomeutente;
    private NumberPicker gpsCont;
    private NumberPicker rfidCont;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private final ServiceConnection conn = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName n, IBinder b) {
            if (!(b instanceof Client.LocalBinder)) return;
            servizio = ((Client.LocalBinder) b).getService();
            servizio.setConnectionListener(MenuActivity.this);
        }

        @Override public void onServiceDisconnected(ComponentName n) { servizio = null; }
    };

    // contestualizzazione dei pulsanti di connessione e login (timer 100 ms come nella tesi)
    private final Runnable aggiornaUi = new Runnable() {
        @Override public void run() {
            boolean connesso = servizio != null && servizio.isConnected();
            boolean loggato = servizio != null && servizio.isLoggedIn();
            connessione.setText(connesso ? R.string.disconnetti : R.string.connetti);
            login.setText(loggato ? R.string.logout : R.string.login);
            ui.postDelayed(this, 100);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.menu_iniziale);
        UiUtil.applyInsets(this);
        UiUtil.header(this, R.string.app_name, R.drawable.ic_more, v ->
                startActivity(new Intent(this, SettingsActivity.class)),
                getString(R.string.impostazioni));

        final Button outdoor = findViewById(R.id.button1);
        final Button indoor = findViewById(R.id.button2);
        login = findViewById(R.id.button4);
        connessione = findViewById(R.id.button3);
        nomeutente = findViewById(R.id.editText1);
        gpsCont = findViewById(R.id.numberPicker1);
        rfidCont = findViewById(R.id.numberPicker2);

        gpsCont.setMaxValue(10);
        gpsCont.setMinValue(3);
        rfidCont.setMaxValue(10);
        rfidCont.setMinValue(3);
        gpsCont.setValue(3);
        rfidCont.setValue(3);
        gpsCont.setWrapSelectorWheel(true);
        rfidCont.setWrapSelectorWheel(true);
        UiUtil.styleNumberPicker(gpsCont);
        UiUtil.styleNumberPicker(rfidCont);

        Intent svc = new Intent(this, Client.class);
        startService(svc);
        bindService(svc, conn, Context.BIND_AUTO_CREATE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ui.post(aggiornaUi);
    }

    @Override
    protected void onPause() {
        ui.removeCallbacks(aggiornaUi);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (servizio != null) servizio.setConnectionListener(null);
        unbindService(conn);
        if (isFinishing()) stopService(new Intent(this, Client.class));
        super.onDestroy();
    }

    // tasto LOGIN
    public void onLoginClicked(View v) {
        String utente = nomeutente.getText().toString().trim();
        boolean connesso = servizio != null && servizio.isConnected();
        if (!connesso) {
            Toast.makeText(this, "Errore: non sei connesso!", Toast.LENGTH_LONG).show();
        } else if (!servizio.isLoggedIn()) {
            if (utente.length() != 0) {
                servizio.send(ChatProtocol.user(utente));
                servizio.setLoggedIn(true);
            } else {
                Toast.makeText(this, "Errore: inserire username", Toast.LENGTH_LONG).show();
            }
        } else { // sono gia' loggato quindi faccio logout
            servizio.send(ChatProtocol.quit());
            servizio.setLoggedIn(false);
        }
    }

    // tasto CONNETTI
    public void onConnettiClicked(View v) {
        if (servizio == null) return;
        if (servizio.isConnected()) {
            if (!servizio.isLoggedIn()) { // non posso uscire senza disconnettermi
                servizio.stateDisconnect();
            } else {
                Toast.makeText(this, "Errore: effettuare prima il logout", Toast.LENGTH_LONG).show();
            }
        } else {
            servizio.stateConnect();
        }
    }

    // tasto OUTDOOR
    public void onOutdoorClicked(View v) {
        Intent i = new Intent(this, OutdoorActivity.class);
        i.putExtra(EXTRA_TIMER, gpsCont.getValue());
        i.putExtra(EXTRA_TIMER_RFID, rfidCont.getValue());
        startActivity(i);
    }

    // tasto INDOOR
    public void onIndoorClicked(View v) {
        if (!RfidReaderFactory.isConfigured(this)) {
            startActivityForResult(new Intent(this, DeviceListActivity.class), REQ_DEVICE);
            return;
        }
        startIndoor();
    }

    private void startIndoor() {
        Intent i = new Intent(this, IndoorActivity.class);
        i.putExtra(EXTRA_TIMER, rfidCont.getValue());
        startActivity(i);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_DEVICE && resultCode == RESULT_OK) startIndoor();
    }

    @Override
    public void onConnectionChanged(boolean connected, String error) {
        if (!connected && error != null) {
            Toast.makeText(this, "Errore: connessione al server non riuscita", Toast.LENGTH_LONG).show();
        }
    }
}
