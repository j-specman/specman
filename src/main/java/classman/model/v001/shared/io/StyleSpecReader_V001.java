package classman.model.v001.shared.io;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.StyleProperty_V001;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Reads the style(...) of an element out of the parse tree of any grammar which spells the rule as all of them do:
 * {@code styleSpec : STYLE LPAREN styleEntry (COMMA styleEntry)* RPAREN}, and a style entry is a key, an equals sign and
 * a value. The checks are those of the shared {@link StyleReader_V001}.
 * @param <E> the parse exception of the form
 */
public class StyleSpecReader_V001<E extends Exception> {
    private final StyleReader_V001<E> reader;

    /** @param elementWord what the element is called in the messages, like "class"
     * @param properties the parts of a style which the element has
     * @param problems makes the exception for a message */
    public StyleSpecReader_V001(String elementWord, Set<StyleProperty_V001> properties, Function<String, E> problems) {
        this.reader = new StyleReader_V001<>(elementWord, properties, problems);
    }

    /** @param spec the context of the styleSpec rule, null if the element has none
     * @return the style, a standard one if there is no style(...)
     * @throws E see {@link StyleReader_V001#read} */
    public ElementStyleModel_V001 read(ParserRuleContext spec) throws E {
        List<StyleEntry_V001> entries = new ArrayList<>();
        if (spec != null) {
            for (ParseTree child : spec.children) {
                if (child instanceof ParserRuleContext entry) {
                    entries.add(new StyleEntry_V001(propertyOf(entry.getStart()), entry.getStart(), valueOf(entry)));
                }
            }
        }
        return reader.read(entries);
    }

    /** The value is the third part of an entry: key, equals sign, value. */
    private static Token valueOf(ParserRuleContext entry) {
        ParseTree value = entry.getChild(2);
        return value instanceof TerminalNode terminal ? terminal.getSymbol() : ((ParserRuleContext) value).getStart();
    }

    private static StyleProperty_V001 propertyOf(Token key) {
        return switch (key.getText()) {
            case "fill" -> StyleProperty_V001.FILL;
            case "textcolor" -> StyleProperty_V001.TEXT_COLOR;
            case "linecolor" -> StyleProperty_V001.LINE_COLOR;
            case "font" -> StyleProperty_V001.FONT;
            case "fontsize" -> StyleProperty_V001.FONT_SIZE;
            default -> throw new IllegalStateException("Unknown style key: " + key.getText());
        };
    }
}
