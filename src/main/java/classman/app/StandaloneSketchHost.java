package classman.app;

import classman.diagram.common.profile.StereotypeTranslation;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.live.event.ModelChange;

/** What a sketch diagram editor in the stand-alone application gets from the model: the one history of the whole model,
 * see {@link StandaloneHost}. A sketch shows nothing of the model but the icons of the profile, which the file names by
 * the ID of their stereotype and the editor by name, see {@link StereotypeTranslation}, and the names of the diagrams which
 * its links lead to, see {@link SketchDiagramProjection}. Otherwise the source goes to the
 * model and comes back from it as it is. */
class StandaloneSketchHost extends StandaloneHost {
  private final StereotypeTranslation translation;

  StandaloneSketchHost(ClassmanModel_LIMO model, Diagram_LIMO diagram, StereotypeTranslation translation) {
    super(model, diagram);
    this.translation = translation;
  }

  @Override
  protected boolean changesShownElement(ModelChange change) {
    return isDiagramRenamed(change);
  }

  @Override
  public void sourceChanged(String source) {
    diagram().source.set(translation.fromEditor(source));
  }

  @Override
  public String source() {
    return translation.toEditor(new SketchDiagramProjection(model()).project(diagram().source.get()));
  }

  @Override
  public boolean canShowConfigInModel(String name) {
    return stereotypeNamed(name) != null;
  }

  @Override
  public void showConfigInModel(String name) {
    Stereotype_LIMO stereotype = stereotypeNamed(name);
    if (stereotype != null) {
      showInModel(stereotype.id());
    }
  }

  private Stereotype_LIMO stereotypeNamed(String name) {
    return model().stereotypes().stream().filter(stereotype -> stereotype.name.get().equals(name)).findFirst().orElse(null);
  }
}
