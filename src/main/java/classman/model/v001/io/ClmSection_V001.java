package classman.model.v001.io;

/** The sections of a .clm file, each of which starts with a marker line in column 0, see ClassmanModel_V001.g4. */
enum ClmSection_V001 {
    PROFILE,
    MODEL,
    DIAGRAMS,
    APPENDIX;

    /** @return the text of the marker line without its line break, like === PROFILE === */
    String marker() {
        return "=== " + name() + " ===";
    }

    /** @return the marker line with its line break */
    String line() {
        return marker() + "\n";
    }
}
