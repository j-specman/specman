package classman.app;

import classman.diagram.common.model.v001.change.StereotypeSlot_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceSourceRewriter_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceTextSlots_V001;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.TextChangeModel_V001;

import java.util.Objects;

/**
 * What a sequence diagram of the model says about the model, taken from it: A lifeline whose type names a class by ID
 * shows the name which the class has now, and a lifeline or fragment whose stereotype names a stereotype of the profile
 * by ID shows the name which the stereotype has now. A type or stereotype without an ID is free text, and a text which a
 * change set has changed stays as it is, the mark of the change belongs to the text.
 * <p>
 * If a change set has marked the class of a lifeline as removed, the type of the lifeline shows as removed too: the
 * empty text with the mark of that change set and the name of the class as backup, as a change set marks a removed type.
 * The diagram doesn't store that, see {@link #stored}.
 */
public class SequenceDiagramProjection {
  private final ClassmanModel_LIMO model;
  private final SequenceSourceRewriter_V001 rewriter = new SequenceSourceRewriter_V001();
  private final DiagramLinkProjection links;

  public SequenceDiagramProjection(ClassmanModel_LIMO model) {
    this.model = model;
    this.links = new DiagramLinkProjection(model);
  }

  /** @return the source as the model says it, the stored source itself if the model changes nothing in it or if it can't
   * be read. An ID which the model doesn't know leaves the text as it is stored. */
  public String project(String storedSource) {
    return rewriter.rewritten(storedSource, diagram -> {
      diagram.lifelines().forEach(this::showModelIn);
      diagram.fragments().forEach(fragment -> showProfileIn(SequenceTextSlots_V001.stereotypeSlotOf(fragment)));
      links.showModelIn(diagram.links());
    });
  }

  /** @return the source as it is stored when the editor has reported it: a type which only shows as removed because the
   * model marks its class as removed has its class name again, so that taking the mark back in the model takes it out of
   * the diagram too. */
  String stored(String editorSource) {
    return rewriter.rewritten(editorSource, diagram -> diagram.lifelines().forEach(this::takeModelOutOf));
  }

  private void showModelIn(LifelineModel_V001 lifeline) {
    showProfileIn(SequenceTextSlots_V001.stereotypeSlotOf(lifeline));
    Classifier_LIMO classifier = typeClassOf(lifeline);
    if (classifier == null || lifeline.typeChange != null) {
      return;
    }
    ChangeModel_V001 removal = removalOf(classifier);
    if (removal != null && lifeline.change == null) {
      lifeline.type = "";
      lifeline.typeChange = new TextChangeModel_V001(removal.changeSet, classifier.name.get());
    }
    else {
      lifeline.type = classifier.name.get();
    }
  }

  private void takeModelOutOf(LifelineModel_V001 lifeline) {
    Classifier_LIMO classifier = typeClassOf(lifeline);
    ChangeModel_V001 removal = classifier == null ? null : removalOf(classifier);
    boolean isShownRemoved = removal != null && "".equals(lifeline.type) && lifeline.typeChange != null
      && removal.changeSet.equals(lifeline.typeChange.changeSet)
      && Objects.equals(lifeline.typeChange.backup, classifier.name.get());
    if (isShownRemoved) {
      lifeline.type = classifier.name.get();
      lifeline.typeChange = null;
    }
  }

  private Classifier_LIMO typeClassOf(LifelineModel_V001 lifeline) {
    return lifeline.typeId != null && model.find(lifeline.typeId) instanceof Classifier_LIMO classifier ? classifier : null;
  }

  private static ChangeModel_V001 removalOf(Classifier_LIMO classifier) {
    ChangeModel_V001 mark = classifier.change.get();
    return mark != null && mark.type == ChangeType_V001.REMOVED ? mark : null;
  }

  private void showProfileIn(StereotypeSlot_V001 stereotype) {
    if (stereotype.id() != null && stereotype.textSlot().mark() == null
      && model.find(stereotype.id()) instanceof Stereotype_LIMO profileEntry) {
      stereotype.setText(profileEntry.name.get());
    }
  }
}
