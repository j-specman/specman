package classman.model.v001.io;

import classman.model.v001.shared.io.StyleSpecReader_V001;
import classman.model.v001.shared.io.SyntaxErrorCollector;
import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.model.v001.AssocLinkModel_V001;
import classman.model.v001.ClassmanModel_V001;
import classman.model.v001.ClassmanModel_V001Lexer;
import classman.model.v001.ClassmanModel_V001Parser;
import classman.model.v001.ClassmanModel_V001Parser.AssocClassLinkContext;
import classman.model.v001.ClassmanModel_V001Parser.AppliesToSpecContext;
import classman.model.v001.ClassmanModel_V001Parser.ProfileElementContext;
import classman.model.v001.ClassmanModel_V001Parser.ProfilePackageDeclContext;
import classman.model.v001.ClassmanModel_V001Parser.ChangeMarkContext;
import classman.model.v001.ClassmanModel_V001Parser.DiagramNameContext;
import classman.model.v001.ClassmanModel_V001Parser.TextChangeContext;
import classman.model.v001.ClassmanModel_V001Parser.AssociationRelationContext;
import classman.model.v001.ClassmanModel_V001Parser.ClmContext;
import classman.model.v001.ClassmanModel_V001Parser.DependencyRelationContext;
import classman.model.v001.ClassmanModel_V001Parser.DiagramEnvelopeContext;
import classman.model.v001.ClassmanModel_V001Parser.ExtendsRelationContext;
import classman.model.v001.ClassmanModel_V001Parser.ImplementsRelationContext;
import classman.model.v001.ClassmanModel_V001Parser.ModelElementContext;
import classman.model.v001.ClassmanModel_V001Parser.MultiplicityContext;
import classman.model.v001.ClassmanModel_V001Parser.PackageDeclContext;
import classman.model.v001.ClassmanModel_V001Parser.RelationContext;
import classman.model.v001.ClassmanModel_V001Parser.SettingEntryContext;
import classman.model.v001.ClassmanModel_V001Parser.StereotypeDeclContext;
import classman.model.v001.ClassmanModel_V001Parser.TagKeyContext;
import classman.model.v001.DiagramEnvelopeModel_V001;
import classman.model.v001.PackageModel_V001;
import classman.model.v001.RelationModel_V001;
import classman.model.v001.ProfilePackageModel_V001;
import classman.model.v001.StereotypeModel_V001;
import classman.model.v001.ClassmanSettingsModel_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.Metaclass_V001;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.ParseTree;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static classman.model.v001.shared.io.SourceText_V001.unquote;
import static classman.model.v001.io.ModelTexts_V001.change;
import static classman.model.v001.io.ModelTexts_V001.id;
import static classman.model.v001.io.ModelTexts_V001.problem;
import static classman.model.v001.io.ModelTexts_V001.text;
import static classman.model.v001.io.ModelTexts_V001.textChange;

/** Reads the text of a .clm file, see ClassmanModel_V001.g4, into the model. The diagram sources stay text. */
public class ClassmanModelParser_V001 {
    private final ClassifierReader_V001 classifierReader = new ClassifierReader_V001();
    private final StyleSpecReader_V001<ClassmanModelParseException> stereotypeStyleReader =
        new StyleSpecReader_V001<>("stereotype", StyleProperty_V001.ALL, ClassmanModelParseException::new);

    /** @throws ClassmanModelParseException if the content has a syntax error, or something which the grammar can't say
     * is wrong: an unknown setting, an unknown change type, an attribute of an interface, a type of an enum value */
    public ClassmanModel_V001 parse(String content) throws ClassmanModelParseException {
        SyntaxErrorCollector errors = new SyntaxErrorCollector();
        ClassmanModel_V001Lexer lexer = new ClassmanModel_V001Lexer(CharStreams.fromString(content));
        lexer.removeErrorListeners();
        lexer.addErrorListener(errors);
        ClassmanModel_V001Parser parser = new ClassmanModel_V001Parser(new CommonTokenStream(lexer));
        parser.removeErrorListeners();
        parser.addErrorListener(errors);
        ClmContext tree = parser.clm();
        if (errors.hasError()) {
            throw new ClassmanModelParseException(errors.firstError());
        }
        return build(tree);
    }

    private ClassmanModel_V001 build(ClmContext tree) throws ClassmanModelParseException {
        ClassmanModel_V001 model = new ClassmanModel_V001();
        readSettings(model.settings, tree);
        for (ProfileElementContext element : tree.profileSection().profileElement()) {
            if (element.profilePackageDecl() != null) {
                model.profilePackages.add(profilePackage(element.profilePackageDecl()));
            }
            else {
                model.stereotypes.add(stereotype(element.stereotypeDecl()));
            }
        }
        for (ModelElementContext element : tree.modelSection().modelElement()) {
            model.elements.add(element(element));
        }
        for (DiagramEnvelopeContext diagram : tree.diagramsSection().diagramEnvelope()) {
            model.diagrams.add(diagram(diagram));
        }
        return model;
    }

    // ---- settings ----

    private void readSettings(ClassmanSettingsModel_V001 settings, ClmContext tree) throws ClassmanModelParseException {
        if (tree.settingsSpec() == null) {
            return;
        }
        Set<String> keys = new HashSet<>();
        for (SettingEntryContext entry : tree.settingsSpec().settingEntry()) {
            String key = entry.settingKey.getText();
            if (!keys.add(key)) {
                throw problem(entry.settingKey, "The setting " + key + " stands twice.");
            }
            readSetting(settings, entry, key);
        }
    }

    private void readSetting(ClassmanSettingsModel_V001 settings, SettingEntryContext entry, String key)
            throws ClassmanModelParseException {
        ParseTree valueNode = entry.getChild(2);
        String value = valueNode.getText();
        if (entry.QUOTED_STRING() != null) {
            value = unquote(value);
        }
        switch (key) {
            case "name" -> settings.name = value;
            case "changeSetName" -> settings.changeSetName = value;
            case "changeModeEnabled" -> settings.changeModeEnabled = booleanValue(entry, value);
            default -> throw problem(entry.settingKey, "Unknown setting " + key
                + ", expected name, changeModeEnabled or changeSetName.");
        }
    }

    private Boolean booleanValue(SettingEntryContext entry, String value) throws ClassmanModelParseException {
        if (!value.equals("true") && !value.equals("false")) {
            throw problem(entry.settingKey, "The setting " + entry.settingKey.getText() + " is true or false.");
        }
        return Boolean.valueOf(value);
    }

    // ---- profile ----

    private Metaclass_V001 metaclass(AppliesToSpecContext ctx) throws ClassmanModelParseException {
        Metaclass_V001 metaclass = Metaclass_V001.ofUmlName(ctx.NAME().getText());
        if (metaclass == null) {
            String known = Arrays.stream(Metaclass_V001.values()).map(each -> each.umlName).collect(Collectors.joining(", "));
            throw problem(ctx.NAME().getSymbol(), "Unknown metaclass " + ctx.NAME().getText() + ", it is one of " + known + ".");
        }
        return metaclass;
    }

    private ProfilePackageModel_V001 profilePackage(ProfilePackageDeclContext ctx) {
        ProfilePackageModel_V001 model = new ProfilePackageModel_V001(text(ctx.name()), id(ctx.ELEMENT_ID()));
        model.parentId = ctx.parentRef == null ? null : ctx.parentRef.HEX_ID().getText();
        return model;
    }

    private StereotypeModel_V001 stereotype(StereotypeDeclContext ctx) throws ClassmanModelParseException {
        StereotypeModel_V001 model = new StereotypeModel_V001(text(ctx.name()), id(ctx.ELEMENT_ID()));
        model.parentId = ctx.parentRef == null ? null : ctx.parentRef.HEX_ID().getText();
        if (ctx.appliesToSpec() != null) {
            model.appliesTo = metaclass(ctx.appliesToSpec());
        }
        if (ctx.labelSpec() != null) {
            model.label = unquote(ctx.labelSpec().QUOTED_STRING().getText());
        }
        if (ctx.iconSpec() != null) {
            String token = ctx.iconSpec().BACKTICK_TEXT().getText();
            model.iconSvg = token.substring(1, token.length() - 1);
        }
        model.style = stereotypeStyleReader.read(ctx.styleSpec());
        if (ctx.tagKeys() != null) {
            for (TagKeyContext key : ctx.tagKeys().tagKey()) {
                model.tagKeys.add(key.getText());
            }
        }
        return model;
    }

    // ---- model ----

    private AbstractElementModel_V001 element(ModelElementContext element) throws ClassmanModelParseException {
        if (element.packageDecl() != null) {
            return packageModel(element.packageDecl());
        }
        if (element.classDecl() != null) {
            return classifierReader.read(element.classDecl());
        }
        if (element.relation() != null) {
            return relation(element.relation());
        }
        return assocLink(element.assocClassLink());
    }

    private PackageModel_V001 packageModel(PackageDeclContext ctx) throws ClassmanModelParseException {
        PackageModel_V001 model = new PackageModel_V001(text(ctx.name()));
        model.id = id(ctx.packageId);
        model.nameChange = textChange(ctx.nameChange);
        model.change = change(ctx.packageMark);
        model.parentId = ctx.parentRef == null ? null : ctx.parentRef.HEX_ID().getText();
        model.isCollapsed = ctx.COLLAPSED() != null;
        return model;
    }

    private AssocLinkModel_V001 assocLink(AssocClassLinkContext ctx) throws ClassmanModelParseException {
        AssocLinkModel_V001 model = new AssocLinkModel_V001(ctx.classRef.getText(), ctx.relationRef.getText());
        model.id = id(ctx.linkId);
        model.change = change(ctx.changeMark());
        return model;
    }

    // ---- relations ----

    private RelationModel_V001 relation(RelationContext relation) throws ClassmanModelParseException {
        if (relation.associationRelation() != null) {
            return association(relation.associationRelation());
        }
        if (relation.extendsRelation() != null) {
            ExtendsRelationContext ctx = relation.extendsRelation();
            return plainRelation(RelationType_V001.EXTENDS, ctx.relationId, ctx.from, ctx.to, ctx.label, ctx.labelChange,
                ctx.changeMark());
        }
        if (relation.implementsRelation() != null) {
            ImplementsRelationContext ctx = relation.implementsRelation();
            return plainRelation(RelationType_V001.IMPLEMENTS, ctx.relationId, ctx.from, ctx.to, ctx.label,
                ctx.labelChange, ctx.changeMark());
        }
        DependencyRelationContext ctx = relation.dependencyRelation();
        return plainRelation(RelationType_V001.DEPENDENCY, ctx.relationId, ctx.from, ctx.to, ctx.label, ctx.labelChange,
            ctx.changeMark());
    }

    private RelationModel_V001 plainRelation(RelationType_V001 type, Token relationId, Token from, Token to, Token label,
                                             TextChangeContext labelChange,
                                             ChangeMarkContext changeMark)
            throws ClassmanModelParseException {
        RelationModel_V001 model = new RelationModel_V001(type, from.getText(), to.getText());
        fillCommon(model, relationId, label, labelChange, changeMark);
        return model;
    }

    private RelationModel_V001 association(AssociationRelationContext ctx) throws ClassmanModelParseException {
        RelationType_V001 type = RelationType_V001.valueOf(ctx.type.getText().toUpperCase(Locale.ROOT));
        RelationModel_V001 model = new RelationModel_V001(type, ctx.from.getText(), ctx.to.getText());
        model.fromMultiplicity = multiplicity(ctx.fromMultiplicity);
        model.toMultiplicity = multiplicity(ctx.toMultiplicity);
        model.fromMultiplicityChange = textChange(ctx.fromMultiplicityChange);
        model.toMultiplicityChange = textChange(ctx.toMultiplicityChange);
        model.fromArrow = ctx.BACK_ARROW() != null || ctx.BOTH_ARROW() != null;
        model.toArrow = ctx.ARROW() != null || ctx.BOTH_ARROW() != null;
        if (model.fromArrow && type != RelationType_V001.ASSOCIATION) {
            Token token = ctx.BACK_ARROW() != null ? ctx.BACK_ARROW().getSymbol() : ctx.BOTH_ARROW().getSymbol();
            throw problem(token, "The source of an " + type.name().toLowerCase(Locale.ROOT)
                + " has the diamond and no arrowhead.");
        }
        fillCommon(model, ctx.relationId, ctx.label, ctx.labelChange, ctx.changeMark());
        return model;
    }

    private void fillCommon(RelationModel_V001 model, Token relationId, Token label,
                            TextChangeContext labelChange,
                            ChangeMarkContext changeMark) throws ClassmanModelParseException {
        model.id = id(relationId);
        model.change = change(changeMark);
        model.label = label == null ? null : unquote(label.getText());
        model.labelChange = textChange(labelChange);
    }

    private String multiplicity(MultiplicityContext multiplicity) {
        if (multiplicity == null) {
            return null;
        }
        return multiplicity.QUOTED_STRING() != null ? unquote(multiplicity.QUOTED_STRING().getText()) : multiplicity.getText();
    }

    // ---- diagrams ----

    private DiagramEnvelopeModel_V001 diagram(DiagramEnvelopeContext ctx) throws ClassmanModelParseException {
        String name = ctx.diagramName() == null ? null : diagramName(ctx.diagramName());
        DiagramEnvelopeModel_V001 model =
            new DiagramEnvelopeModel_V001(ctx.kind.getText(), name, sourceOf(ctx.BACKTICK_TEXT().getText()));
        model.id = id(ctx.diagramId);
        model.change = change(ctx.diagramMark);
        model.nameChange = textChange(ctx.nameChange);
        model.parentId = ctx.parentRef == null ? null : ctx.parentRef.HEX_ID().getText();
        return model;
    }

    private String diagramName(DiagramNameContext name) {
        return name.QUOTED_STRING() != null ? unquote(name.QUOTED_STRING().getText()) : name.getText();
    }

    /** The text between the backticks, without the line break after the first one. */
    private String sourceOf(String token) {
        String content = token.substring(1, token.length() - 1);
        if (content.startsWith("\r\n")) {
            return content.substring(2);
        }
        return content.startsWith("\n") ? content.substring(1) : content;
    }
}
