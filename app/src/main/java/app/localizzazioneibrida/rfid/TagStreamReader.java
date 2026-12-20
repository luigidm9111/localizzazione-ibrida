package app.localizzazioneibrida.rfid;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/** Legge uno stream seriale e inoltra al listener ogni tag completo. */
public final class TagStreamReader {

    private TagStreamReader() { }

    /**
     * Blocca finche' lo stream termina (EOF) o genera IOException.
     * @return numero di tag letti
     */
    public static int pump(InputStream in, RfidTagParser parser, RfidReader.Listener listener)
            throws IOException {
        byte[] buf = new byte[512];
        int n;
        int count = 0;
        while ((n = in.read(buf)) > -1) {
            List<String> tags = parser.feed(buf, 0, n);
            for (String t : tags) {
                count++;
                if (listener != null) listener.onTag(t);
            }
        }
        return count;
    }
}
