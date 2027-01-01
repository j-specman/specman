package classman.app;

import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.classdiagram.model.v001.AssocClassLinkModel_V001;
import classman.diagram.classdiagram.model.v001.AssociationRelationModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.change.SourceRewriter_V001;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Info_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.io.ClassifierSaver;
import classman.model.live.io.ClassifierUpdater;
import classman.model.live.io.RelationUpdater;
import classman.model.v001.AssocLinkModel_V001;
import classman.model.v001.ClassifierModel_V001;
import classman.model.v001.RelationModel_V001;
import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * What the editor shows of a class diagram of the model. The stored text of the diagram counts only for what belongs to
 * the diagram: place, width, route, texts of the relations, the look which a class has of its own and the members which
 * it hides. What belongs to the model is taken from the model by the ID of the class: name, stereotype, tagged values,
 * look and members, and by the ID of a relation: type, ends, multiplicities, arrowheads and label. So a change in the
 * model, in the tree or in another diagram, shows in every diagram without any of them being changed.
 * <p>
 * A class shows all members of the model, except those which the stored text lists as hidden. A look which the stored
 * text gives a class overrides the one of the model, part by part.
 */
public class ClassDiagramProjection {
  private final ClassmanModel_LIMO model;
  private final ClassifierSaver saver;
  private final ClassifierUpdater updater;
  private final RelationUpdater relationUpdater;
  private final SourceRewriter_V001 rewriter = new SourceRewriter_V001();
  private final DiagramLinkProjection links;

  public ClassDiagramProjection(ClassmanModel_LIMO model) {
    this.model = model;
    this.links = new DiagramLinkProjection(model);
    this.saver = new ClassifierSaver(model);
    this.updater = new ClassifierUpdater(model);
    this.relationUpdater = new RelationUpdater(model);
  }

  /** @return the source as the editor gets it, the stored source itself if the model changes nothing in it or if it
   * can't be read. A class which the model doesn't have stays as it is stored. */
  public String project(String storedSource) {
    return rewriter.rewritten(storedSource, this::showModelIn);
  }

  /** Gives the boxes of the classes and relations of the diagram what the model says about them. */
  void showModelIn(ClassDiagramModel_V001 diagram) {
    diagram.classes().forEach(this::showModelIn);
    diagram.relations().forEach(this::showModelIn);
    links.showModelIn(diagram.links());
  }

  /** @return the source as it is stored when the editor has reported it: of the look and the members only what the model
   * doesn't say already. A class which the model doesn't have stays as it is. */
  String stored(String editorSource) {
    return rewriter.rewritten(editorSource, diagram -> {
      diagram.classes().forEach(this::takeModelOutOf);
      diagram.relations().forEach(this::takeModelOutOf);
    });
  }

  /**
   * Gives the model what the editor has made of the classes and relations of the diagram: those it has created, and
   * what it has changed of those which the model has. A class or relation which the editor has taken out is left to the
   * model for now. A
   * look which differs from the one the diagram showed is the new look of the class in the model, a look which the diagram
   * gave the class itself stays what it is.
   * @param editorSource the source which the editor reports, with the stereotypes of the file
   * @param storedSource the source which the diagram has stored until now
   * @param home the package where the classes which the editor has created are put
   */
  void giveToModel(String editorSource, String storedSource, Package_LIMO home) {
    ClassDiagramModel_V001 edited = rewriter.read(editorSource);
    if (edited == null) {
      return;
    }
    ClassDiagramModel_V001 stored = rewriter.read(storedSource);
    for (ClassModel_V001 box : edited.classes()) {
      if (box.id == null) {
        continue;
      }
      Classifier_LIMO live = classifierOf(box);
      if (live != null) {
        updater.update(live, wantedBy(box, lookOf(box, live, placementOf(stored, box))));
      }
      else if (model.find(box.id) == null) {
        updater.create(home, wantedBy(box, box.style));
      }
    }
    giveRelationsToModel(edited);
  }

  private void giveRelationsToModel(ClassDiagramModel_V001 edited) {
    for (AbstractRelationModel_V001 box : edited.relations()) {
      if (box.id == null) {
        continue;
      }
      Relation_LIMO live = relationOf(box);
      if (live != null) {
        relationUpdater.update(live, wantedBy(box));
      }
      else if (model.find(box.id) == null) {
        relationUpdater.create(wantedBy(box));
      }
    }
    for (AssocClassLinkModel_V001 link : edited.assocClassLinks()) {
      AssocLinkModel_V001 wanted = new AssocLinkModel_V001(link.startId, link.targetId);
      wanted.id = link.id;
      relationUpdater.createLink(wanted);
    }
  }

  private static ClassModel_V001 placementOf(ClassDiagramModel_V001 stored, ClassModel_V001 box) {
    if (stored == null) {
      return null;
    }
    return stored.boxWithId(box.id) instanceof ClassModel_V001 placement ? placement : null;
  }

  /** @return the look the class gets: the one of the box if the editor changed it, else the one the model has */
  private static ElementStyleModel_V001 lookOf(ClassModel_V001 box, Classifier_LIMO live, ClassModel_V001 placement) {
    ElementStyleModel_V001 own = placement == null ? new ElementStyleModel_V001() : placement.style;
    ElementStyleModel_V001 shownBefore = live.style.get().overriddenBy(own);
    return box.style.equals(shownBefore) ? live.style.get() : box.style;
  }

  static ClassifierModel_V001 wantedBy(ClassModel_V001 box, ElementStyleModel_V001 style) {
    ClassifierModel_V001 wanted = new ClassifierModel_V001(box.name, box.kind);
    wanted.id = box.id;
    wanted.change = box.change;
    wanted.nameChange = box.nameChange;
    wanted.style = style;
    wanted.stereotype = box.stereotype;
    wanted.stereotypeChange = box.stereotypeChange;
    wanted.stereotypeId = box.stereotypeId;
    wanted.stereotypeElementChange = box.stereotypeElementChange;
    wanted.taggedValues.addAll(box.taggedValues);
    wanted.attributes.addAll(box.attributes);
    wanted.methods.addAll(box.methods);
    return wanted;
  }

  static RelationModel_V001 wantedBy(AbstractRelationModel_V001 box) {
    RelationModel_V001 wanted = new RelationModel_V001(box.type, box.fromId, box.toId);
    wanted.id = box.id;
    wanted.change = box.change;
    wanted.label = box.label;
    wanted.labelChange = box.labelChange;
    if (box instanceof AssociationRelationModel_V001 association) {
      wanted.fromMultiplicity = association.fromMultiplicity;
      wanted.toMultiplicity = association.toMultiplicity;
      wanted.fromMultiplicityChange = association.fromMultiplicityChange;
      wanted.toMultiplicityChange = association.toMultiplicityChange;
      wanted.fromArrow = association.fromArrow;
      wanted.toArrow = association.toArrow;
    }
    return wanted;
  }

  private void showModelIn(AbstractRelationModel_V001 box) {
    Relation_LIMO live = relationOf(box);
    if (live == null) {
      return;
    }
    box.change = shownMark(live.change.get(), box.change);
    box.type = live.type.get();
    box.fromId = live.fromId.get();
    box.toId = live.toId.get();
    box.label = live.label.get();
    box.labelChange = live.labelChange.get();
    if (box instanceof AssociationRelationModel_V001 association) {
      association.fromMultiplicity = live.fromMultiplicity.get();
      association.toMultiplicity = live.toMultiplicity.get();
      association.fromMultiplicityChange = live.fromMultiplicityChange.get();
      association.toMultiplicityChange = live.toMultiplicityChange.get();
      association.fromArrow = live.fromArrow.get();
      association.toArrow = live.toArrow.get();
    }
  }

  /** @return the relation of the model which the box stands for, null if there is none, or if it is of another kind
   * there: only an association, aggregation and composition can be changed into each other */
  public Relation_LIMO relationOf(AbstractRelationModel_V001 box) {
    AbstractElement_LIMO element = box.id == null ? null : model.find(box.id);
    if (!(element instanceof Relation_LIMO live)) {
      return null;
    }
    boolean isSameKind = box instanceof AssociationRelationModel_V001 ? live.type.get().isAssociationLike()
      : live.type.get() == box.type;
    return isSameKind ? live : null;
  }

  private void showModelIn(ClassModel_V001 box) {
    Classifier_LIMO live = classifierOf(box);
    if (live == null) {
      return;
    }
    ClassifierModel_V001 classifier = saver.save(live);
    box.change = shownMark(live.change.get(), box.change);
    box.name = classifier.name;
    box.nameChange = classifier.nameChange;
    box.stereotype = classifier.stereotype;
    box.stereotypeChange = classifier.stereotypeChange;
    box.stereotypeId = classifier.stereotypeId;
    box.stereotypeElementChange = classifier.stereotypeElementChange;
    box.style = classifier.style.overriddenBy(box.style);
    box.taggedValues.clear();
    box.taggedValues.addAll(classifier.taggedValues);
    takeMembers(box.attributes, classifier.attributes);
    takeMembers(box.methods, classifier.methods);
  }

  /** @return the mark of the model if it has one, else the one the diagram gave the element itself */
  private static ChangeModel_V001 shownMark(ChangeModel_V001 modelMark, ChangeModel_V001 ownMark) {
    return modelMark != null ? modelMark : ownMark;
  }

  /** @return the mark which the diagram stores: none if it is the one of the model, which the diagram shows by itself */
  private static ChangeModel_V001 storedMark(ChangeModel_V001 modelMark, ChangeModel_V001 shownMark) {
    return Info_LIMO.sameChange(modelMark, shownMark) ? null : shownMark;
  }

  private void takeModelOutOf(AbstractRelationModel_V001 box) {
    Relation_LIMO live = relationOf(box);
    if (live != null) {
      box.change = storedMark(live.change.get(), box.change);
    }
  }

  private void takeModelOutOf(ClassModel_V001 box) {
    Classifier_LIMO live = classifierOf(box);
    if (live == null) {
      return;
    }
    box.change = storedMark(live.change.get(), box.change);
    box.style = box.style.differencesTo(saver.save(live).style);
    box.attributes.removeIf(member -> !member.hidden);
    box.methods.removeIf(member -> !member.hidden);
  }

  /** @return the class of the model which the box stands for, null if there is none, or if it is another kind of class
   * there, which a box can't be changed into */
  public Classifier_LIMO classifierOf(ClassModel_V001 box) {
    AbstractElement_LIMO element = box.id == null ? null : model.find(box.id);
    return element instanceof Classifier_LIMO classifier && classifier.kind() == box.kind ? classifier : null;
  }

  private <M extends AbstractMemberModel_V001> void takeMembers(List<M> boxMembers, List<M> modelMembers) {
    Set<String> hiddenIds = new HashSet<>();
    for (M member : boxMembers) {
      if (member.hidden && member.id != null) {
        hiddenIds.add(member.id);
      }
    }
    boxMembers.clear();
    for (M member : modelMembers) {
      member.hidden = hiddenIds.contains(member.id);
      boxMembers.add(member);
    }
  }
}
