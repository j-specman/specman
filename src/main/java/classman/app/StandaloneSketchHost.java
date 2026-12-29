package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.event.ModelChange;

/** What a sketch diagram editor in the stand-alone application gets from the model: the one history of the whole model,
 * see {@link StandaloneHost}. A sketch shows nothing of the model, so the source goes to the model and comes back from
 * it as it is. */
class StandaloneSketchHost extends StandaloneHost {
  StandaloneSketchHost(ClassmanModel_LIMO model, Diagram_LIMO diagram) {
    super(model, diagram);
  }

  @Override
  protected boolean changesShownElement(ModelChange change) {
    return false;
  }

  @Override
  public void sourceChanged(String source) {
    diagram().source.set(source);
  }

  @Override
  public String source() {
    return diagram().source.get();
  }
}
