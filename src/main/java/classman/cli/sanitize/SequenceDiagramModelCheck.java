package classman.cli.sanitize;

import classman.app.SequenceDiagramProjection;
import classman.diagram.common.model.v001.change.StereotypeSlot_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceSourceRewriter_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceTextSlots_V001;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.Metaclass_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * What a sequence diagram says about the model, checked against the model: The type of a lifeline may name a class by ID,
 * and the stereotype of a lifeline or fragment may name a stereotype of the profile by ID. An ID which the model doesn't
 * know, or which belongs to another kind of element, can't be repaired, because nobody can tell what was meant: it is a
 * problem. A type or stereotype without an ID is free text and is not looked at.
 * <p>
 * What the model says about them, the diagram takes from it, see {@link SequenceDiagramProjection}. This class tells what
 * that changes in a diagram, one entry for each type and stereotype text which differs.
 */
public final class SequenceDiagramModelCheck {
  private final ClassmanModel_LIMO model;
  private final SequenceDiagramProjection projection;
  private final SequenceSourceRewriter_V001 rewriter = new SequenceSourceRewriter_V001();
  private final LinkModelCheck links;

  public SequenceDiagramModelCheck(ClassmanModel_LIMO model) {
    this.model = model;
    this.projection = new SequenceDiagramProjection(model);
    this.links = new LinkModelCheck(model);
  }

  /** @return what is wrong with the references of the diagram to the model, one problem in each entry, none if the source
   * can't be read: that is reported where it is read */
  public List<String> problemsOf(String source) {
    SequenceDiagramModel_V001 diagram = rewriter.read(source);
    List<String> problems = new ArrayList<>();
    if (diagram == null) {
      return problems;
    }
    for (LifelineModel_V001 lifeline : diagram.lifelines()) {
      String address = addressOf(lifeline);
      if (lifeline.typeId != null) {
        addProblem(address, "type(" + lifeline.typeId + "): ",
          ModelReferences.problemOf(model, lifeline.typeId, Classifier_LIMO.class, "a class"), problems);
      }
      addProblemOfStereotype(address, SequenceTextSlots_V001.stereotypeSlotOf(lifeline), Metaclass_V001.LIFELINE, problems);
    }
    for (FragmentModel_V001 fragment : diagram.fragments()) {
      addProblemOfStereotype(addressOf(fragment), SequenceTextSlots_V001.stereotypeSlotOf(fragment),
        Metaclass_V001.COMBINED_FRAGMENT, problems);
    }
    problems.addAll(links.problemsOf(diagram.links()));
    return problems;
  }

  /** A stereotype which doesn't apply to the metaclass of the element is a problem too: the editor can't give it. */
  private void addProblemOfStereotype(String address, StereotypeSlot_V001 stereotype, Metaclass_V001 metaclass,
                                      List<String> problems) {
    if (stereotype.id() == null) {
      return;
    }
    String subject = "stereotype " + textOf(stereotype.text()) + ": ";
    String problem = ModelReferences.problemOf(model, stereotype.id(), Stereotype_LIMO.class, "a stereotype");
    if (problem == null && model.find(stereotype.id()) instanceof Stereotype_LIMO profileEntry
      && !profileEntry.appliesTo.get().covers(metaclass)) {
      problem = "it applies to " + profileEntry.appliesTo.get().umlName + ", not to " + metaclass.umlName;
    }
    addProblem(address, subject, problem, problems);
  }

  private static void addProblem(String address, String subject, String problem, List<String> problems) {
    if (problem != null) {
      problems.add(address + ": " + subject + problem);
    }
  }

  /** @return what the model changes in the diagram when the file is written, one entry for each difference, none if
   * it changes nothing or the source can't be read */
  public List<String> changesOf(String storedSource) {
    SequenceDiagramModel_V001 before = rewriter.read(storedSource);
    SequenceDiagramModel_V001 after = rewriter.read(projection.project(storedSource));
    List<String> changes = new ArrayList<>();
    if (before == null || after == null) {
      return changes;
    }
    List<LifelineModel_V001> oldLifelines = before.lifelines();
    List<LifelineModel_V001> lifelines = after.lifelines();
    for (int i = 0; i < lifelines.size(); i++) {
      addChangesOfLifeline(oldLifelines.get(i), lifelines.get(i), changes);
    }
    List<FragmentModel_V001> oldFragments = before.fragments();
    List<FragmentModel_V001> fragments = after.fragments();
    for (int i = 0; i < fragments.size(); i++) {
      addChangeOfStereotype(addressOf(fragments.get(i)), oldFragments.get(i).stereotype, fragments.get(i).stereotype, changes);
    }
    changes.addAll(links.changesOf(before.links(), after.links()));
    return changes;
  }

  private void addChangesOfLifeline(LifelineModel_V001 old, LifelineModel_V001 now, List<String> changes) {
    String address = addressOf(now);
    if (!Objects.equals(old.type, now.type)) {
      changes.add(address + ": type \"" + old.type + "\" -> \"" + now.type + "\"");
    }
    addChangeOfStereotype(address, old.stereotype, now.stereotype, changes);
  }

  private static void addChangeOfStereotype(String address, String old, String now, List<String> changes) {
    if (!Objects.equals(old, now)) {
      changes.add(address + ": stereotype " + textOf(old) + " -> " + textOf(now));
    }
  }

  private static String textOf(String stereotype) {
    return stereotype == null ? "none" : "<<" + stereotype + ">>";
  }

  private static String addressOf(LifelineModel_V001 lifeline) {
    return lifeline.kind.keyword + " \"" + lifeline.name + "\"" + idPartOf(lifeline.id);
  }

  private static String addressOf(FragmentModel_V001 fragment) {
    String text = fragment.text == null || fragment.text.isEmpty() ? "" : " \"" + fragment.text + "\"";
    return "fragment " + fragment.operator.keyword + text + idPartOf(fragment.id);
  }

  private static String idPartOf(String id) {
    return id == null ? "" : " (" + id + ")";
  }
}
