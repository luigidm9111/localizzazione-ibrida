package app.localizzazioneibrida.core;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mappatura identificativo tag RFID -> stanza/foto (tesi, par. 3.4.2, metodo mostra_posizione()).
 * Ogni tag corrisponde a una foto della sala con il cursore gia' impresso.
 */
public final class TagRoomMap {

    public static final class Room {
        public final int number;
        public final String drawableName;

        Room(int number, String drawableName) {
            this.number = number;
            this.drawableName = drawableName;
        }
    }

    private final Map<String, Room> rooms = new LinkedHashMap<>();

    public TagRoomMap put(String tagId, int number, String drawableName) {
        rooms.put(key(tagId), new Room(number, drawableName));
        return this;
    }

    /** Stanza associata al tag, oppure null se il tag non e' mappato. */
    public Room lookup(String tagId) {
        if (tagId == null) return null;
        return rooms.get(key(tagId));
    }

    public int size() { return rooms.size(); }

    private static String key(String id) {
        String s = id.trim().toUpperCase();
        int i = 0;
        while (i < s.length() - 1 && s.charAt(i) == '0') i++;
        return s.substring(i);
    }

    /** I sette tag della sala di prova indicati nella tesi (foto_tag1 ... foto_tag7). */
    public static TagRoomMap defaultMap() {
        TagRoomMap m = new TagRoomMap();
        for (int i = 1; i <= 7; i++) {
            m.put("1280000000001106" + i, i, "foto_tag" + i);
        }
        return m;
    }
}
