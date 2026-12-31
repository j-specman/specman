package classman.app;

import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.live.io.ClassifierUpdater;
import classman.model.live.io.RelationUpdater;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Edits the classes, members, relations and tagged values of the model with the code of a class diagram: the model is
 * copied into one, the edit works on the copy, and what differs afterwards is given back to the model. This is how the
 * marks of a change set are resolved or given to another one for the whole model. The caller makes it one step for undo.
 */
class ModelMirrorEdit {
  private final ClassmanModel_LIMO model;
  private final ClassDiagramProjection projection;
  private final ClassifierUpdater classifierUpdater;
  private final RelationUpdater relationUpdater;

  ModelMirrorEdit(ClassmanModel_LIMO model) {
    this.model = model;
    this.projection = new ClassDiagramProjection(model);
    this.classifierUpdater = new ClassifierUpdater(model);
    this.relationUpdater = new RelationUpdater(model);
  }

  /**
   * @param edit changes the copy of the model in place
   * @return the classes and relations which the edit took out of the copy, the model still has them
   */
  List<AbstractElement_LIMO> apply(Consumer<ClassDiagramModel_V001> edit) {
    ClassDiagramModel_V001 mirror = mirrorOfModel();
    edit.accept(mirror);
    List<AbstractElement_LIMO> vanishing = new ArrayList<>();
    for (Classifier_LIMO classifier : model.classifiers()) {
      if (mirror.boxWithId(classifier.id()) instanceof ClassModel_V001 box) {
        giveToModel(classifier, box);
      }
      else {
        vanishing.add(classifier);
      }
    }
    for (Relation_LIMO relation : model.relations()) {
      AbstractRelationModel_V001 box = relationWithId(mirror, relation.id());
      if (box != null) {
        relationUpdater.update(relation, ClassDiagramProjection.wantedBy(box));
        relation.change.set(box.change);
      }
      else {
        vanishing.add(relation);
      }
    }
    return vanishing;
  }

  private static AbstractRelationModel_V001 relationWithId(ClassDiagramModel_V001 diagram, String id) {
    return diagram.relations().stream().filter(relation -> id.equals(relation.id)).findFirst().orElse(null);
  }

  /** @return a class diagram which shows every class and relation of the model with everything the model says about it */
  private ClassDiagramModel_V001 mirrorOfModel() {
    ClassDiagramModel_V001 mirror = new ClassDiagramModel_V001(model.root().name.get());
    for (Classifier_LIMO classifier : model.classifiers()) {
      ClassModel_V001 box = new ClassModel_V001(classifier.name.get(), classifier.kind());
      box.id = classifier.id();
      box.change = classifier.change.get();
      mirror.elements.add(box);
    }
    for (Relation_LIMO relation : model.relations()) {
      AbstractRelationModel_V001 box = ClassPlacement.relationBoxOf(relation);
      box.change = relation.change.get();
      mirror.elements.add(box);
    }
    projection.showModelIn(mirror);
    return mirror;
  }

  private void giveToModel(Classifier_LIMO classifier, ClassModel_V001 box) {
    box.stereotypeId = stereotypeIdOf(box.stereotype);
    if (box.stereotypeId == null) {
      box.stereotype = null;
    }
    classifierUpdater.update(classifier, ClassDiagramProjection.wantedBy(box, classifier.style.get()));
    classifier.change.set(box.change);
  }

  /** @return the ID of the stereotype of the profile with the name, null if there is none: a rejected change brings back
   * the name of the old stereotype, which the diagram knows only as a text */
  private String stereotypeIdOf(String name) {
    return model.stereotypes().stream().filter(stereotype -> stereotype.name.get().equals(name))
      .map(Stereotype_LIMO::id).findFirst().orElse(null);
  }
}
