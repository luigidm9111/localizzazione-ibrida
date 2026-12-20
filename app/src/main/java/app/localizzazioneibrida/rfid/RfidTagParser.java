package app.localizzazioneibrida.rfid;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Parser dello stream seriale di un reader RFID SPP: un tag per riga (terminatore \n, \r o \r\n),
 * identificativo in ASCII decimale oppure esadecimale (con o senza prefisso 0x / "TAG:" / separatori).
 * E' pensato per ricevere byte "a pezzi" (i pacchetti RFCOMM possono spezzare le righe).
 */
public final class RfidTagParser {

    public static final int MAX_LINE = 128;

    private static final Pattern SEPARATED_HEX =
            Pattern.compile("^[0-9A-Fa-f]{2}([:\\- ][0-9A-Fa-f]{2})+$");
    private static final Pattern PREFIX =
            Pattern.compile("^[A-Za-z]{2,5}\\s*[:=]\\s*(.+)$");
    private static final Pattern ID = Pattern.compile("^[0-9A-Fa-f]{4,64}$");

    private final StringBuilder line = new StringBuilder();
    private boolean overflow;

    /** Consuma byte e restituisce i tag completi (normalizzati) trovati. */
    public List<String> feed(byte[] data, int offset, int length) {
        List<String> out = new ArrayList<>();
        for (int i = offset; i < offset + length; i++) {
            int b = data[i] & 0xFF;
            if (b == '\n' || b == '\r') {
                if (!overflow) {
                    String tag = normalize(line.toString());
                    if (tag != null) out.add(tag);
                }
                line.setLength(0);
                overflow = false;
            } else if (!overflow) {
                if (line.length() >= MAX_LINE) {
                    overflow = true;
                    line.setLength(0);
                } else if (b >= 0x20 && b < 0x7F) {
                    line.append((char) b);
                } // altri byte di controllo/non ASCII sono ignorati
            }
        }
        return out;
    }

    public List<String> feed(String text) {
        byte[] b = text.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
        return feed(b, 0, b.length);
    }

    public void reset() {
        line.setLength(0);
        overflow = false;
    }

    /** Normalizza una riga in un ID tag (maiuscolo, senza separatori) oppure null se non valida. */
    public static String normalize(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return null;
        if (SEPARATED_HEX.matcher(s).matches()) {
            s = s.replaceAll("[:\\- ]", "");
        } else {
            java.util.regex.Matcher m = PREFIX.matcher(s);
            if (m.matches()) s = m.group(1).trim();
            if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2);
            s = s.replaceAll("\\s+", "");
        }
        if (!ID.matcher(s).matches()) return null;
        return s.toUpperCase(Locale.ROOT);
    }
}
