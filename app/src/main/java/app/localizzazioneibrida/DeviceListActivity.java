package app.localizzazioneibrida;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Scansione, selezione e pairing del lettore RFID Bluetooth (RFCOMM/SPP). */
@SuppressLint("MissingPermission")
public class DeviceListActivity extends Activity {

    private BluetoothAdapter adapter;
    private final List<BluetoothDevice> devices = new ArrayList<>();
    private DeviceAdapter listAdapter;
    private TextView stato;
    private Button cerca;
    private BluetoothDevice pairing;
    private boolean receiversRegistered;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                BluetoothDevice d = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (d != null && !contains(d)) {
                    devices.add(d);
                    listAdapter.notifyDataSetChanged();
                }
            } else if (BluetoothAdapter.ACTION_DISCOVERY_STARTED.equals(action)) {
                stato.setText(R.string.ricerca_in_corso);
                cerca.setEnabled(false);
            } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                stato.setText(devices.isEmpty() ? R.string.nessun_dispositivo : R.string.scegli_dispositivo);
                cerca.setEnabled(true);
            } else if (BluetoothDevice.ACTION_BOND_STATE_CHANGED.equals(action)) {
                BluetoothDevice d = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                int bond = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR);
                if (pairing != null && d != null && d.getAddress().equals(pairing.getAddress())) {
                    if (bond == BluetoothDevice.BOND_BONDED) {
                        scegli(d);
                    } else if (bond == BluetoothDevice.BOND_NONE) {
                        pairing = null;
                        Toast.makeText(DeviceListActivity.this, R.string.pairing_fallito,
                                Toast.LENGTH_LONG).show();
                    }
                }
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.device_list);
        UiUtil.applyInsets(this);
        UiUtil.header(this, R.string.titolo_lettore, 0, null, null);
        setResult(RESULT_CANCELED);

        stato = findViewById(R.id.stato);
        cerca = findViewById(R.id.cerca);
        ListView lv = findViewById(R.id.lista);
        listAdapter = new DeviceAdapter();
        lv.setAdapter(listAdapter);
        lv.setOnItemClickListener((p, v, pos, id) -> clicca(devices.get(pos)));
        cerca.setOnClickListener(v -> avviaScansione());

        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        adapter = bm == null ? null : bm.getAdapter();
        if (adapter == null) {
            stato.setText(R.string.bluetooth_assente);
            cerca.setEnabled(false);
            return;
        }
        if (!Permissions.request(this, Permissions.bluetooth(), Permissions.REQ_BLUETOOTH)) {
            caricaAbbinati();
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == Permissions.REQ_BLUETOOTH) {
            if (Permissions.has(this, Permissions.bluetooth())) {
                caricaAbbinati();
            } else {
                stato.setText(R.string.permessi_bluetooth_negati);
            }
        }
    }

    private void caricaAbbinati() {
        if (adapter == null) return;
        if (!adapter.isEnabled()) {
            stato.setText(R.string.bluetooth_spento);
        } else {
            stato.setText(R.string.scegli_dispositivo);
        }
        try {
            for (BluetoothDevice d : adapter.getBondedDevices()) {
                if (!contains(d)) devices.add(d);
            }
        } catch (SecurityException ignored) {
            // permesso BLUETOOTH_CONNECT non concesso
        }
        listAdapter.notifyDataSetChanged();
    }

    private void avviaScansione() {
        if (adapter == null || !Permissions.has(this, Permissions.bluetooth())) {
            Permissions.request(this, Permissions.bluetooth(), Permissions.REQ_BLUETOOTH);
            return;
        }
        if (!adapter.isEnabled()) {
            stato.setText(R.string.bluetooth_spento);
            return;
        }
        registraReceiver();
        if (adapter.isDiscovering()) adapter.cancelDiscovery();
        adapter.startDiscovery();
    }

    private void registraReceiver() {
        if (receiversRegistered) return;
        IntentFilter f = new IntentFilter(BluetoothDevice.ACTION_FOUND);
        f.addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED);
        f.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        f.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        registerReceiver(receiver, f);
        receiversRegistered = true;
    }

    private void clicca(BluetoothDevice d) {
        if (adapter != null && adapter.isDiscovering()) adapter.cancelDiscovery();
        if (d.getBondState() == BluetoothDevice.BOND_BONDED) {
            scegli(d);
        } else {
            registraReceiver();
            pairing = d;
            stato.setText(R.string.pairing_in_corso);
            if (!d.createBond()) {
                pairing = null;
                Toast.makeText(this, R.string.pairing_fallito, Toast.LENGTH_LONG).show();
            }
        }
    }

    private void scegli(BluetoothDevice d) {
        String name = d.getName();
        AppSettings.setReader(this, d.getAddress(), name == null ? d.getAddress() : name);
        setResult(RESULT_OK);
        finish();
    }

    private boolean contains(BluetoothDevice d) {
        for (BluetoothDevice x : devices) if (x.getAddress().equals(d.getAddress())) return true;
        return false;
    }

    @Override
    protected void onDestroy() {
        if (adapter != null && adapter.isDiscovering()) {
            try { adapter.cancelDiscovery(); } catch (SecurityException ignored) { }
        }
        if (receiversRegistered) unregisterReceiver(receiver);
        super.onDestroy();
    }

    private class DeviceAdapter extends BaseAdapter {
        @Override public int getCount() { return devices.size(); }

        @Override public Object getItem(int i) { return devices.get(i); }

        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View convert, ViewGroup parent) {
            View v = convert != null ? convert
                    : LayoutInflater.from(DeviceListActivity.this).inflate(R.layout.item_device, parent, false);
            BluetoothDevice d = devices.get(i);
            String name;
            try { name = d.getName(); } catch (SecurityException e) { name = null; }
            ((TextView) v.findViewById(R.id.nome)).setText(name == null ? "(senza nome)" : name);
            String bond = d.getBondState() == BluetoothDevice.BOND_BONDED
                    ? getString(R.string.abbinato) : getString(R.string.non_abbinato);
            ((TextView) v.findViewById(R.id.indirizzo)).setText(d.getAddress() + " \u2022 " + bond);
            return v;
        }
    }
}
