package classman.classdiagram.model.v001.io;

import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The form of a diagram, told by the first word of its source: classdiagram, sequencediagram. Blanks and comments
 * in front of it, the JSON envelope on the first line among them, don't count. */
public enum DiagramForm_V001 {
    CLASS_DIAGRAM("classdiagram"),
    SEQUENCE_DIAGRAM("sequencediagram");

    private static final Pattern FIRST_WORD =
        Pattern.compile("^(?:\\s++|//[^\\n]*+)*+([\\p{L}_][\\p{L}\\p{N}_]*)");

    private final String keyword;

    DiagramForm_V001(String keyword) {
        this.keyword = keyword;
    }

    /** @return the form whose keyword the source begins with. A source which has no word at all is taken for a class
     * diagram, so that its parser reports the syntax error.
     * @throws IllegalArgumentException if the source begins with a word which is no diagram keyword */
    public static DiagramForm_V001 of(String source) {
        Matcher first = FIRST_WORD.matcher(source);
        if (!first.find()) {
            return CLASS_DIAGRAM;
        }
        for (DiagramForm_V001 form : values()) {
            if (form.keyword.equals(first.group(1))) {
                return form;
            }
        }
        throw new IllegalArgumentException("Unknown diagram type " + first.group(1) + ", a diagram begins with "
            + String.join(" or ", Arrays.stream(values()).map(form -> form.keyword).toList()) + ".");
    }
}
