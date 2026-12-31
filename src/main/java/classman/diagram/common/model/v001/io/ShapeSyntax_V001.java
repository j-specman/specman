package classman.diagram.common.model.v001.io;

import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;

import java.util.ArrayList;
import java.util.List;

/** The parts of a box, ellipse or text field in the source as the parser of a diagram form found them in its own parse
 * tree, before anything is checked. {@link ShapeReader_V001} turns it into the model. A part which the source doesn't
 * have is null (false for the words). */
public class ShapeSyntax_V001 {
    /** The ID without parentheses, as in the model. */
    public String id;
    public ChangeModel_V001 change;
    public Token x;
    public Token y;
    public Token width;
    /** The height of size(width, height). */
    public Token height;
    /** The number of radius=N, a box only. */
    public Token radius;
    public String alignHorizontal;
    public String alignVertical;
    public boolean isBold;
    public boolean isItalic;
    /** The context of the styleSpec rule. */
    public ParserRuleContext styleSpec;
    public final List<OutlineEntrySyntax_V001> outline = new ArrayList<>();
    /** The text without quotes. */
    public String text;
    public TextChangeModel_V001 textChange;
}
