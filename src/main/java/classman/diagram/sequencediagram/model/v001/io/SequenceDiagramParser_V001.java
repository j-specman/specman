package classman.diagram.sequencediagram.model.v001.io;

import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.SettingsSpecContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.SettingEntryContext;
import classman.diagram.common.model.v001.io.SettingEntry_V001;
import classman.diagram.common.model.v001.io.OutlineEntrySyntax_V001;
import classman.diagram.common.model.v001.io.ShapeReader_V001;
import classman.diagram.common.model.v001.io.ShapeSyntax_V001;
import classman.diagram.common.model.v001.io.LinkReader_V001;
import classman.diagram.common.model.v001.io.LinkSyntax_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.io.DiagramSettingsReader_V001;
import classman.diagram.common.model.v001.DiagramSettingsModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;
import classman.diagram.common.model.v001.TextPlaceModel_V001;
import classman.model.v001.shared.io.StyleSpecReader_V001;
import classman.model.v001.shared.io.SyntaxErrorCollector;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.model.v001.AnchorModel_V001;
import classman.model.v001.shared.StereotypeReference_V001;
import classman.diagram.common.model.v001.Side_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.GuardPlaceModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineKind_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Lexer;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.ActivationContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.AnchorContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.AnchorLineContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.AttachAnchorContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.AttachRouteContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.BackupTextContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.BoxContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.LinkContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.ChangeMarkContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.DestroyContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.DiagramNameContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.ElementContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.EventContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.ExtentSpecContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.OutlineEntryContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.ShapeHeadContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.TextLookContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.CombinedFragmentContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.LifelineContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.LinePointContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.MessageContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.MessageEndsContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.NameContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.NoteContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.NotePositionContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.OperandContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.PositionContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.SequenceDiagramContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.TaggedValueContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.TextChangeContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.WaypointContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.WordOrStringContext;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Parser.YSpecContext;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.List;
import java.util.ArrayList;
import java.util.Locale;

import static classman.model.v001.shared.io.SourceText_V001.idText;
import static classman.model.v001.shared.io.SourceText_V001.unquote;

/** Reads the text of a sequence diagram, see SequenceDiagram_V001.g4, into the model. */
public class SequenceDiagramParser_V001 {
    private final DiagramSettingsReader_V001<SequenceDiagramParseException> settingsReader =
        new DiagramSettingsReader_V001<>(SequenceDiagramParseException::new);
    private final ShapeReader_V001<SequenceDiagramParseException> shapes =
        new ShapeReader_V001<>(SequenceDiagramParseException::new);
    private final LinkReader_V001<SequenceDiagramParseException> links = new LinkReader_V001<>(shapes);
    private final StyleSpecReader_V001<SequenceDiagramParseException> noteStyleReader =
        new StyleSpecReader_V001<>("note", StyleProperty_V001.ALL, SequenceDiagramParseException::new);
    private final StyleSpecReader_V001<SequenceDiagramParseException> lifelineStyleReader =
        new StyleSpecReader_V001<>("lifeline", StyleProperty_V001.ALL, SequenceDiagramParseException::new);
    private final StyleSpecReader_V001<SequenceDiagramParseException> fragmentStyleReader =
        new StyleSpecReader_V001<>("fragment", StyleProperty_V001.ALL, SequenceDiagramParseException::new);

    /** @throws SequenceDiagramParseException if the content has a syntax error. */
    public SequenceDiagramModel_V001 parse(String content) throws SequenceDiagramParseException {
        SyntaxErrorCollector errors = new SyntaxErrorCollector();
        SequenceDiagram_V001Lexer lexer = new SequenceDiagram_V001Lexer(CharStreams.fromString(content));
        lexer.removeErrorListeners();
        lexer.addErrorListener(errors);
        SequenceDiagram_V001Parser parser = new SequenceDiagram_V001Parser(new CommonTokenStream(lexer));
        parser.removeErrorListeners();
        parser.addErrorListener(errors);
        SequenceDiagramContext tree = parser.sequenceDiagram();
        if (errors.hasError()) {
            throw new SequenceDiagramParseException(errors.firstError());
        }
        return buildDiagram(tree);
    }

    private SequenceDiagramModel_V001 buildDiagram(SequenceDiagramContext tree) throws SequenceDiagramParseException {
        DiagramNameContext name = tree.diagramName();
        SequenceDiagramModel_V001 model = new SequenceDiagramModel_V001(name == null ? null : text(name));
        model.nameChange = textChange(tree.nameChange);
        model.id = idText(tree.diagramId);
        model.settings = settings(tree.settingsSpec());
        for (ElementContext element : tree.element()) {
            model.elements.add(buildElement(element));
        }
        return model;
    }

    private DiagramSettingsModel_V001 settings(SettingsSpecContext spec) throws SequenceDiagramParseException {
        List<SettingEntry_V001> entries = new ArrayList<>();
        if (spec != null) {
            for (SettingEntryContext entry : spec.settingEntry()) {
                entries.add(new SettingEntry_V001(entry.getStart(), entry.NUMBER().getSymbol()));
            }
        }
        return settingsReader.read(entries);
    }

    private AbstractElementModel_V001 buildElement(ElementContext element)
            throws SequenceDiagramParseException {
        if (element.lifeline() != null) {
            return buildLifeline(element.lifeline());
        }
        if (element.note() != null) {
            return buildNote(element.note());
        }
        if (element.anchorLine() != null) {
            return buildAnchorLine(element.anchorLine());
        }
        if (element.activation() != null) {
            return buildActivation(element.activation());
        }
        if (element.box() != null) {
            return buildBox(element.box());
        }
        if (element.link() != null) {
            return buildLink(element.link());
        }
        return buildEvent(element.event());
    }

    // ---- links ----

    private LinkModel_V001 buildLink(LinkContext ctx) throws SequenceDiagramParseException {
        return links.readLink(new LinkSyntax_V001(idText(ctx.linkId), change(ctx.changeMark()),
            ctx.placeSpec().NUMBER(0).getSymbol(), ctx.placeSpec().NUMBER(1).getSymbol(),
            ctx.STEREOTYPE() == null ? null : ctx.STEREOTYPE().getSymbol(), ctx.linkUrl, ctx.linkName));
    }

    // ---- boxes ----

    private BoxModel_V001 buildBox(BoxContext ctx) throws SequenceDiagramParseException {
        ShapeSyntax_V001 syntax = shapeSyntax(ctx);
        if (ctx.radiusSpec() != null) {
            syntax.radius = ctx.radiusSpec().NUMBER().getSymbol();
        }
        return shapes.readBox(syntax);
    }

    /** Finds the parts of a box in the parse tree, as the sketch and the class diagram do. */
    private ShapeSyntax_V001 shapeSyntax(BoxContext ctx) throws SequenceDiagramParseException {
        ShapeHeadContext head = ctx.shapeHead();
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
        TextLookContext look = ctx.textLook();
        if (look.alignSpec() != null) {
            syntax.alignHorizontal = look.alignSpec().horizontal.getText();
            syntax.alignVertical = look.alignSpec().vertical.getText();
        }
        syntax.isBold = look.BOLD() != null;
        syntax.isItalic = look.ITALIC() != null;
        syntax.styleSpec = ctx.styleSpec();
        if (ctx.outlineSpec() != null) {
            for (OutlineEntryContext entry : ctx.outlineSpec().outlineEntry()) {
                syntax.outline.add(new OutlineEntrySyntax_V001(entry.getStart(),
                    entry.NUMBER() == null ? null : entry.NUMBER().getSymbol()));
            }
        }
        if (ctx.shapeText() != null) {
            syntax.text = unquote(ctx.shapeText().QUOTED_STRING().getText());
            syntax.textChange = textChange(ctx.shapeText().textChange());
        }
        return syntax;
    }

    private EventModel_V001 buildEvent(EventContext event) throws SequenceDiagramParseException {
        if (event.destroy() != null) {
            return buildDestroy(event.destroy());
        }
        if (event.combinedFragment() != null) {
            return buildFragment(event.combinedFragment());
        }
        return buildMessage(event.message());
    }

    private FragmentModel_V001 buildFragment(CombinedFragmentContext ctx) throws SequenceDiagramParseException {
        FragmentOperator_V001 operator = FragmentOperator_V001.fromKeyword(ctx.operator.getText());
        if (operator == null) {
            throw mistake(ctx.operator, "Unknown fragment operator " + ctx.operator.getText() + ", expected "
                + FragmentOperator_V001.keywords() + ".");
        }
        FragmentModel_V001 model = new FragmentModel_V001(operator);
        model.id = idText(ctx.fragmentId);
        model.change = change(ctx.fragmentMark);
        model.y = y(ctx.ySpec());
        model.style = fragmentStyleReader.read(ctx.styleSpec());
        model.stereotype = stereotype(ctx.STEREOTYPE());
        model.stereotypeChange = textChange(ctx.stereotypeChange);
        model.stereotypeId = idText(ctx.stereotypeId);
        model.stereotypeElementChange = change(ctx.stereotypeMark);
        model.text = ctx.fragmentText == null ? null : unquote(ctx.fragmentText.getText());
        if (ctx.coversSpec() != null) {
            for (TerminalNode lifeline : ctx.coversSpec().HEX_ID()) {
                model.coveredLifelineIds.add(lifeline.getText());
            }
        }
        if (ctx.leftSpec() != null) {
            model.leftReach = reach(ctx.leftSpec().NUMBER().getSymbol(), "left");
        }
        if (ctx.rightSpec() != null) {
            model.rightReach = reach(ctx.rightSpec().NUMBER().getSymbol(), "right");
        }
        for (OperandContext operand : ctx.operand()) {
            model.operands.add(buildOperand(operand));
        }
        return model;
    }

    private OperandModel_V001 buildOperand(OperandContext ctx) throws SequenceDiagramParseException {
        OperandModel_V001 model = new OperandModel_V001();
        model.id = id(ctx.ELEMENT_ID());
        model.change = change(ctx.changeMark());
        if (ctx.heightSpec() != null) {
            model.height = Integer.valueOf(ctx.heightSpec().NUMBER().getText());
        }
        if (ctx.guard != null) {
            model.guard = unquote(ctx.guard.getText());
            model.guardChange = textChange(ctx.guardChange);
        }
        if (ctx.guardPlace() != null) {
            model.guardPlace = new GuardPlaceModel_V001(Integer.parseInt(ctx.guardPlace().NUMBER(0).getText()),
                Integer.parseInt(ctx.guardPlace().NUMBER(1).getText()));
        }
        for (EventContext event : ctx.event()) {
            model.events.add(buildEvent(event));
        }
        return model;
    }

    private Integer reach(Token number, String side) throws SequenceDiagramParseException {
        int reach = Integer.parseInt(number.getText());
        if (reach < 0) {
            throw mistake(number, "The distance " + side + "=" + reach + " of a fragment can't be negative: it says how far"
                + " the " + side + " side of the box stands " + side + " of the covered lifeline.");
        }
        return reach;
    }

    private SequenceDiagramParseException mistake(Token token, String message) {
        return new SequenceDiagramParseException("line " + token.getLine() + ":" + token.getCharPositionInLine() + " "
            + message);
    }

    private DestroyModel_V001 buildDestroy(DestroyContext ctx) throws SequenceDiagramParseException {
        DestroyModel_V001 model = new DestroyModel_V001(ctx.HEX_ID().getText());
        model.id = id(ctx.ELEMENT_ID());
        model.change = change(ctx.changeMark());
        model.y = y(ctx.ySpec());
        return model;
    }

    private ActivationModel_V001 buildActivation(ActivationContext ctx) throws SequenceDiagramParseException {
        ActivationModel_V001 model = new ActivationModel_V001(ctx.lifelineRef.getText(), ctx.fromRef.getText(),
            ctx.toRef != null ? ctx.toRef.getText() : null);
        model.id = id(ctx.ELEMENT_ID());
        model.change = change(ctx.changeMark());
        if (ctx.extendSpec() != null) {
            model.extension = Integer.parseInt(ctx.extendSpec().NUMBER().getText());
        }
        return model;
    }

    private LifelineModel_V001 buildLifeline(LifelineContext ctx) throws SequenceDiagramParseException {
        LifelineModel_V001 model = new LifelineModel_V001(text(ctx.name()));
        model.kind = ctx.kind.getType() == SequenceDiagram_V001Lexer.ACTOR
            ? LifelineKind_V001.ACTOR : LifelineKind_V001.LIFELINE;
        model.nameChange = textChange(ctx.nameChange);
        model.id = idText(ctx.lifelineId);
        model.change = change(ctx.lifelineMark);
        if (ctx.position() != null) {
            model.x = Integer.valueOf(ctx.position().NUMBER().getText());
        }
        if (ctx.widthSpec() != null) {
            model.width = Integer.valueOf(ctx.widthSpec().NUMBER().getText());
        }
        model.style = lifelineStyleReader.read(ctx.styleSpec());
        model.stereotype =stereotype(ctx.STEREOTYPE());
        model.stereotypeChange = textChange(ctx.stereotypeChange);
        model.stereotypeId = idText(ctx.stereotypeId);
        model.stereotypeElementChange = change(ctx.stereotypeMark);
        if (ctx.lifelineType() != null) {
            model.type = text(ctx.lifelineType().wordOrString());
            model.typeChange = textChange(ctx.lifelineType().typeChange);
            if (ctx.lifelineType().typeReference() != null) {
                model.typeId = idText(ctx.lifelineType().typeReference().ELEMENT_ID().getSymbol());
            }
        }
        if (ctx.taggedValues() != null) {
            for (TaggedValueContext tag : ctx.taggedValues().taggedValue()) {
                model.taggedValues.add(buildTaggedValue(tag));
            }
        }
        return model;
    }

    private TaggedValueModel_V001 buildTaggedValue(TaggedValueContext tag) throws SequenceDiagramParseException {
        TaggedValueModel_V001 model = new TaggedValueModel_V001(tag.word(0).getText(), taggedValueText(tag));
        model.keyChange = textChange(tag.keyChange);
        model.valueChange = textChange(tag.valueChange);
        model.change = change(tag.changeMark());
        return model;
    }

    private String taggedValueText(TaggedValueContext tag) {
        if (tag.word().size() == 2) {
            return tag.word(1).getText();
        }
        if (tag.NUMBER() != null) {
            return tag.NUMBER().getText();
        }
        return tag.QUOTED_STRING() != null ? unquote(tag.QUOTED_STRING().getText()) : null;
    }

    private MessageModel_V001 buildMessage(MessageContext ctx) throws SequenceDiagramParseException {
        MessageKind_V001 kind = messageKind(ctx.kind.getType());
        MessageEndsContext ends = ctx.messageEnds();
        MessageModel_V001 model = new MessageModel_V001(kind, ends.from == null ? null : ends.from.getText(),
            ends.to == null ? null : ends.to.getText());
        PositionContext dotPosition = ends.lostEnd() != null ? ends.lostEnd().position()
            : ends.foundEnd() != null ? ends.foundEnd().position() : null;
        if (dotPosition != null) {
            model.openEndX = Integer.valueOf(dotPosition.NUMBER().getText());
        }
        if (kind != MessageKind_V001.MESSAGE && kind != MessageKind_V001.ASYNC && (model.isLost() || model.isFound())) {
            throw new SequenceDiagramParseException("line " + ctx.kind.getLine() + ":" + ctx.kind.getCharPositionInLine()
                + " A " + kind.keyword + " can't be lost or found, only message and async can.");
        }
        if (model.isSelf() && !kind.canBeSelfMessage()) {
            throw new SequenceDiagramParseException("line " + ctx.kind.getLine() + ":" + ctx.kind.getCharPositionInLine()
                + " A " + kind.keyword + " can't start and end at the same lifeline, only message and async can.");
        }
        model.id = id(ctx.ELEMENT_ID());
        model.change = change(ctx.changeMark());
        model.y = y(ctx.ySpec());
        model.text = ctx.text == null ? null : unquote(ctx.text.getText());
        model.textChange = textChange(ctx.textChange());
        if (ctx.textPlace != null) {
            model.textPlace = new TextPlaceModel_V001(Integer.parseInt(ctx.textPlace.NUMBER(0).getText()),
                Integer.parseInt(ctx.textPlace.NUMBER(1).getText()), ctx.textPlace.PERCENT() != null);
        }
        if (ctx.leavesSpec() != null) {
            model.fromActivationId = idText(ctx.leavesSpec().ELEMENT_ID().getSymbol());
        }
        if (ctx.arrivesSpec() != null) {
            model.toActivationId = idText(ctx.arrivesSpec().ELEMENT_ID().getSymbol());
        }
        return model;
    }

    private MessageKind_V001 messageKind(int tokenType) {
        switch (tokenType) {
            case SequenceDiagram_V001Lexer.ASYNC:
                return MessageKind_V001.ASYNC;
            case SequenceDiagram_V001Lexer.RETURN:
                return MessageKind_V001.RETURN;
            case SequenceDiagram_V001Lexer.CREATE:
                return MessageKind_V001.CREATE;
            case SequenceDiagram_V001Lexer.DELETE:
                return MessageKind_V001.DELETE;
            default:
                return MessageKind_V001.MESSAGE;
        }
    }

    private SequenceNoteModel_V001 buildNote(NoteContext ctx) throws SequenceDiagramParseException {
        SequenceNoteModel_V001 model = new SequenceNoteModel_V001(unquote(ctx.QUOTED_STRING().getText()));
        model.id = id(ctx.ELEMENT_ID());
        model.change = change(ctx.changeMark());
        model.position = position(ctx.notePosition());
        model.style = noteStyleReader.read(ctx.styleSpec());
        if (ctx.widthSpec() != null) {
            model.width = Integer.valueOf(ctx.widthSpec().NUMBER().getText());
        }
        model.textChange = textChange(ctx.textChange());
        return model;
    }

    private AnchorLineModel_V001 buildAnchorLine(AnchorLineContext ctx) throws SequenceDiagramParseException {
        AnchorLineModel_V001 model = new AnchorLineModel_V001(ctx.noteRef.getText(), ctx.targetRef.getText());
        model.id = id(ctx.ELEMENT_ID());
        model.change = change(ctx.changeMark());
        if (ctx.attachRoute() != null) {
            buildRoute(model, ctx.attachRoute());
        }
        return model;
    }

    private void buildRoute(AnchorLineModel_V001 model, AttachRouteContext route) throws SequenceDiagramParseException {
        for (WaypointContext waypoint : route.waypoint()) {
            model.waypoints.add(position(waypoint.NUMBER(0), waypoint.NUMBER(1)));
        }
        for (AttachAnchorContext anchor : route.attachAnchor()) {
            AnchorModel_V001 built = anchor.anchor() != null ? buildAnchor(anchor.anchor())
                : buildLinePoint(anchor.linePoint());
            if (!built.isOnLine() && built.classId.equals(model.startId) && model.start == null) {
                model.start = built;
            }
            else if (built.classId.equals(model.targetId) && model.end == null) {
                model.end = built;
            }
            else {
                Token start = anchor.getStart();
                throw new SequenceDiagramParseException("line " + start.getLine() + ":" + start.getCharPositionInLine()
                    + " An anchor in the route of an anchor line must name the note it starts at (for the start of the"
                    + " line) or the element it leads to (for the end), and each of them only once.");
            }
        }
    }

    private AnchorModel_V001 buildAnchor(AnchorContext anchor) {
        Side_V001 side = Side_V001.valueOf(anchor.side().getText().toUpperCase(Locale.ROOT));
        int offset = Integer.parseInt(anchor.NUMBER().getText());
        return anchor.PERCENT() != null ? AnchorModel_V001.onSidePercent(anchor.HEX_ID().getText(), side, offset)
            : new AnchorModel_V001(anchor.HEX_ID().getText(), side, offset);
    }

    private AnchorModel_V001 buildLinePoint(LinePointContext linePoint) {
        return AnchorModel_V001.onLine(linePoint.HEX_ID().getText(), Integer.parseInt(linePoint.NUMBER().getText()));
    }

    // ---- small parts ----

    private PositionModel_V001 position(NotePositionContext position) {
        if (position == null) {
            return null;
        }
        return position(position.NUMBER(0), position.NUMBER(1));
    }

    private PositionModel_V001 position(TerminalNode x, TerminalNode y) {
        return new PositionModel_V001(Integer.parseInt(x.getText()), Integer.parseInt(y.getText()));
    }

    private String stereotype(TerminalNode stereotype) throws SequenceDiagramParseException {
        if (stereotype == null) {
            return null;
        }
        String problem = StereotypeReference_V001.problemWith(stereotype.getText());
        if (problem != null) {
            Token token = stereotype.getSymbol();
            throw new SequenceDiagramParseException("line " + token.getLine() + ":" + token.getCharPositionInLine()
                + " " + problem);
        }
        return StereotypeReference_V001.contentOf(stereotype.getText());
    }

    private ChangeModel_V001 change(ChangeMarkContext changeMark) throws SequenceDiagramParseException {
        if (changeMark == null) {
            return null;
        }
        String typeWord = changeMark.changeType.getText();
        ChangeType_V001 type = ChangeType_V001.fromKeyword(typeWord);
        if (type == null) {
            Token start = changeMark.changeType.getStart();
            throw new SequenceDiagramParseException("line " + start.getLine() + ":" + start.getCharPositionInLine()
                + " " + ChangeType_V001.unknownWordMessage(typeWord));
        }
        return new ChangeModel_V001(type, text(changeMark.changeSet));
    }

    private String id(TerminalNode elementId) {
        return elementId == null ? null : idText(elementId.getSymbol());
    }

    private Integer y(YSpecContext ySpec) {
        return ySpec == null ? null : Integer.valueOf(ySpec.NUMBER().getText());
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

    private String text(NameContext name) {
        return name.QUOTED_STRING() != null ? unquote(name.QUOTED_STRING().getText()) : name.getText();
    }

    private String text(DiagramNameContext name) {
        return name.QUOTED_STRING() != null ? unquote(name.QUOTED_STRING().getText()) : name.getText();
    }

    private String text(WordOrStringContext wordOrString) {
        return wordOrString.word() != null ? wordOrString.word().getText()
            : unquote(wordOrString.QUOTED_STRING().getText());
    }
}
