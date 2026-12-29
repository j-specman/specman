package classman.app;

import classman.diagram.common.profile.StereotypeTranslation;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.event.ModelChange;

/** What a sequence diagram editor in the stand-alone application gets from the model: the source of the diagram with the
 * names of its lifelines' classes and its stereotypes as the model says them now (see {@link SequenceDiagramProjection}),
 * and the one history of the whole model, see {@link StandaloneHost}. The source which the editor reports is stored as
 * it is, apart from the stereotypes, which are stored by ID. */
class StandaloneSequenceHost extends StandaloneHost {
  StandaloneSequenceHost(ClassmanModel_LIMO model, Diagram_LIMO diagram, StereotypeTranslation translation) {
    super(model, diagram, translation);
  }

  @Override
  protected boolean changesShownElement(ModelChange change) {
    return change.element() instanceof Classifier_LIMO;
  }

  @Override
  public void sourceChanged(String source) {
    diagram().source.set(translation().fromEditor(source));
  }

  @Override
  public String source() {
    return translation().toEditor(new SequenceDiagramProjection(model()).project(diagram().source.get()));
  }
}
