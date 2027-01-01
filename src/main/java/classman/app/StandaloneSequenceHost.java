package classman.app;

import classman.diagram.common.editor.HostClass;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.event.ModelChange;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** What a sequence diagram editor in the stand-alone application gets from the model: the source of the diagram with the
 * names of its lifelines' classes and its stereotypes as the model says them now (see {@link SequenceDiagramProjection}),
 * and the one history of the whole model, see {@link StandaloneHost}. The source which the editor reports is stored as
 * it is, apart from the stereotypes, which are stored by ID, and a type which shows as removed because of the model. */
class StandaloneSequenceHost extends StandaloneHost {
  private final StereotypeTranslation translation;

  StandaloneSequenceHost(ClassmanModel_LIMO model, Diagram_LIMO diagram, StereotypeTranslation translation) {
    super(model, diagram);
    this.translation = translation;
  }

  @Override
  protected boolean changesShownElement(ModelChange change) {
    return change.element() instanceof Classifier_LIMO || isDiagramRenamed(change);
  }

  @Override
  public void sourceChanged(String source) {
    diagram().source.set(new SequenceDiagramProjection(model()).stored(translation.fromEditor(source)));
  }

  @Override
  public String source() {
    return translation.toEditor(new SequenceDiagramProjection(model()).project(diagram().source.get()));
  }

  @Override
  public List<HostClass> classes() {
    return model().classifiers().stream()
      .sorted(Comparator.comparing((Classifier_LIMO classifier) -> classifier.name.get().toLowerCase(Locale.ROOT)))
      .map(classifier -> new HostClass(classifier.id(), classifier.name.get()))
      .toList();
  }
}
