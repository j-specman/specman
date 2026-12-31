package classman.diagram.common.model.v001.io;

import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.shape.EllipseModel_V001;
import classman.diagram.common.model.v001.shape.HorizontalAlign_V001;
import classman.diagram.common.model.v001.shape.LinePattern_V001;
import classman.diagram.common.model.v001.shape.OutlineModel_V001;
import classman.diagram.common.model.v001.shape.TextAlignModel_V001;
import classman.diagram.common.model.v001.shape.TextFieldModel_V001;
import classman.diagram.common.model.v001.shape.VerticalAlign_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.model.v001.shared.io.StyleSpecReader_V001;
import org.antlr.v4.runtime.Token;

import java.util.List;
import java.util.function.Function;

/** Turns the parts of a box, ellipse or text field which the parser of a diagram form found into the model, and checks
 * what the grammars leave open: numbers which fit and are large enough, and an outline which says nothing twice. Each
 * form finds the parts in its own parse tree and says with the exception it wants to throw how a problem is reported.
 * @param <E> the parse exception of the form */
public class ShapeReader_V001<E extends Exception> {
    private final Function<String, E> problems;
    private final StyleSpecReader_V001<E> boxStyleReader;
    private final StyleSpecReader_V001<E> ellipseStyleReader;
    private final StyleSpecReader_V001<E> textFieldStyleReader;

    /** @param problems makes the exception for a message */
    public ShapeReader_V001(Function<String, E> problems) {
        this.problems = problems;
        this.boxStyleReader = new StyleSpecReader_V001<>("box", StyleProperty_V001.ALL, problems);
        this.ellipseStyleReader = new StyleSpecReader_V001<>("ellipse", StyleProperty_V001.ALL, problems);
        this.textFieldStyleReader =
            new StyleSpecReader_V001<>("text field", TextFieldModel_V001.STYLE_PROPERTIES, problems);
    }

    public BoxModel_V001 readBox(ShapeSyntax_V001 syntax) throws E {
        BoxModel_V001 box = new BoxModel_V001(number(syntax.x), number(syntax.y), atLeast(syntax.width, 1, "The width"));
        readShape(box, syntax);
        if (syntax.radius != null) {
            box.radius = atLeast(syntax.radius, 0, "The radius");
        }
        box.style = boxStyleReader.read(syntax.styleSpec);
        box.outline = outline(syntax.outline);
        return box;
    }

    public EllipseModel_V001 readEllipse(ShapeSyntax_V001 syntax) throws E {
        EllipseModel_V001 ellipse =
            new EllipseModel_V001(number(syntax.x), number(syntax.y), atLeast(syntax.width, 1, "The width"));
        readShape(ellipse, syntax);
        ellipse.style = ellipseStyleReader.read(syntax.styleSpec);
        ellipse.outline = outline(syntax.outline);
        return ellipse;
    }

    public TextFieldModel_V001 readTextField(ShapeSyntax_V001 syntax) throws E {
        TextFieldModel_V001 textField =
            new TextFieldModel_V001(number(syntax.x), number(syntax.y), atLeast(syntax.width, 1, "The width"));
        readShape(textField, syntax);
        textField.style = textFieldStyleReader.read(syntax.styleSpec);
        return textField;
    }

    /** @return the number of the token, which must fit into an int */
    public int number(Token token) throws E {
        try {
            return Integer.parseInt(token.getText());
        }
        catch (NumberFormatException tooLarge) {
            throw problem(token, "The number " + token.getText() + " is too large.");
        }
    }

    /** @return the number of the token, which must fit into an int and be at least the minimum */
    public int atLeast(Token token, int minimum, String what) throws E {
        int value = number(token);
        if (value < minimum) {
            throw problem(token, what + " must be at least " + minimum + ".");
        }
        return value;
    }

    public E problem(Token at, String message) {
        return problems.apply("line " + at.getLine() + ":" + at.getCharPositionInLine() + " " + message);
    }

    /** What the three kinds have in common, except the place and the width, which the constructor takes. */
    private void readShape(AbstractShapeModel_V001 model, ShapeSyntax_V001 syntax) throws E {
        model.id = syntax.id;
        model.change = syntax.change;
        if (syntax.height != null) {
            model.height = atLeast(syntax.height, 1, "The height");
        }
        if (syntax.alignHorizontal != null) {
            model.align = new TextAlignModel_V001(HorizontalAlign_V001.fromKeyword(syntax.alignHorizontal),
                VerticalAlign_V001.fromKeyword(syntax.alignVertical));
        }
        model.bold = syntax.isBold;
        model.italic = syntax.isItalic;
        model.text = syntax.text;
        model.textChange = syntax.textChange;
    }

    /** @return the outline which the entries of a line(...) say, the standard one for none */
    public OutlineModel_V001 outline(List<OutlineEntrySyntax_V001> entries) throws E {
        OutlineModel_V001 outline = new OutlineModel_V001();
        for (OutlineEntrySyntax_V001 entry : entries) {
            switch (entry.key.getText()) {
                case "width" -> setWidth(outline, entry);
                case "sketchy" -> setSketchy(outline, entry);
                default -> setPattern(outline, entry);
            }
        }
        return outline;
    }

    private void setWidth(OutlineModel_V001 outline, OutlineEntrySyntax_V001 entry) throws E {
        if (outline.width != null) {
            throw problem(entry.key, "The line has a width twice.");
        }
        outline.width = atLeast(entry.number, 1, "The width of a line");
    }

    private void setSketchy(OutlineModel_V001 outline, OutlineEntrySyntax_V001 entry) throws E {
        if (outline.isSketchy) {
            throw problem(entry.key, "The line says sketchy twice.");
        }
        outline.isSketchy = true;
    }

    private void setPattern(OutlineModel_V001 outline, OutlineEntrySyntax_V001 entry) throws E {
        if (outline.pattern != LinePattern_V001.SOLID) {
            throw problem(entry.key, "A line is dashed or dotted, not both, and says it once.");
        }
        outline.pattern = "dashed".equals(entry.key.getText()) ? LinePattern_V001.DASHED : LinePattern_V001.DOTTED;
    }
}
