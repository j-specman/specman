package classman.app;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.Compartment_V001;
import classman.diagram.classdiagram.model.v001.change.SourceRewriter_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceSourceRewriter_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceStereotypeReferences_V001;
import classman.diagram.sketchdiagram.model.v001.change.SketchStereotypeReferences_V001;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AssocLink_LIMO;
import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;

/**
 * The diagrams in which an element of the model appears. There is no index: the stored texts of the diagrams name the
 * elements by ID, and they are read when asked. A class, relation or association class link is in a class diagram which
 * places it, a class is also in a sequence diagram which has a lifeline of its type, and an attribute or method is in a
 * class diagram which places its class and shows it: neither the member nor its whole compartment is hidden. A
 * stereotype is in a class diagram which places a class with it, and in a sequence diagram which has a lifeline or
 * fragment with it, and in a sketch diagram which has an icon with it. A diagram is in the diagrams of every kind which
 * have a link to it. A class appears at most once in a diagram. Packages are in no diagram.
 */
class WhereUsed {
  private final ClassmanModel_LIMO model;
  private final SourceRewriter_V001 classDiagramReader = new SourceRewriter_V001();
  private final SequenceSourceRewriter_V001 sequenceDiagramReader = new SequenceSourceRewriter_V001();
  private final SequenceStereotypeReferences_V001 sequenceStereotypes = new SequenceStereotypeReferences_V001();
  private final SketchStereotypeReferences_V001 sketchStereotypes = new SketchStereotypeReferences_V001();

  WhereUsed(ClassmanModel_LIMO model) {
    this.model = model;
  }

  /** @return the diagrams in which the element appears, in the order of the model, none if it appears in no diagram */
  List<Diagram_LIMO> diagramsOf(AbstractElement_LIMO element) {
    return model.diagrams().stream().filter(diagram -> isIn(diagram, element)).toList();
  }

  private boolean isIn(Diagram_LIMO diagram, AbstractElement_LIMO element) {
    if (element instanceof Diagram_LIMO target) {
      return !new DiagramLinkRemoval(Set.of(target.id())).linksIn(diagram).isEmpty();
    }
    if (diagram.kind().equals(CLASS_KIND)) {
      return isInClassDiagram(diagram.source.get(), element);
    }
    if (diagram.kind().equals(SEQUENCE_KIND)) {
      return isInSequenceDiagram(diagram.source.get(), element);
    }
    if (diagram.kind().equals(SKETCH_KIND)) {
      return isInSketchDiagram(diagram.source.get(), element);
    }
    return false;
  }

  /** A stereotype is in a sketch diagram which has an icon with it, also one which shows it by its name only. */
  private boolean isInSketchDiagram(String source, AbstractElement_LIMO element) {
    return element instanceof Stereotype_LIMO stereotype
      && !sketchStereotypes.describedUsersOfIdOrName(source, stereotype.id(), stereotype.name.get()).isEmpty();
  }

  private boolean isInSequenceDiagram(String source, AbstractElement_LIMO element) {
    if (element instanceof Classifier_LIMO) {
      return isTypeOfLifeline(source, element.id());
    }
    return element instanceof Stereotype_LIMO
      && !sequenceStereotypes.describedUsersOfId(source, element.id()).isEmpty();
  }

  private boolean isInClassDiagram(String source, AbstractElement_LIMO element) {
    if (element instanceof Classifier_LIMO || element instanceof Relation_LIMO || element instanceof AssocLink_LIMO) {
      return PlacedElements.idsIn(source).contains(element.id());
    }
    if (element instanceof AbstractMember_LIMO member) {
      return isShownMember(source, member);
    }
    return element instanceof Stereotype_LIMO stereotype && !classesWith(stereotype, source).isEmpty();
  }

  /** @return the classes which the class diagram places and which have the stereotype, in the model, because a class
   * diagram takes the stereotype of a class from there */
  List<Classifier_LIMO> classesWith(Stereotype_LIMO stereotype, String classDiagramSource) {
    List<Classifier_LIMO> classes = new ArrayList<>();
    for (String id : PlacedElements.idsIn(classDiagramSource)) {
      if (model.find(id) instanceof Classifier_LIMO classifier && stereotype.id().equals(classifier.stereotypeId.get())) {
        classes.add(classifier);
      }
    }
    return classes;
  }

  /** @return whether the diagram places the class of the member and shows the member: neither the member nor its whole
   * compartment is hidden. The diagram is read with the members which the model gives it, because that decides which
   * compartments it shows by default. */
  private boolean isShownMember(String source, AbstractMember_LIMO member) {
    ClassDiagramModel_V001 diagram = classDiagramReader.read(new ClassDiagramProjection(model).project(source));
    Classifier_LIMO classifier = member.classifier();
    if (diagram == null || classifier == null) {
      return false;
    }
    Compartment_V001 compartment = member instanceof Attribute_LIMO ? Compartment_V001.ATTRIBUTES
      : Compartment_V001.METHODS;
    for (ClassModel_V001 box : diagram.classes()) {
      if (classifier.id().equals(box.id)) {
        return compartment.isShownIn(box) && !hasHidden(box, member.id());
      }
    }
    return false;
  }

  private static boolean hasHidden(ClassModel_V001 box, String memberId) {
    return box.attributes.stream().anyMatch(attribute -> attribute.hidden && memberId.equals(attribute.id))
      || box.methods.stream().anyMatch(method -> method.hidden && memberId.equals(method.id));
  }

  private boolean isTypeOfLifeline(String source, String classId) {
    SequenceDiagramModel_V001 diagram = sequenceDiagramReader.read(source);
    if (diagram == null) {
      return false;
    }
    for (LifelineModel_V001 lifeline : diagram.lifelines()) {
      if (classId.equals(lifeline.typeId)) {
        return true;
      }
    }
    return false;
  }
}
