package classman.app;

import classman.diagram.common.model.v001.change.StereotypeSlot_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceSourceRewriter_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceTextSlots_V001;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;

/**
 * What a sequence diagram of the model says about the model, taken from it: A lifeline whose type names a class by ID
 * shows the name which the class has now, and a lifeline or fragment whose stereotype names a stereotype of the profile
 * by ID shows the name which the stereotype has now. A type or stereotype without an ID is free text, and a text which a
 * change set has changed stays as it is, the mark of the change belongs to the text.
 */
public class SequenceDiagramProjection {
  private final ClassmanModel_LIMO model;
  private final SequenceSourceRewriter_V001 rewriter = new SequenceSourceRewriter_V001();

  public SequenceDiagramProjection(ClassmanModel_LIMO model) {
    this.model = model;
  }

  /** @return the source as the model says it, the stored source itself if the model changes nothing in it or if it can't
   * be read. An ID which the model doesn't know leaves the text as it is stored. */
  public String project(String storedSource) {
    return rewriter.rewritten(storedSource, diagram -> {
      diagram.lifelines().forEach(this::showModelIn);
      diagram.fragments().forEach(fragment -> showProfileIn(SequenceTextSlots_V001.stereotypeSlotOf(fragment)));
    });
  }

  private void showModelIn(LifelineModel_V001 lifeline) {
    showProfileIn(SequenceTextSlots_V001.stereotypeSlotOf(lifeline));
    if (lifeline.typeId != null && lifeline.typeChange == null && model.find(lifeline.typeId) instanceof Classifier_LIMO classifier) {
      lifeline.type = classifier.name.get();
    }
  }

  private void showProfileIn(StereotypeSlot_V001 stereotype) {
    if (stereotype.id() != null && stereotype.textSlot().mark() == null
      && model.find(stereotype.id()) instanceof Stereotype_LIMO profileEntry) {
      stereotype.setText(profileEntry.name.get());
    }
  }
}
