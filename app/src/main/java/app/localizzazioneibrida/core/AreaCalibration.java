package app.localizzazioneibrida.core;

/**
 * Taratura dell'area di prova (tesi, par. 3.3.2, fig. 13): soglie di latitudine/longitudine
 * del giardino di facolta' e correzione delle coordinate verso i viali percorribili.
 * Classe Java pura (nessuna dipendenza Android) per poterla testare con JUnit.
 */
public final class AreaCalibration {

    public enum Zone { OUTSIDE, GARDEN, NEAR_TEST_ROOM, TEST_ROOM }

    public static final double LAT_MAX = 40.968950;
    public static final double LAT_MIN = 40.968690;
    public static final double LON_MIN = 14.208310;
    public static final double LON_MAX = 14.20874;
    public static final double LON_CRITICAL = 14.20863;

    public static final String MSG_OUTSIDE = "Mi trovo fuori dalla zona di interesse";
    public static final String MSG_GARDEN = "Mi trovo nel giardino di facolt\u00e0";
    public static final String MSG_NEAR_TEST = "Mi trovo nei pressi dell'aula di test..";
    public static final String MSG_TEST_ROOM = "AULA TEST: LOCALIZZAZIONE DISPONIBILE";

    public static final class Result {
        public final Zone zone;
        /** true se la posizione e' nella zona di interesse (cursore azzurro, coordinate inviate). */
        public final boolean inside;
        public final double latitude;
        public final double longitude;
        public final String message;

        Result(Zone zone, boolean inside, double lat, double lon, String message) {
            this.zone = zone;
            this.inside = inside;
            this.latitude = lat;
            this.longitude = lon;
            this.message = message;
        }
    }

    private AreaCalibration() { }

    public static Result evaluate(double latitude, double longitude) {
        if (latitude > LAT_MAX || latitude < LAT_MIN) {
            return new Result(Zone.OUTSIDE, false, latitude, longitude, MSG_OUTSIDE);
        }
        if (longitude < LON_MIN || longitude > LON_MAX) {
            return new Result(Zone.OUTSIDE, false, latitude, longitude, MSG_OUTSIDE);
        }
        // CASO B: zona di interesse (giardino)
        double lat = latitude;
        double lon = longitude;
        Zone zone = Zone.GARDEN;
        String msg = MSG_GARDEN;
        if (longitude > LON_CRITICAL) {
            // fascia critica: mi metto nel corridoio
            zone = Zone.NEAR_TEST_ROOM;
            msg = MSG_NEAR_TEST;
            if (latitude < 40.96887 && latitude > 40.96869) {
                zone = Zone.TEST_ROOM;
                msg = MSG_TEST_ROOM;
            }
            lon = 14.20871;
        } else if (latitude <= 40.96887 && latitude >= 40.96874) {
            lat = 40.96879;
        } else if (latitude > 40.96887) {
            if (longitude < 14.20842 || longitude > 14.20859) {
                lat = 40.96893;
            } else {
                lon = 14.20850;
            }
        } else { // latitude < 40.96874
            if (longitude < 14.20842 || longitude > 14.20859) {
                lat = 40.96867;
            } else {
                lon = 14.20850;
            }
        }
        return new Result(zone, true, lat, lon, msg);
    }

    /** Arrotonda a n cifre decimali (metodo ARROTONDA della tesi). */
    public static double arrotonda(double value, int digits) {
        double f = Math.pow(10, digits);
        return Math.round(value * f) / f;
    }
}
