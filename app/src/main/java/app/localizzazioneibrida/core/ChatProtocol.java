package app.localizzazioneibrida.core;

import java.util.Locale;

/** Protocollo testuale "tipo chat" del server di monitoraggio (tesi, par. 3.6.1). */
public final class ChatProtocol {
    private ChatProtocol() { }

    public static String user(String nickname) { return "/user " + nickname; }

    public static String quit() { return "/quit"; }

    public static String list() { return "/list"; }

    public static String msg(String text) { return "/msg " + text; }

    public static String gps(String latitude, String longitude) {
        return "/msg gps:" + latitude + " " + longitude;
    }

    public static String gps(double latitude, double longitude) {
        return gps(fmt(latitude), fmt(longitude));
    }

    public static String rfid(String tagId) { return "/msg rfid:" + tagId; }

    /** Numero con punto decimale indipendente dalla lingua del dispositivo. */
    public static String fmt(double v) {
        return String.format(Locale.US, "%s", Double.toString(v));
    }
}
