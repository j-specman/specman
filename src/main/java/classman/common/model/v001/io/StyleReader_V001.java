package classman.common.model.v001.io;

import classman.common.model.v001.ElementStyleModel_V001;
import classman.common.model.v001.FontFamily_V001;
import classman.common.model.v001.StyleProperty_V001;
import org.antlr.v4.runtime.Token;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Turns the entries of a style(...) into the style of an element and checks what the grammars leave open. Each form
 * finds the entries in its own parse tree and says with the exception it wants to throw how a problem is reported.
 * @param <E> the parse exception of the form */
public class StyleReader_V001<E extends Exception> {
    private static final Pattern COLOR = Pattern.compile("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?");

    private final String elementWord;
    private final Set<StyleProperty_V001> properties;
    private final Function<String, E> problems;

    /** @param elementWord what the element is called in the messages, like "class"
     * @param properties the parts of a style which the element has
     * @param problems makes the exception for a message */
    public StyleReader_V001(String elementWord, Set<StyleProperty_V001> properties, Function<String, E> problems) {
        this.elementWord = elementWord;
        this.properties = properties;
        this.problems = problems;
    }

    /** @return the style, a standard one if there are no entries
     * @throws E if an entry stands twice or the element hasn't the part, a color isn't written "#rrggbb" or
     * "#rrggbbaa", the font isn't one of Specman's, or the font size isn't one of the sizes */
    public ElementStyleModel_V001 read(List<StyleEntry_V001> entries) throws E {
        ElementStyleModel_V001 style = new ElementStyleModel_V001();
        for (StyleEntry_V001 entry : entries) {
            if (!properties.contains(entry.property)) {
                throw problem(entry.key, "A " + elementWord + " has no " + entry.key.getText() + ".");
            }
            switch (entry.property) {
                case FONT:
                    style.font = set(entry, style.font, font(entry));
                    break;
                case FONT_SIZE:
                    style.fontSize = set(entry, style.fontSize, fontSize(entry));
                    break;
                case FILL:
                    style.fill = set(entry, style.fill, color(entry));
                    break;
                case TEXT_COLOR:
                    style.textColor = set(entry, style.textColor, color(entry));
                    break;
                default:
                    style.lineColor = set(entry, style.lineColor, color(entry));
            }
        }
        return style;
    }

    private String color(StyleEntry_V001 entry) throws E {
        String text = entry.value.getText();
        String color = text.substring(1, text.length() - 1);
        if (!COLOR.matcher(color).matches()) {
            throw problem(entry.value,
                "The " + entry.key.getText() + " of a " + elementWord + " must be a color written \"#rrggbb\" or \"#rrggbbaa\".");
        }
        return color.toLowerCase(Locale.ROOT);
    }

    private FontFamily_V001 font(StyleEntry_V001 entry) throws E {
        FontFamily_V001 font = FontFamily_V001.fromSourceName(entry.value.getText());
        if (font == null) {
            throw problem(entry.value, "The font of a " + elementWord + " must be one of " + fontNames() + ".");
        }
        return font;
    }

    private Integer fontSize(StyleEntry_V001 entry) throws E {
        Integer size = Integer.valueOf(entry.value.getText());
        if (!ElementStyleModel_V001.FONT_SIZES.contains(size)) {
            throw problem(entry.value,
                "The font size of a " + elementWord + " must be one of " + ElementStyleModel_V001.FONT_SIZES + ".");
        }
        return size;
    }

    private <T> T set(StyleEntry_V001 entry, T previous, T value) throws E {
        if (previous != null) {
            throw problem(entry.key, "The style has \"" + entry.key.getText() + "\" twice.");
        }
        return value;
    }

    private static String fontNames() {
        StringBuilder names = new StringBuilder();
        for (FontFamily_V001 family : FontFamily_V001.values()) {
            names.append(names.length() == 0 ? "" : ", ").append(family.sourceName);
        }
        return names.toString();
    }

    private E problem(Token at, String message) {
        return problems.apply("line " + at.getLine() + ":" + at.getCharPositionInLine() + " " + message);
    }
}
