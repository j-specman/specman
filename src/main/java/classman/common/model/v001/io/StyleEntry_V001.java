package classman.common.model.v001.io;

import classman.common.model.v001.StyleProperty_V001;
import org.antlr.v4.runtime.Token;

/** One entry of a style(...) as the parser of a diagram kind found it: which part of the style it sets and where it
 * stands, so that the shared reader can say what is wrong with it. */
public class StyleEntry_V001 {
    public final StyleProperty_V001 property;
    /** The word which names the part, like fill. */
    public final Token key;
    /** The value as written, a color with its quotes. */
    public final Token value;

    public StyleEntry_V001(StyleProperty_V001 property, Token key, Token value) {
        this.property = property;
        this.key = key;
        this.value = value;
    }
}
