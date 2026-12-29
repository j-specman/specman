package classman.model.v001.io;

import classman.model.v001.shared.io.ClassMemberWriter_V001;
import classman.model.v001.shared.AttributeModel_V001;
import classman.model.v001.shared.MethodModel_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.Multiplicity_V001;
import classman.model.v001.shared.TextChangeModel_V001;
import classman.model.v001.AbstractNodeModel_V001;
import classman.model.v001.AssocLinkModel_V001;
import classman.model.v001.ClassifierModel_V001;
import classman.model.v001.ClassmanModel_V001;
import classman.model.v001.ClassmanModel_V001Lexer;
import classman.model.v001.ClassmanSettingsModel_V001;
import classman.model.v001.DiagramEnvelopeModel_V001;
import classman.model.v001.PackageModel_V001;
import classman.model.v001.RelationModel_V001;
import classman.model.v001.ProfilePackageModel_V001;
import classman.model.v001.StereotypeModel_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static classman.model.v001.shared.io.SourceText_V001.appendChange;
import static classman.model.v001.shared.io.SourceText_V001.appendId;
import static classman.model.v001.shared.io.SourceText_V001.appendStereotype;
import static classman.model.v001.shared.io.SourceText_V001.appendStyle;
import static classman.model.v001.shared.io.SourceText_V001.appendTaggedValues;
import static classman.model.v001.shared.io.SourceText_V001.appendTextChange;
import static classman.model.v001.shared.io.SourceText_V001.quoted;
import static classman.model.v001.shared.io.SourceText_V001.word;

/** Writes a .clm model as text in the canonical form: reading it again gives the same model. The markers and the heads of
 * the diagrams stand in column 0, which the agents rely on when they cut out a part of the file with grep and sed. */
public class ClassmanModelSerializer_V001 {
    private static final String ENVELOPE =
        "// {\"classmanVersion\":\"0.1\",\"modelType\":\"ClassmanModel_V001\"}";
    /** What stands for a backtick in the SVG of an icon, which a backtick would end. It is a character reference, so the SVG stays valid. */
    private static final String BACKTICK_ESCAPE = "&#96;";
    private static final String PROFILE_MARK = "=== PROFILE ===";
    private static final String MODEL_MARK = "=== MODEL ===";
    private static final String DIAGRAMS_MARK = "=== DIAGRAMS ===";
    private static final String APPENDIX_MARK = "=== APPENDIX ===";

    private final ClassMemberWriter_V001 members = new ClassMemberWriter_V001(ClassmanModel_V001Lexer::new);

    public String serialize(ClassmanModel_V001 model) {
        StringBuilder out = new StringBuilder(ENVELOPE).append('\n');
        appendSettings(out, model.settings);
        out.append(PROFILE_MARK).append('\n');
        for (ProfilePackageModel_V001 profilePackage : model.profilePackages) {
            appendProfilePackageDecl(out, profilePackage);
        }
        for (StereotypeModel_V001 stereotype : model.stereotypes) {
            appendStereotypeDecl(out, stereotype);
        }
        out.append(MODEL_MARK).append('\n');
        for (AbstractElementModel_V001 element : model.elements) {
            appendElement(out, element);
        }
        out.append(DIAGRAMS_MARK).append('\n');
        for (DiagramEnvelopeModel_V001 diagram : model.diagrams) {
            appendDiagram(out, diagram);
        }
        return out.append(APPENDIX_MARK).append('\n').toString();
    }

    private void appendSettings(StringBuilder out, ClassmanSettingsModel_V001 settings) {
        if (settings.isEmpty()) {
            return;
        }
        out.append("settings {\n");
        if (settings.name != null) {
            out.append("name=").append(quoted(settings.name)).append('\n');
        }
        if (settings.changeModeEnabled != null) {
            out.append("changeModeEnabled=").append(settings.changeModeEnabled).append('\n');
        }
        if (settings.changeSetName != null) {
            out.append("changeSetName=").append(word(settings.changeSetName)).append('\n');
        }
        out.append("}\n");
    }

    private void appendProfilePackageDecl(StringBuilder out, ProfilePackageModel_V001 profilePackage) {
        out.append("package ").append(members.name(profilePackage.name));
        appendId(out, profilePackage.id);
        appendIn(out, profilePackage.parentId);
        out.append('\n');
    }

    private void appendIn(StringBuilder out, String parentId) {
        if (parentId != null) {
            out.append(" in ").append(parentId);
        }
    }

    private void appendStereotypeDecl(StringBuilder out, StereotypeModel_V001 stereotype) {
        out.append("stereotype ").append(members.name(stereotype.name));
        appendId(out, stereotype.id);
        appendIn(out, stereotype.parentId);
        out.append(" for ").append(stereotype.appliesTo.umlName);
        if (stereotype.label != null) {
            out.append(" label ").append(quoted(stereotype.label));
        }
        if (stereotype.iconSvg != null) {
            out.append(" icon `").append(stereotype.iconSvg.replace("`", BACKTICK_ESCAPE)).append('`');
        }
        appendStyle(out, stereotype.style);
        if (!stereotype.tagKeys.isEmpty()) {
            List<String> keys = new ArrayList<>();
            for (String key : stereotype.tagKeys) {
                keys.add(word(key));
            }
            out.append(" {").append(String.join(", ", keys)).append('}');
        }
        out.append('\n');
    }

    private void appendElement(StringBuilder out, AbstractElementModel_V001 element) {
        if (element instanceof PackageModel_V001 packageModel) {
            appendPackage(out, packageModel);
        }
        else if (element instanceof ClassifierModel_V001 classifier) {
            appendClassifier(out, classifier);
        }
        else if (element instanceof RelationModel_V001 relation) {
            appendRelation(out, relation);
        }
        else if (element instanceof AssocLinkModel_V001 link) {
            appendAssocLink(out, link);
        }
        else {
            throw new IllegalArgumentException("Unknown model element: " + element.getClass().getName());
        }
    }

    private void appendPackage(StringBuilder out, PackageModel_V001 packageModel) {
        out.append("package ").append(members.name(packageModel.name));
        appendTextChange(out, packageModel.nameChange);
        appendId(out, packageModel.id);
        appendChange(out, packageModel.change);
        appendParent(out, packageModel);
        if (packageModel.isCollapsed) {
            out.append(" collapsed");
        }
        out.append('\n');
    }

    private void appendParent(StringBuilder out, AbstractNodeModel_V001 node) {
        appendIn(out, node.parentId);
    }

    // ---- classes ----

    private void appendClassifier(StringBuilder out, ClassifierModel_V001 classifier) {
        out.append(classifier.kind.keyword).append(' ').append(members.name(classifier.name));
        appendTextChange(out, classifier.nameChange);
        appendId(out, classifier.id);
        appendChange(out, classifier.change);
        appendParent(out, classifier);
        appendStyle(out, classifier.style);
        appendStereotype(out, classifier.stereotype, classifier.stereotypeChange, classifier.stereotypeId,
            classifier.stereotypeElementChange);
        appendTaggedValues(out, classifier.taggedValues);
        if (!classifier.attributes.isEmpty() || !classifier.methods.isEmpty()) {
            out.append(" {\n");
            for (AttributeModel_V001 attribute : classifier.attributes) {
                out.append(members.attribute(attribute)).append('\n');
            }
            for (MethodModel_V001 method : classifier.methods) {
                out.append(members.method(method)).append('\n');
            }
            out.append('}');
        }
        out.append('\n');
    }

    // ---- relations ----

    private void appendRelation(StringBuilder out, RelationModel_V001 relation) {
        out.append(relation.type.name().toLowerCase(Locale.ROOT));
        appendId(out, relation.id);
        appendChange(out, relation.change);
        out.append(' ').append(relation.fromId);
        if (relation.type.isAssociationLike()) {
            appendMultiplicity(out, relation.fromMultiplicity, relation.fromMultiplicityChange);
            out.append(arrowToken(relation));
            appendMultiplicity(out, relation.toMultiplicity, relation.toMultiplicityChange);
        }
        else {
            out.append(" ->");
        }
        out.append(' ').append(relation.toId);
        if (relation.label != null || relation.labelChange != null) {
            out.append(' ').append(quoted(relation.label == null ? "" : relation.label));
            appendTextChange(out, relation.labelChange);
        }
        out.append('\n');
    }

    private static String arrowToken(RelationModel_V001 relation) {
        if (relation.fromArrow) {
            return relation.toArrow ? " <->" : " <-";
        }
        return relation.toArrow ? " ->" : " --";
    }

    private void appendMultiplicity(StringBuilder out, String multiplicity,
                                    TextChangeModel_V001 change) {
        if (multiplicity != null || change != null) {
            String text = multiplicity == null ? "" : multiplicity;
            out.append(' ').append(Multiplicity_V001.isBare(text) ? text : quoted(text));
            appendTextChange(out, change);
        }
    }

    private void appendAssocLink(StringBuilder out, AssocLinkModel_V001 link) {
        out.append("assocclass");
        appendId(out, link.id);
        appendChange(out, link.change);
        out.append(' ').append(link.classId).append(" -- ").append(link.relationId).append('\n');
    }

    // ---- diagrams ----

    private void appendDiagram(StringBuilder out, DiagramEnvelopeModel_V001 diagram) {
        out.append("diagram");
        appendId(out, diagram.id);
        appendChange(out, diagram.change);
        out.append(' ').append(diagram.kind);
        if (diagram.name != null) {
            out.append(' ').append(quoted(diagram.name));
        }
        appendTextChange(out, diagram.nameChange);
        appendParent(out, diagram);
        out.append(" `\n").append(diagram.source);
        if (!diagram.source.endsWith("\n")) {
            out.append('\n');
        }
        out.append("`\n");
    }
}
