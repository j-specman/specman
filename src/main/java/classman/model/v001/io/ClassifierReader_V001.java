package classman.model.v001.io;

import classman.classdiagram.model.v001.AttributeModel_V001;
import classman.classdiagram.model.v001.ClassKind_V001;
import classman.classdiagram.model.v001.InfoModel_V001;
import classman.classdiagram.model.v001.MethodModel_V001;
import classman.classdiagram.model.v001.Visibility_V001;
import classman.common.model.v001.StyleProperty_V001;
import classman.common.model.v001.TaggedValueModel_V001;
import classman.common.model.v001.io.StyleSpecReader_V001;
import classman.model.v001.ClassifierModel_V001;
import classman.model.v001.ClassmanModel_V001Lexer;
import classman.model.v001.ClassmanModel_V001Parser.AttributeContext;
import classman.model.v001.ClassmanModel_V001Parser.ClassBodyContext;
import classman.model.v001.ClassmanModel_V001Parser.ClassDeclContext;
import classman.model.v001.ClassmanModel_V001Parser.ClassHeadContext;
import classman.model.v001.ClassmanModel_V001Parser.InfoContext;
import classman.model.v001.ClassmanModel_V001Parser.InfosContext;
import classman.model.v001.ClassmanModel_V001Parser.MemberContext;
import classman.model.v001.ClassmanModel_V001Parser.MethodContext;
import classman.model.v001.ClassmanModel_V001Parser.ParameterContext;
import classman.model.v001.ClassmanModel_V001Parser.ParametersContext;
import classman.model.v001.ClassmanModel_V001Parser.TaggedValueContext;
import classman.model.v001.ClassmanModel_V001Parser.VisibilityContext;
import classman.model.v001.ClassmanModel_V001Parser.WordOrStringContext;
import classman.model.v001.ClassmanModel_V001Parser.ChangeMarkContext;
import classman.model.v001.ClassmanModel_V001Parser.TextChangeContext;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.misc.Interval;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.ArrayList;
import java.util.List;

import static classman.common.model.v001.io.SourceText_V001.unquote;
import static classman.model.v001.io.ModelTexts_V001.change;
import static classman.model.v001.io.ModelTexts_V001.id;
import static classman.model.v001.io.ModelTexts_V001.problem;
import static classman.model.v001.io.ModelTexts_V001.text;
import static classman.model.v001.io.ModelTexts_V001.textChange;

/** Reads a class, interface or enum of the model file with its attributes and methods. The rules of its head and body
 * are spelled as in the class diagram, whose parser reads them the same way. */
class ClassifierReader_V001 {
    private final StyleSpecReader_V001<ClassmanModelParseException> styleReader =
        new StyleSpecReader_V001<>("class", StyleProperty_V001.ALL, ClassmanModelParseException::new);

    ClassifierModel_V001 read(ClassDeclContext declaration) throws ClassmanModelParseException {
        ClassKind_V001 kind = kindOf(declaration);
        ClassHeadContext head = declaration.classHead();
        ClassifierModel_V001 model = new ClassifierModel_V001(text(head.name()), kind);
        model.id = id(head.classId);
        model.nameChange = textChange(head.nameChange);
        model.change = change(head.classMark);
        model.parentId = head.parentRef == null ? null : head.parentRef.HEX_ID().getText();
        model.style = styleReader.read(head.styleSpec());
        readStereotype(model, head);
        if (head.taggedValues() != null) {
            for (TaggedValueContext tag : head.taggedValues().taggedValue()) {
                model.taggedValues.add(taggedValue(tag));
            }
        }
        if (declaration.classBody() != null) {
            readBody(model, declaration.classBody());
        }
        return model;
    }

    private ClassKind_V001 kindOf(ClassDeclContext declaration) {
        if (declaration.INTERFACE() != null) {
            return ClassKind_V001.INTERFACE;
        }
        return declaration.ENUM() != null ? ClassKind_V001.ENUM : ClassKind_V001.CLASS;
    }

    private void readStereotype(ClassifierModel_V001 model, ClassHeadContext head) throws ClassmanModelParseException {
        TerminalNode stereotype = head.STEREOTYPE();
        if (stereotype == null) {
            return;
        }
        String token = stereotype.getText();
        model.stereotype = token.substring(2, token.length() - 2).trim();
        model.stereotypeId = id(head.stereotypeId);
        model.stereotypeChange = textChange(head.stereotypeChange);
        model.stereotypeElementChange = change(head.stereotypeMark);
    }

    private TaggedValueModel_V001 taggedValue(TaggedValueContext tag) throws ClassmanModelParseException {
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

    // ---- attributes and methods ----

    private void readBody(ClassifierModel_V001 model, ClassBodyContext body) throws ClassmanModelParseException {
        checkOneMemberPerLine(body);
        for (MemberContext member : body.member()) {
            if (member.method() != null) {
                model.methods.add(method(member.method()));
            }
            else {
                checkAttributeAllowed(model.kind, member.attribute());
                model.attributes.add(attribute(member.attribute()));
            }
        }
    }

    /** An enum value has no type, and an interface has no attributes. */
    private void checkAttributeAllowed(ClassKind_V001 kind, AttributeContext attribute)
            throws ClassmanModelParseException {
        if (!kind.hasAttributes()) {
            throw problem(attribute.getStart(), "An interface has no attributes.");
        }
        if (!kind.hasTypedAttributes() && attribute.COLON() != null) {
            throw problem(attribute.getStart(), "The value of an enum has no type.");
        }
    }

    /** Names and types with spaces must be in double quotes, else one member would silently become several. */
    private void checkOneMemberPerLine(ClassBodyContext body) throws ClassmanModelParseException {
        List<MemberContext> members = body.member();
        for (int i = 1; i < members.size(); i++) {
            Token previousEnd = members.get(i - 1).getStop();
            Token start = members.get(i).getStart();
            if (start.getLine() == previousEnd.getLine()) {
                throw problem(start, "Two attributes or methods start in one line. Names and types with spaces need"
                    + " double quotes, for example \"In Baum anzeigen\".");
            }
        }
    }

    private AttributeModel_V001 attribute(AttributeContext attribute) throws ClassmanModelParseException {
        if (attribute.ELLIPSIS() != null) {
            return AttributeModel_V001.hiddenAttributesMarker();
        }
        List<WordOrStringContext> nameAndType = attribute.wordOrString();
        String type = attribute.COLON() == null ? null : text(nameAndType.get(1));
        AttributeModel_V001 model = new AttributeModel_V001(visibility(attribute.visibility()),
            text(nameAndType.get(0)), type, infos(attribute.infos()));
        model.id = id(attribute.ELEMENT_ID());
        model.visibilityChange = textChange(attribute.visibilityChange);
        model.nameChange = textChange(attribute.nameChange);
        model.typeChange = textChange(attribute.typeChange);
        model.change = change(attribute.changeMark());
        model.hidden = attribute.HIDDEN_MARK() != null;
        return model;
    }

    private MethodModel_V001 method(MethodContext method) throws ClassmanModelParseException {
        String returnType = method.COLON() == null ? null : text(method.wordOrString());
        String name = method.methodName().plainWord() != null ? method.methodName().plainWord().getText()
            : unquote(method.methodName().QUOTED_STRING().getText());
        MethodModel_V001 model = new MethodModel_V001(visibility(method.visibility()), name,
            parameters(method.parameters()), returnType, infos(method.infos()));
        model.id = id(method.ELEMENT_ID());
        model.visibilityChange = textChange(method.visibilityChange);
        model.nameChange = textChange(method.nameChange);
        model.typeChange = textChange(method.typeChange);
        model.change = change(method.changeMark());
        model.hidden = method.HIDDEN_MARK() != null;
        return model;
    }

    private Visibility_V001 visibility(VisibilityContext visibility) {
        return visibility == null ? null : Visibility_V001.fromSign(visibility.getText().charAt(0));
    }

    private List<InfoModel_V001> infos(InfosContext infos) throws ClassmanModelParseException {
        List<InfoModel_V001> result = new ArrayList<>();
        if (infos != null) {
            for (InfoContext info : infos.info()) {
                result.add(listEntry(info.infoText(), info.changeMark(), info.textChange()));
            }
        }
        return result;
    }

    private List<InfoModel_V001> parameters(ParametersContext parameters) throws ClassmanModelParseException {
        List<InfoModel_V001> result = new ArrayList<>();
        for (ParameterContext parameter : parameters.parameter()) {
            result.add(listEntry(parameter.parameterText(), parameter.changeMark(), parameter.textChange()));
        }
        return result;
    }

    private InfoModel_V001 listEntry(ParserRuleContext text, ChangeMarkContext changeMark,
                                     TextChangeContext textChange) throws ClassmanModelParseException {
        InfoModel_V001 model = new InfoModel_V001(entryText(text));
        model.change = change(changeMark);
        model.textChange = textChange(textChange);
        return model;
    }

    /** The text of an info or parameter as written, except that a single quoted string loses its quotes. */
    private String entryText(ParserRuleContext entry) {
        if (entry.getChildCount() == 1 && entry.getStart().getType() == ClassmanModel_V001Lexer.QUOTED_STRING) {
            return unquote(entry.getText());
        }
        return entry.getStart().getInputStream().getText(
            Interval.of(entry.getStart().getStartIndex(), entry.getStop().getStopIndex()));
    }
}
