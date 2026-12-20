package app.localizzazioneibrida;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

/** Impostazioni: host/porta del server di tracciamento, lettore RFID, tipo di mappa. */
public class SettingsActivity extends Activity {

    private EditText host;
    private EditText port;
    private CheckBox satellite;
    private TextView lettore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.settings);
        UiUtil.applyInsets(this);
        UiUtil.header(this, R.string.impostazioni, 0, null, null);
        host = findViewById(R.id.host);
        port = findViewById(R.id.porta);
        satellite = findViewById(R.id.satellite);
        lettore = findViewById(R.id.lettore);
        host.setText(AppSettings.host(this));
        port.setText(String.valueOf(AppSettings.port(this)));
        satellite.setChecked(AppSettings.satellite(this));
        findViewById(R.id.scegli_lettore).setOnClickListener(v ->
                startActivity(new Intent(this, DeviceListActivity.class)));
        findViewById(R.id.salva).setOnClickListener(v -> salva());
    }

    @Override
    protected void onResume() {
        super.onResume();
        String name = AppSettings.readerName(this);
        lettore.setText(name == null ? getString(R.string.nessun_lettore)
                : getString(R.string.lettore_scelto, name));
    }

    private void salva() {
        String h = host.getText().toString().trim();
        int p;
        try {
            p = Integer.parseInt(port.getText().toString().trim());
        } catch (NumberFormatException e) {
            p = -1;
        }
        if (h.isEmpty() || p < 1 || p > 65535) {
            Toast.makeText(this, R.string.host_porta_non_validi, Toast.LENGTH_LONG).show();
            return;
        }
        AppSettings.setServer(this, h, p);
        AppSettings.setSatellite(this, satellite.isChecked());
        finish();
    }
}
