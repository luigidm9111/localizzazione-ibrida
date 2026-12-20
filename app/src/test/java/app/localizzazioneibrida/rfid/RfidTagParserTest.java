package app.localizzazioneibrida.rfid;

import static org.junit.Assert.*;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class RfidTagParserTest {

    @Test public void decimalAndHexLines() {
        RfidTagParser p = new RfidTagParser();
        assertEquals(Arrays.asList("128000000000110615", "ABCD1234"),
                p.feed("128000000000110615\r\nabcd1234\n"));
    }

    @Test public void splitAcrossChunks() {
        RfidTagParser p = new RfidTagParser();
        assertTrue(p.feed("12800000").isEmpty());
        assertTrue(p.feed("00000110").isEmpty());
        assertEquals(Arrays.asList("1280000000000110"), p.feed("\r\n"));
    }

    @Test public void prefixesAndSeparators() {
        assertEquals("0A1B2C3D", RfidTagParser.normalize("TAG: 0x0a1b2c3d"));
        assertEquals("0A1B2C3D", RfidTagParser.normalize("0a:1b:2c:3d"));
        assertEquals("0A1B2C3D", RfidTagParser.normalize("0A-1B-2C-3D"));
    }

    @Test public void garbageIsRejected() {
        assertNull(RfidTagParser.normalize(""));
        assertNull(RfidTagParser.normalize("hello world"));
        assertNull(RfidTagParser.normalize("12"));
        RfidTagParser p = new RfidTagParser();
        assertTrue(p.feed(new byte[]{0, 1, 2, '\n', (byte) 0xFF, '\r'}, 0, 6).isEmpty());
    }

    @Test public void overlongLineDiscardedThenRecovers() {
        RfidTagParser p = new RfidTagParser();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 300; i++) sb.append('A');
        List<String> out = p.feed(sb + "\nBEEF0001\n");
        assertEquals(Arrays.asList("BEEF0001"), out);
    }

    @Test public void streamPump() throws Exception {
        List<String> got = new ArrayList<>();
        RfidReader.Listener l = new RfidReader.Listener() {
            public void onTag(String t) { got.add(t); }
            public void onState(RfidReader.State s, String d) { }
        };
        int n = TagStreamReader.pump(new ByteArrayInputStream("1111\n2222\r\n3333\n".getBytes()),
                new RfidTagParser(), l);
        assertEquals(3, n);
        assertEquals(Arrays.asList("1111", "2222", "3333"), got);
    }
}
