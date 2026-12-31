package classman.diagram.common.model.v001.io;

import org.antlr.v4.runtime.Token;

/** One entry of the line(...) of a shape as the parser of a diagram form found it: the word which names it and, for the
 * width, its number, so that the shared reader can say what is wrong with it. */
public class OutlineEntrySyntax_V001 {
    /** The word of the entry: width, dashed, dotted or sketchy. */
    public final Token key;
    /** The number behind width=, null for the other entries. */
    public final Token number;

    public OutlineEntrySyntax_V001(Token key, Token number) {
        this.key = key;
        this.number = number;
    }
}
