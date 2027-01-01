package classman.diagram.sketchdiagram.model.v001.io;

import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.SettingsSpecContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.SettingEntryContext;
import classman.diagram.common.model.v001.io.SettingEntry_V001;
import classman.diagram.common.model.v001.io.OutlineEntrySyntax_V001;
import classman.diagram.common.model.v001.io.ShapeReader_V001;
import classman.diagram.common.model.v001.io.ShapeSyntax_V001;
import classman.diagram.common.model.v001.io.LinkReader_V001;
import classman.diagram.common.model.v001.io.LinkSyntax_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.model.v001.shared.io.StyleSpecReader_V001;
import classman.diagram.common.model.v001.io.DiagramSettingsReader_V001;
import classman.diagram.common.model.v001.DiagramSettingsModel_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.model.v001.shared.TextChangeModel_V001;
import classman.model.v001.shared.io.SyntaxErrorCollector;
import classman.diagram.sketchdiagram.model.v001.ArrowSize_V001;
import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.shape.EllipseModel_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.common.model.v001.shape.IconModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineEndModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Lexer;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.ArrowEndContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.ArrowsSpecContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.BackupTextContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.BoxContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.LinkContext;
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
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.StyleSpecContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.SketchDiagramContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.TextChangeContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.TextFieldContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.TextLookContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.WaypointContext;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Parser.WordOrStringContext;
import classman.diagram.common.model.v001.shape.TextFieldModel_V001;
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

    private final ShapeReader_V001<SketchDiagramParseException> shapes =
        new ShapeReader_V001<>(SketchDiagramParseException::new);
    private final LinkReader_V001<SketchDiagramParseException> links = new LinkReader_V001<>(shapes);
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
        if (element.link() != null) {
            return buildLink(element.link());
        }
        if (element.lineElement() != null) {
            return buildLine(element.lineElement());
        }
        return buildGroup(element.group());
    }

    private LinkModel_V001 buildLink(LinkContext ctx) throws SketchDiagramParseException {
        return links.readLink(new LinkSyntax_V001(idText(ctx.linkId), change(ctx.changeMark()),
            ctx.placeSpec().NUMBER(0).getSymbol(), ctx.placeSpec().NUMBER(1).getSymbol(),
            ctx.STEREOTYPE() == null ? null : ctx.STEREOTYPE().getSymbol(), ctx.linkUrl, ctx.linkName));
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
        ShapeSyntax_V001 syntax = shapeSyntax(ctx.shapeHead(), ctx.textLook(), ctx.styleSpec(), ctx.outlineSpec(),
            ctx.shapeText());
        if (ctx.radiusSpec() != null) {
            syntax.radius = ctx.radiusSpec().NUMBER().getSymbol();
        }
        return shapes.readBox(syntax);
    }

    private EllipseModel_V001 buildEllipse(EllipseContext ctx) throws SketchDiagramParseException {
        return shapes.readEllipse(shapeSyntax(ctx.shapeHead(), ctx.textLook(), ctx.styleSpec(), ctx.outlineSpec(),
            ctx.shapeText()));
    }

    private TextFieldModel_V001 buildTextField(TextFieldContext ctx) throws SketchDiagramParseException {
        return shapes.readTextField(shapeSyntax(ctx.shapeHead(), ctx.textLook(), ctx.styleSpec(), null,
            ctx.shapeText()));
    }

    /** Finds what boxes, ellipses and text fields have in common in the parse tree. */
    private ShapeSyntax_V001 shapeSyntax(ShapeHeadContext head, TextLookContext look, StyleSpecContext style,
                                         OutlineSpecContext outline, ShapeTextContext shapeText)
            throws SketchDiagramParseException {
        ShapeSyntax_V001 syntax = new ShapeSyntax_V001();
        syntax.id = id(head.ELEMENT_ID());
        syntax.change = change(head.changeMark());
        syntax.x = head.placeSpec().NUMBER(0).getSymbol();
        syntax.y = head.placeSpec().NUMBER(1).getSymbol();
        ExtentSpecContext extent = head.extentSpec();
        if (extent.sizeSpec() != null) {
            syntax.width = extent.sizeSpec().NUMBER(0).getSymbol();
            syntax.height = extent.sizeSpec().NUMBER(1).getSymbol();
        }
        else {
            syntax.width = extent.widthSpec().NUMBER().getSymbol();
        }
        if (look.alignSpec() != null) {
            syntax.alignHorizontal = look.alignSpec().horizontal.getText();
            syntax.alignVertical = look.alignSpec().vertical.getText();
        }
        syntax.isBold = look.BOLD() != null;
        syntax.isItalic = look.ITALIC() != null;
        syntax.styleSpec = style;
        if (outline != null) {
            syntax.outline.addAll(outlineEntries(outline));
        }
        if (shapeText != null) {
            syntax.text = unquote(shapeText.QUOTED_STRING().getText());
            syntax.textChange = textChange(shapeText.textChange());
        }
        return syntax;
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
        model.outline = shapes.outline(outlineEntries(ctx.outlineSpec()));
        return model;
    }

    private List<OutlineEntrySyntax_V001> outlineEntries(OutlineSpecContext spec) {
        List<OutlineEntrySyntax_V001> entries = new ArrayList<>();
        if (spec != null) {
            for (OutlineEntryContext entry : spec.outlineEntry()) {
                entries.add(new OutlineEntrySyntax_V001(entry.getStart(),
                    entry.NUMBER() == null ? null : entry.NUMBER().getSymbol()));
            }
        }
        return entries;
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
        return shapes.number(number.getSymbol());
    }

    private int opacity(Token number) throws SketchDiagramParseException {
        int value = atLeast(number, 1, "The opacity");
        if (value > IconModel_V001.FULL_OPACITY) {
            throw mistake(number, "The opacity is at most " + IconModel_V001.FULL_OPACITY + " percent.");
        }
        return value;
    }

    private int atLeast(Token number, int minimum, String what) throws SketchDiagramParseException {
        return shapes.atLeast(number, minimum, what);
    }

    private SketchDiagramParseException mistake(Token token, String message) {
        return shapes.problem(token, message);
    }

    private ChangeModel_V001 change(ChangeMarkContext changeMark) throws SketchDiagramParseException {
        if (changeMark == null) {
            return null;
        }
        String typeWord = changeMark.changeType.getText();
        ChangeType_V001 type = ChangeType_V001.fromKeyword(typeWord);
        if (type == null) {
            throw mistake(changeMark.changeType.getStart(), ChangeType_V001.unknownWordMessage(typeWord));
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
