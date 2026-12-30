package classman.model.v001.shared.io;

import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.Multiplicity_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.model.v001.shared.TaggedValueModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;
import org.antlr.v4.runtime.Token;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** The elementary parts of the text format which the model file and all diagram kinds share: strings, words, IDs and
 * change marks. */
public final class SourceText_V001 {
    private static final Pattern NAME = Pattern.compile("[\\p{L}_][\\p{L}\\p{N}_]*(?:[-/][\\p{L}\\p{N}_]+)*");
    private static final Pattern INTEGER = Pattern.compile("-?[0-9]+");

    /** The word of the mark which says that a change set added or removed an element, written change(added, yellow). */
    public static final String CHANGE_WORD = "change";
    /** The word of the mark which says that a change set changed a text, written was(yellow, Old). */
    public static final String TEXT_CHANGE_WORD = "was";
    /** The word which starts the line which makes a class the association class of an association, aggregation or composition. */
    public static final String ASSOC_CLASS_WORD = "assocclass";

    private SourceText_V001() {
    }

    // ---- reading ----

    /** @return the text of an ID token, which has its eight hex characters in parentheses, without them; null for no token */
    public static String idText(Token elementId) {
        return elementId == null ? null : elementId.getText().substring(1, elementId.getText().length() - 1);
    }

    /** The text of a quoted string without the quotes, with its escapes resolved. */
    public static String unquote(String quotedString) {
        String body = quotedString.substring(1, quotedString.length() - 1);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            if (c != '\\') {
                text.append(c);
                continue;
            }
            i++;
            char escaped = body.charAt(i);
            if (escaped == 'n') {
                text.append('\n');
            } else if (escaped == 'u' && isUnicodeEscape(body, i)) {
                text.append((char) Integer.parseInt(body.substring(i + 1, i + 5), 16));
                i += 4;
            } else if (escaped == '"' || escaped == '\\') {
                text.append(escaped);
            } else {
                text.append('\\').append(escaped);
            }
        }
        return text.toString();
    }

    /** True if the u at the given index starts a unicode escape: four hex digits follow. */
    private static boolean isUnicodeEscape(String body, int indexOfU) {
        return indexOfU + 4 < body.length() && body.substring(indexOfU + 1, indexOfU + 5).matches("[0-9a-fA-F]{4}");
    }

    // ---- writing ----

    /** @return true if the text can be written without quotes as a name: letters, digits, '_', and '-' or '/' between them */
    public static boolean isPlainName(String text) {
        return NAME.matcher(text).matches();
    }

    /** A simple word as it is, anything else in quotes. */
    public static String word(String word) {
        return isPlainName(word) ? word : quoted(word);
    }

    /**
     * A string in double quotes with the escapes the grammar knows. A backtick is written as an escape too,
     * because a diagram source in a Specman model file must not contain one.
     */
    public static String quoted(String text) {
        StringBuilder quoted = new StringBuilder("\"");
        for (char c : text.replace("\r\n", "\n").toCharArray()) {
            switch (c) {
                case '"':
                    quoted.append("\\\"");
                    break;
                case '\\':
                    quoted.append("\\\\");
                    break;
                case '\n':
                case '\r':
                    quoted.append("\\n");
                    break;
                case '`':
                    quoted.append("\\u0060");
                    break;
                default:
                    quoted.append(c);
            }
        }
        return quoted.append('"').toString();
    }

    public static void appendId(StringBuilder out, String id) {
        if (id != null) {
            out.append(" (").append(id).append(')');
        }
    }

    /** Writes the parts of the style which are set, style(fill="#ffffff", font=Roboto), nothing if none is. */
    public static void appendStyle(StringBuilder out, ElementStyleModel_V001 style) {
        List<String> entries = new ArrayList<>();
        if (style.fill != null) {
            entries.add(StyleProperty_V001.FILL.keyword() + "=" + quoted(style.fill));
        }
        if (style.textColor != null) {
            entries.add(StyleProperty_V001.TEXT_COLOR.keyword() + "=" + quoted(style.textColor));
        }
        if (style.lineColor != null) {
            entries.add(StyleProperty_V001.LINE_COLOR.keyword() + "=" + quoted(style.lineColor));
        }
        if (style.font != null) {
            entries.add(StyleProperty_V001.FONT.keyword() + "=" + style.font.sourceName);
        }
        if (style.fontSize != null) {
            entries.add(StyleProperty_V001.FONT_SIZE.keyword() + "=" + style.fontSize);
        }
        if (!entries.isEmpty()) {
            out.append(" style(").append(String.join(", ", entries)).append(')');
        }
    }

    /** @return whether the text of a source may have a change mark, which it surely has not if it lacks the start of one,
     * change( or was(. This is only a quick look at the text, no reading of it: a text which only says change( somewhere,
     * like a note, has no mark, so whoever needs to be sure has to read the source. */
    public static boolean mayHaveChangeMarks(String source) {
        return source.contains(CHANGE_WORD + "(") || source.contains(TEXT_CHANGE_WORD + "(");
    }

    public static void appendChange(StringBuilder out, ChangeModel_V001 change) {
        if (change != null) {
            out.append(" ").append(CHANGE_WORD).append('(').append(change.type.keyword()).append(", ").append(word(change.changeSet)).append(')');
        }
    }

    public static void appendTextChange(StringBuilder out, TextChangeModel_V001 change) {
        if (change != null) {
            out.append(" ").append(TEXT_CHANGE_WORD).append('(').append(word(change.changeSet));
            if (change.backup != null) {
                out.append(", ").append(backupText(change.backup));
            }
            out.append(')');
        }
    }

    /** Writes a stereotype with the change mark of its text, its ID and its change mark, nothing if there is none. */
    public static void appendStereotype(StringBuilder out, String stereotype, TextChangeModel_V001 textChange,
                                        String id, ChangeModel_V001 elementChange) {
        if (stereotype != null) {
            out.append(" <<").append(stereotype).append(">>");
            appendTextChange(out, textChange);
            appendId(out, id);
            appendChange(out, elementChange);
        }
    }

    /** Writes the tagged values in braces, {A=1, B=2}, each with its marks, nothing if there are none. */
    public static void appendTaggedValues(StringBuilder out, List<TaggedValueModel_V001> taggedValues) {
        if (taggedValues.isEmpty()) {
            return;
        }
        out.append(" {");
        for (int i = 0; i < taggedValues.size(); i++) {
            if (i > 0) {
                out.append(", ");
            }
            appendTaggedValue(out, taggedValues.get(i));
        }
        out.append('}');
    }

    private static void appendTaggedValue(StringBuilder out, TaggedValueModel_V001 tag) {
        out.append(word(tag.key));
        if (tag.change == null) {
            appendTextChange(out, tag.keyChange);
        }
        out.append('=');
        if (tag.value != null && !tag.value.isEmpty()) {
            out.append(INTEGER.matcher(tag.value).matches() ? tag.value : word(tag.value));
        }
        if (tag.change != null) {
            appendChange(out, tag.change);
        }
        else {
            appendTextChange(out, tag.valueChange);
        }
    }

    /** Bare if it is a multiplicity or a simple word, else in quotes. */
    private static String backupText(String backup) {
        return Multiplicity_V001.isBare(backup) ? backup : word(backup);
    }
}
