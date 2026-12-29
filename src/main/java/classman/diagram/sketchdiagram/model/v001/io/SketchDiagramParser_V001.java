package classman.diagram.sketchdiagram.model.v001.io;

import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.SettingsSpecContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.SettingEntryContext;
import classman.diagram.common.model.v001.io.SettingEntry_V001;
import classman.diagram.common.model.v001.io.DiagramSettingsReader_V001;
import classman.diagram.common.model.v001.DiagramSettingsModel_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.model.v001.shared.TextChangeModel_V001;
import classman.model.v001.shared.io.StyleSpecReader_V001;
import classman.model.v001.shared.io.SyntaxErrorCollector;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.ArrowSize_V001;
import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;
import classman.diagram.sketchdiagram.model.v001.BoxModel_V001;
import classman.diagram.sketchdiagram.model.v001.EllipseModel_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.sketchdiagram.model.v001.IconModel_V001;
import classman.diagram.sketchdiagram.model.v001.HorizontalAlign_V001;
import classman.diagram.sketchdiagram.model.v001.LineEndModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.LinePattern_V001;
import classman.diagram.sketchdiagram.model.v001.OutlineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Lexer;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.AlignSpecContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.ArrowEndContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.ArrowsSpecContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.BackupTextContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.BoxContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.ChangeMarkContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.DiagramNameContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.EllipseContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.ElementContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.ExtentSpecContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.GroupContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.IconContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.LineElementContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.LineEndContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.OutlineEntryContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.OutlineSpecContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.ShapeHeadContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.ShapeTextContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.SizeSpecContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.SketchDiagramContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.TextChangeContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.TextFieldContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.TextLookContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.WaypointContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.WordOrStringContext;
import classman.diagram.sketchdiagram.model.v001.TextAlignModel_V001;
import classman.diagram.sketchdiagram.model.v001.TextFieldModel_V001;
import classman.diagram.sketchdiagram.model.v001.VerticalAlign_V001;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.List;
import java.util.ArrayList;

import static classman.model.v001.shared.io.SourceText_V001.idText;
import static classman.model.v001.shared.io.SourceText_V001.unquote;

/** Reads the text of a sketch diagram, see SketchDiagram_V001.g4, into the model. */
public class SketchDiagramParser_V001 {
    private final DiagramSettingsReader_V001<SketchDiagramParseException> settingsReader =
        new DiagramSettingsReader_V001<>(SketchDiagramParseException::new);
    private static final int MAX_PERCENT = 100;

    private final StyleSpecReader_V001<SketchDiagramParseException> boxStyleReader =
        new StyleSpecReader_V001<>("box", StyleProperty_V001.ALL, SketchDiagramParseException::new);
    private final StyleSpecReader_V001<SketchDiagramParseException> ellipseStyleReader =
        new StyleSpecReader_V001<>("ellipse", StyleProperty_V001.ALL, SketchDiagramParseException::new);
    private final StyleSpecReader_V001<SketchDiagramParseException> textFieldStyleReader =
        new StyleSpecReader_V001<>("text field", TextFieldModel_V001.STYLE_PROPERTIES, SketchDiagramParseException::new);
    private final StyleSpecReader_V001<SketchDiagramParseException> lineStyleReader =
        new StyleSpecReader_V001<>("line", LineModel_V001.STYLE_PROPERTIES, SketchDiagramParseException::new);

    /** @throws SketchDiagramParseException if the content has a syntax error or a number which isn't allowed. */
    public SketchDiagramModel_V001 parse(String content) throws SketchDiagramParseException {
        SyntaxErrorCollector errors = new SyntaxErrorCollector();
        SketchDiagram_V001Lexer lexer = new SketchDiagram_V001Lexer(CharStreams.fromString(content));
        lexer.removeErrorListeners();
        lexer.addErrorListener(errors);
        SketchDiagram_V001Parser parser = new SketchDiagram_V001Parser(new CommonTokenStream(lexer));
        parser.removeErrorListeners();
        parser.addErrorListener(errors);
        SketchDiagramContext tree = parser.sketchDiagram();
        if (errors.hasError()) {
            throw new SketchDiagramParseException(errors.firstError());
        }
        return buildDiagram(tree);
    }

    private SketchDiagramModel_V001 buildDiagram(SketchDiagramContext tree) throws SketchDiagramParseException {
        DiagramNameContext name = tree.diagramName();
        SketchDiagramModel_V001 model = new SketchDiagramModel_V001(name == null ? null : text(name));
        model.nameChange = textChange(tree.nameChange);
        model.id = idText(tree.diagramId);
        model.settings = settings(tree.settingsSpec());
        for (ElementContext element : tree.element()) {
            model.elements.add(buildElement(element));
        }
        return model;
    }

    private DiagramSettingsModel_V001 settings(SettingsSpecContext spec) throws SketchDiagramParseException {
        List<SettingEntry_V001> entries = new ArrayList<>();
        if (spec != null) {
            for (SettingEntryContext entry : spec.settingEntry()) {
                entries.add(new SettingEntry_V001(entry.getStart(), entry.NUMBER().getSymbol()));
            }
        }
        return settingsReader.read(entries);
    }

    private AbstractElementModel_V001 buildElement(ElementContext element) throws SketchDiagramParseException {
        if (element.box() != null) {
            return buildBox(element.box());
        }
        if (element.ellipse() != null) {
            return buildEllipse(element.ellipse());
        }
        if (element.textField() != null) {
            return buildTextField(element.textField());
        }
        if (element.icon() != null) {
            return buildIcon(element.icon());
        }
        if (element.lineElement() != null) {
            return buildLine(element.lineElement());
        }
        return buildGroup(element.group());
    }

    private IconModel_V001 buildIcon(IconContext ctx) throws SketchDiagramParseException {
        ShapeHeadContext head = ctx.shapeHead();
        if (head.extentSpec().sizeSpec() == null) {
            throw mistake(head.getStart(), "An icon has a size(width, height).");
        }
        SizeSpecContext size = head.extentSpec().sizeSpec();
        IconModel_V001 model = new IconModel_V001(number(head.placeSpec().NUMBER(0)),
            number(head.placeSpec().NUMBER(1)), atLeast(size.NUMBER(0).getSymbol(), 1, "The width"),
            atLeast(size.NUMBER(1).getSymbol(), 1, "The height"), unquote(ctx.QUOTED_STRING().getText()));
        if (ctx.opacitySpec() != null) {
            model.opacity = opacity(ctx.opacitySpec().NUMBER().getSymbol());
        }
        model.id = id(head.ELEMENT_ID());
        model.stereotypeId = idText(ctx.stereotypeId);
        model.change = change(head.changeMark());
        return model;
    }

    // ---- shapes ----

    private BoxModel_V001 buildBox(BoxContext ctx) throws SketchDiagramParseException {
        ShapeHeadContext head = ctx.shapeHead();
        BoxModel_V001 model = new BoxModel_V001(number(head.placeSpec().NUMBER(0)), number(head.placeSpec().NUMBER(1)),
            width(head.extentSpec()));
        readShape(model, head, ctx.textLook(), ctx.shapeText());
        if (ctx.radiusSpec() != null) {
            model.radius = atLeast(ctx.radiusSpec().NUMBER().getSymbol(), 0, "The radius");
        }
        model.style = boxStyleReader.read(ctx.styleSpec());
        model.outline = outline(ctx.outlineSpec());
        return model;
    }

    private EllipseModel_V001 buildEllipse(EllipseContext ctx) throws SketchDiagramParseException {
        ShapeHeadContext head = ctx.shapeHead();
        EllipseModel_V001 model = new EllipseModel_V001(number(head.placeSpec().NUMBER(0)),
            number(head.placeSpec().NUMBER(1)), width(head.extentSpec()));
        readShape(model, head, ctx.textLook(), ctx.shapeText());
        model.style = ellipseStyleReader.read(ctx.styleSpec());
        model.outline = outline(ctx.outlineSpec());
        return model;
    }

    private TextFieldModel_V001 buildTextField(TextFieldContext ctx) throws SketchDiagramParseException {
        ShapeHeadContext head = ctx.shapeHead();
        TextFieldModel_V001 model = new TextFieldModel_V001(number(head.placeSpec().NUMBER(0)),
            number(head.placeSpec().NUMBER(1)), width(head.extentSpec()));
        readShape(model, head, ctx.textLook(), ctx.shapeText());
        model.style = textFieldStyleReader.read(ctx.styleSpec());
        return model;
    }

    /** Reads what boxes, ellipses and text fields have in common, except the place and the width, which the
     * constructor takes. */
    private void readShape(AbstractShapeModel_V001 model, ShapeHeadContext head, TextLookContext look,
                           ShapeTextContext shapeText) throws SketchDiagramParseException {
        model.id = id(head.ELEMENT_ID());
        model.change = change(head.changeMark());
        if (head.extentSpec().sizeSpec() != null) {
            model.height = atLeast(head.extentSpec().sizeSpec().NUMBER(1).getSymbol(), 1, "The height");
        }
        model.align = align(look.alignSpec());
        model.bold = look.BOLD() != null;
        model.italic = look.ITALIC() != null;
        if (shapeText != null) {
            model.text = unquote(shapeText.QUOTED_STRING().getText());
            model.textChange = textChange(shapeText.textChange());
        }
    }

    private int width(ExtentSpecContext extent) throws SketchDiagramParseException {
        TerminalNode width = extent.sizeSpec() != null ? extent.sizeSpec().NUMBER(0) : extent.widthSpec().NUMBER();
        return atLeast(width.getSymbol(), 1, "The width");
    }

    private TextAlignModel_V001 align(AlignSpecContext spec) {
        if (spec == null) {
            return null;
        }
        return new TextAlignModel_V001(HorizontalAlign_V001.fromKeyword(spec.horizontal.getText()),
            VerticalAlign_V001.fromKeyword(spec.vertical.getText()));
    }

    private OutlineModel_V001 outline(OutlineSpecContext spec) throws SketchDiagramParseException {
        OutlineModel_V001 outline = new OutlineModel_V001();
        if (spec == null) {
            return outline;
        }
        for (OutlineEntryContext entry : spec.outlineEntry()) {
            if (entry.WIDTH() != null) {
                if (outline.width != null) {
                    throw mistake(entry.getStart(), "The line has a width twice.");
                }
                outline.width = atLeast(entry.NUMBER().getSymbol(), 1, "The width of a line");
            }
            else if (entry.SKETCHY() != null) {
                if (outline.isSketchy) {
                    throw mistake(entry.getStart(), "The line says sketchy twice.");
                }
                outline.isSketchy = true;
            }
            else {
                setPattern(outline, entry);
            }
        }
        return outline;
    }

    private void setPattern(OutlineModel_V001 outline, OutlineEntryContext entry) throws SketchDiagramParseException {
        if (outline.pattern != LinePattern_V001.SOLID) {
            throw mistake(entry.getStart(), "A line is dashed or dotted, not both, and says it once.");
        }
        outline.pattern = entry.DASHED() != null ? LinePattern_V001.DASHED : LinePattern_V001.DOTTED;
    }

    // ---- lines and groups ----

    private LineModel_V001 buildLine(LineElementContext ctx) throws SketchDiagramParseException {
        LineModel_V001 model = new LineModel_V001(lineEnd(ctx.startEnd), lineEnd(ctx.endEnd));
        model.id = id(ctx.ELEMENT_ID());
        model.change = change(ctx.changeMark());
        if (ctx.viaSpec() != null) {
            for (WaypointContext waypoint : ctx.viaSpec().waypoint()) {
                model.waypoints.add(position(waypoint));
            }
        }
        if (ctx.arrowsSpec() != null) {
            readArrows(model, ctx.arrowsSpec());
        }
        model.style = lineStyleReader.read(ctx.styleSpec());
        model.outline = outline(ctx.outlineSpec());
        return model;
    }

    private void readArrows(LineModel_V001 model, ArrowsSpecContext spec)
            throws SketchDiagramParseException {
        for (ArrowEndContext arrowEnd : spec.arrowEnd()) {
            boolean atStart = arrowEnd.START() != null;
            if ((atStart ? model.startArrowhead : model.endArrowhead) != Arrowhead_V001.NONE) {
                throw mistake(arrowEnd.getStart(), "The arrows of a line name " + (atStart ? "start" : "end") + " twice.");
            }
            Arrowhead_V001 kind = arrowEnd.arrowKind() == null
                ? Arrowhead_V001.OPEN : Arrowhead_V001.fromKeyword(arrowEnd.arrowKind().getText());
            ArrowSize_V001 size = arrowEnd.arrowSize() == null
                ? ArrowSize_V001.MEDIUM : ArrowSize_V001.fromKeyword(arrowEnd.arrowSize().getText());
            if (atStart) {
                model.startArrowhead = kind;
                model.startArrowSize = size;
            }
            else {
                model.endArrowhead = kind;
                model.endArrowSize = size;
            }
        }
    }

    private LineEndModel_V001 lineEnd(LineEndContext ctx) throws SketchDiagramParseException {
        if (ctx.waypoint() != null) {
            PositionModel_V001 point = position(ctx.waypoint());
            return LineEndModel_V001.free(point.x, point.y);
        }
        if (ctx.linePoint() != null) {
            int percent = number(ctx.linePoint().NUMBER());
            if (percent < 0 || percent > MAX_PERCENT) {
                throw mistake(ctx.linePoint().NUMBER().getSymbol(),
                    "The percent of the circumference where a line is glued to a shape must be from 0 to 100.");
            }
            return LineEndModel_V001.gluedAt(ctx.linePoint().HEX_ID().getText(), percent);
        }
        return LineEndModel_V001.glued(ctx.HEX_ID().getText());
    }

    private GroupModel_V001 buildGroup(GroupContext ctx) throws SketchDiagramParseException {
        GroupModel_V001 model = new GroupModel_V001();
        model.id = id(ctx.ELEMENT_ID());
        model.change = change(ctx.changeMark());
        for (ElementContext member : ctx.element()) {
            model.members.add(buildElement(member));
        }
        return model;
    }

    // ---- small parts ----

    private PositionModel_V001 position(WaypointContext waypoint) throws SketchDiagramParseException {
        return new PositionModel_V001(number(waypoint.NUMBER(0)), number(waypoint.NUMBER(1)));
    }

    private int number(TerminalNode number) throws SketchDiagramParseException {
        try {
            return Integer.parseInt(number.getText());
        }
        catch (NumberFormatException tooLarge) {
            throw mistake(number.getSymbol(), "The number " + number.getText() + " is too large.");
        }
    }

    private int opacity(Token number) throws SketchDiagramParseException {
        int value = atLeast(number, 1, "The opacity");
        if (value > IconModel_V001.FULL_OPACITY) {
            throw mistake(number, "The opacity is at most " + IconModel_V001.FULL_OPACITY + " percent.");
        }
        return value;
    }

    private int atLeast(Token number, int minimum, String what) throws SketchDiagramParseException {
        int value;
        try {
            value = Integer.parseInt(number.getText());
        }
        catch (NumberFormatException tooLarge) {
            throw mistake(number, "The number " + number.getText() + " is too large.");
        }
        if (value < minimum) {
            throw mistake(number, what + " must be at least " + minimum + ".");
        }
        return value;
    }

    private SketchDiagramParseException mistake(Token token, String message) {
        return new SketchDiagramParseException("line " + token.getLine() + ":" + token.getCharPositionInLine() + " "
            + message);
    }

    private ChangeModel_V001 change(ChangeMarkContext changeMark) throws SketchDiagramParseException {
        if (changeMark == null) {
            return null;
        }
        String typeWord = changeMark.changeType.getText();
        ChangeType_V001 type = ChangeType_V001.fromKeyword(typeWord);
        if (type == null) {
            throw mistake(changeMark.changeType.getStart(), "Unknown change type " + typeWord
                + ", expected added or removed.");
        }
        return new ChangeModel_V001(type, text(changeMark.changeSet));
    }

    private String id(TerminalNode elementId) {
        return elementId == null ? null : idText(elementId.getSymbol());
    }

    private TextChangeModel_V001 textChange(TextChangeContext textChange) {
        if (textChange == null) {
            return null;
        }
        String backup = textChange.backup == null ? null : backupText(textChange.backup);
        return new TextChangeModel_V001(text(textChange.changeSet), backup);
    }

    private String backupText(BackupTextContext backup) {
        return backup.wordOrString() != null ? text(backup.wordOrString()) : backup.getText();
    }

    private String text(DiagramNameContext name) {
        return name.QUOTED_STRING() != null ? unquote(name.QUOTED_STRING().getText()) : name.getText();
    }

    private String text(WordOrStringContext wordOrString) {
        return wordOrString.word() != null ? wordOrString.word().getText()
            : unquote(wordOrString.QUOTED_STRING().getText());
    }
}
