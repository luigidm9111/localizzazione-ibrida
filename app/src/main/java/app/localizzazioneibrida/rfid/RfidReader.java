package app.localizzazioneibrida.rfid;

/** Interfaccia astratta di un lettore RFID: emette identificativi di tag e cambi di stato. */
public interface RfidReader {

    enum State { IDLE, CONNECTING, CONNECTED, DISCONNECTED, ERROR }

    interface Listener {
        /** Chiamato da un thread in background. */
        void onTag(String tagId);

        /** Chiamato da un thread in background. */
        void onState(State state, String detail);
    }

    void setListener(Listener listener);

    void connect();

    void disconnect();

    State getState();
}
