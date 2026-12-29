package classman.model.live.io;

import classman.model.live.AbstractNode_LIMO;
import classman.model.live.AssocLink_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.AbstractNodeModel_V001;
import classman.model.v001.AssocLinkModel_V001;
import classman.model.v001.ClassmanModel_V001;
import classman.model.v001.DiagramEnvelopeModel_V001;
import classman.model.v001.PackageModel_V001;
import classman.model.v001.RelationModel_V001;
import classman.model.v001.ProfilePackageModel_V001;
import classman.model.v001.StereotypeModel_V001;
import classman.model.v001.io.ClassmanModelSerializer_V001;

import java.util.List;

/**
 * Turns the live model into the content of a model file and into its text. The packages and classes come in the order of
 * the tree, parents before what lies in them, the diagrams in the order of the tree too, then the relations and the links in
 * the order of the model. So a model which was loaded and is saved again without a change gives the text it came from, if
 * that was written in the canonical form.
 */
public class LiveModelSaver {
  private final ClassmanModel_LIMO model;
  private final DiagramFileTexts diagramTexts;
  private final ClassifierSaver classifierSaver;
  private final ClassmanModel_V001 file = new ClassmanModel_V001();

  private LiveModelSaver(ClassmanModel_LIMO model, DiagramFileTexts diagramTexts) {
    this.model = model;
    this.diagramTexts = diagramTexts;
    this.classifierSaver = new ClassifierSaver(model);
  }

  /** @return the text of the model file in the canonical form */
  public static String saveText(ClassmanModel_LIMO model) {
    return saveText(model, DiagramFileTexts.AS_STORED);
  }

  /** @return the text of the model file in the canonical form, with the diagrams written as the texts say */
  public static String saveText(ClassmanModel_LIMO model, DiagramFileTexts diagramTexts) {
    return new ClassmanModelSerializer_V001().serialize(save(model, diagramTexts));
  }

  /** @return the content of the model file */
  public static ClassmanModel_V001 save(ClassmanModel_LIMO model) {
    return save(model, DiagramFileTexts.AS_STORED);
  }

  /** @return the content of the model file, with the diagrams written as the texts say */
  public static ClassmanModel_V001 save(ClassmanModel_LIMO model, DiagramFileTexts diagramTexts) {
    return new LiveModelSaver(model, diagramTexts).build();
  }

  private ClassmanModel_V001 build() {
    file.settings.name = model.root().name.get();
    file.settings.changeModeEnabled = model.settings().changeModeEnabled.get();
    file.settings.changeSetName = model.settings().changeSetName.get();
    saveProfilePackages(null);
    for (Stereotype_LIMO stereotype : model.stereotypes()) {
      file.stereotypes.add(saveStereotype(stereotype));
    }
    saveChildren(model.root());
    for (Relation_LIMO relation : model.relations()) {
      file.elements.add(saveRelation(relation));
    }
    for (AssocLink_LIMO link : model.assocLinks()) {
      file.elements.add(saveAssocLink(link));
    }
    return file;
  }

  /** Writes the packages which lie in the given one, each followed by the packages in it, so that a package stands before
   * what lies in it. */
  private void saveProfilePackages(ProfilePackage_LIMO parent) {
    for (ProfilePackage_LIMO profilePackage : model.profilePackages()) {
      if (profilePackage.parent.get() == parent) {
        ProfilePackageModel_V001 saved = new ProfilePackageModel_V001(profilePackage.name.get(), profilePackage.id());
        saved.parentId = parent == null ? null : parent.id();
        file.profilePackages.add(saved);
        saveProfilePackages(profilePackage);
      }
    }
  }

  /** @return the stereotype as the file has it, lying in the package which it lies in */
  public static StereotypeModel_V001 saveStereotype(Stereotype_LIMO stereotype) {
    StereotypeModel_V001 saved = new StereotypeModel_V001(stereotype.name.get(), stereotype.id());
    saved.parentId = stereotype.profilePackage.get() == null ? null : stereotype.profilePackage.get().id();
    saved.label = stereotype.label.get();
    saved.iconSvg = stereotype.icon.get();
    saved.appliesTo = stereotype.appliesTo.get();
    saved.style = stereotype.style.get().copy();
    saved.tagKeys.addAll(stereotype.tagKeys.get());
    return saved;
  }

  private void saveChildren(Package_LIMO parent) {
    for (AbstractNode_LIMO child : parent.children()) {
      saveNode(child, parent);
    }
  }

  private void saveNode(AbstractNode_LIMO node, Package_LIMO parent) {
    AbstractNodeModel_V001 saved;
    if (node instanceof Package_LIMO packageNode) {
      PackageModel_V001 savedPackage = new PackageModel_V001(node.name.get());
      savedPackage.nameChange = node.nameChange.get();
      savedPackage.isCollapsed = packageNode.isCollapsed();
      file.elements.add(savedPackage);
      saved = savedPackage;
    }
    else if (node instanceof Classifier_LIMO classifier) {
      saved = classifierSaver.save(classifier);
      file.elements.add(saved);
    }
    else {
      saved = saveDiagram((Diagram_LIMO) node);
      file.diagrams.add((DiagramEnvelopeModel_V001) saved);
    }
    saved.id = node.id();
    saved.change = node.change.get();
    saved.parentId = parent == model.root() ? null : parent.id();
    if (node instanceof Package_LIMO packageNode) {
      saveChildren(packageNode);
    }
  }

  private DiagramEnvelopeModel_V001 saveDiagram(Diagram_LIMO diagram) {
    DiagramEnvelopeModel_V001 saved = new DiagramEnvelopeModel_V001(diagram.kind(), diagram.name.get(),
      diagramTexts.of(diagram));
    saved.nameChange = diagram.nameChange.get();
    return saved;
  }

  private RelationModel_V001 saveRelation(Relation_LIMO relation) {
    RelationModel_V001 saved = new RelationModel_V001(relation.type.get(), relation.fromId.get(), relation.toId.get());
    saved.id = relation.id();
    saved.change = relation.change.get();
    saved.fromMultiplicity = relation.fromMultiplicity.get();
    saved.toMultiplicity = relation.toMultiplicity.get();
    saved.fromMultiplicityChange = relation.fromMultiplicityChange.get();
    saved.toMultiplicityChange = relation.toMultiplicityChange.get();
    saved.fromArrow = relation.fromArrow.get();
    saved.toArrow = relation.toArrow.get();
    saved.label = relation.label.get();
    saved.labelChange = relation.labelChange.get();
    return saved;
  }

  private AssocLinkModel_V001 saveAssocLink(AssocLink_LIMO link) {
    AssocLinkModel_V001 saved = new AssocLinkModel_V001(link.classId(), link.relationId());
    saved.id = link.id();
    saved.change = link.change.get();
    return saved;
  }
}
