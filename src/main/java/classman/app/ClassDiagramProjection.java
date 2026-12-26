package classman.app;

import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.change.SourceRewriter_V001;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.io.ClassifierSaver;
import classman.model.v001.ClassifierModel_V001;
import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * What the editor shows of a class diagram of the model. The stored text of the diagram counts only for what belongs to
 * the diagram: place, width, route, texts of the relations, the look which a class has of its own and the members which
 * it hides. What belongs to the model is taken from the model by the ID of the class: name, stereotype, tagged values,
 * look and members. So a change in the model, in the tree or in another diagram, shows in every diagram without any of
 * them being changed.
 * <p>
 * A class shows all members of the model, except those which the stored text lists as hidden. A look which the stored
 * text gives a class overrides the one of the model, part by part.
 */
class ClassDiagramProjection {
  private final ClassmanModel_LIMO model;
  private final ClassifierSaver saver;
  private final SourceRewriter_V001 rewriter = new SourceRewriter_V001();

  ClassDiagramProjection(ClassmanModel_LIMO model) {
    this.model = model;
    this.saver = new ClassifierSaver(model);
  }

  /** @return the source as the editor gets it, the stored source itself if the model changes nothing in it or if it
   * can't be read. A class which the model doesn't have stays as it is stored. */
  String project(String storedSource) {
    return rewriter.rewritten(storedSource, diagram -> diagram.classes().forEach(this::showModelIn));
  }

  /** @return the source as it is stored when the editor has reported it: of the look and the members only what the model
   * doesn't say already. A class which the model doesn't have stays as it is. */
  String stored(String editorSource) {
    return rewriter.rewritten(editorSource, diagram -> diagram.classes().forEach(this::takeModelOutOf));
  }

  private void showModelIn(ClassModel_V001 box) {
    Classifier_LIMO live = classifierOf(box);
    if (live == null) {
      return;
    }
    ClassifierModel_V001 classifier = saver.save(live);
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

  private void takeModelOutOf(ClassModel_V001 box) {
    Classifier_LIMO live = classifierOf(box);
    if (live == null) {
      return;
    }
    box.style = box.style.differencesTo(saver.save(live).style);
    box.attributes.removeIf(member -> !member.hidden);
    box.methods.removeIf(member -> !member.hidden);
  }

  /** @return the class of the model which the box stands for, null if there is none, or if it is another kind of class
   * there, which a box can't be changed into */
  private Classifier_LIMO classifierOf(ClassModel_V001 box) {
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
