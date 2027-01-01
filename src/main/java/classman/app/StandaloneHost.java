package classman.app;

import classman.diagram.common.editor.EditorHost;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Settings_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.live.event.ModelChange;
import classman.model.live.event.ModelListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** What a diagram editor in the stand-alone application gets from the model, whatever the form of the diagram: the one
 * history of the whole model, where each source which the editor reports is one step. The editor is told when the
 * source, an element which the diagram shows or the profile changes, so that it shows what undo, redo or an edit in the
 * tree has done. What the diagram shows is up to the form of the diagram: its host knows the source with what the model
 * says about it, and the elements which the diagram refers to. */
abstract class StandaloneHost implements EditorHost, ModelListener {
  private ClassmanModel_LIMO model;
  private Diagram_LIMO diagram;
  private Runnable whenSourceChanged = () -> { };
  private Runnable whenLookChanged = () -> { };
  private Consumer<String> showingInModel = id -> { };
  private Consumer<String> openingDiagram = id -> { };
  private final List<Runnable> trackingWatchers = new ArrayList<>();

  StandaloneHost(ClassmanModel_LIMO model, Diagram_LIMO diagram) {
    this.model = model;
    this.diagram = diagram;
    model.addListener(this);
  }

  ClassmanModel_LIMO model() {
    return model;
  }

  Diagram_LIMO diagram() {
    return diagram;
  }

  /** @param refresh is run when the source which the editor gets from {@link #source()} may be another one, whoever
   * changed it, the editor itself included. It must not change the model. */
  void whenSourceChanged(Runnable refresh) {
    whenSourceChanged = refresh;
  }

  /** @param redraw is run when the profile has changed, which may change how the same source looks. It must not change
   * the model. */
  void whenLookChanged(Runnable redraw) {
    whenLookChanged = redraw;
  }

  /** Works with the same diagram in the model which has replaced the one before, which was read from the same file. */
  void rebindTo(ClassmanModel_LIMO newModel, Diagram_LIMO newDiagram) {
    model.removeListener(this);
    model = newModel;
    diagram = newDiagram;
    model.addListener(this);
    trackingWatchers.forEach(Runnable::run);
  }

  /** Stops telling the editor what happens to the model. */
  void close() {
    model.removeListener(this);
  }

  @Override
  public void modelChanged(List<ModelChange> changes) {
    if (changes.stream().anyMatch(change -> change.element() instanceof Settings_LIMO)) {
      trackingWatchers.forEach(Runnable::run);
    }
    if (changes.stream().anyMatch(change -> change.element() instanceof Stereotype_LIMO)) {
      whenLookChanged.run();
    }
    else if (changes.stream().anyMatch(this::changesWhatDiagramShows)) {
      whenSourceChanged.run();
    }
  }

  /** @return whether the change is one of the source of the diagram, or of an element of the model which the diagram
   * shows */
  private boolean changesWhatDiagramShows(ModelChange change) {
    return change.property() == diagram.source || changesShownElement(change);
  }

  /** @return whether the change is one of an element of the model which this form of diagram shows, apart from the
   * profile */
  protected abstract boolean changesShownElement(ModelChange change);

  /** @return whether the change is the new name of a diagram, which a link of any form of diagram may lead to and show */
  protected static boolean isDiagramRenamed(ModelChange change) {
    return change.element() instanceof Diagram_LIMO renamed && change.property() == renamed.name;
  }

  /** @param show shows the element with the ID where the model is kept, which is the explorer of the window */
  void whenShowingInModel(Consumer<String> show) {
    showingInModel = show;
  }

  @Override
  public boolean canShowInModel() {
    return true;
  }

  @Override
  public void showInModel(String id) {
    showingInModel.accept(id);
  }

  /** @param open shows the diagram with the ID, which is the tabs of the window */
  void whenOpeningDiagram(Consumer<String> open) {
    openingDiagram = open;
  }

  @Override
  public boolean knowsDiagram(String id) {
    return model.find(id, Diagram_LIMO.class) != null;
  }

  @Override
  public boolean canOpenDiagram(String id) {
    return knowsDiagram(id);
  }

  @Override
  public void openDiagram(String id) {
    if (canOpenDiagram(id)) {
      openingDiagram.accept(id);
    }
  }

  @Override
  public boolean isUndoGlobal() {
    return true;
  }

  @Override
  public boolean canUndo() {
    return model.canUndo();
  }

  @Override
  public boolean canRedo() {
    return model.canRedo();
  }

  @Override
  public void undo() {
    model.undo();
  }

  @Override
  public void redo() {
    model.redo();
  }

  @Override
  public String trackedChangeSet() {
    return model.settings().trackedChangeSet();
  }

  @Override
  public String currentChangeSet() {
    return model.settings().currentChangeSet();
  }

  @Override
  public void trackChanges(boolean enabled) {
    model.settings().trackChanges(enabled);
  }

  @Override
  public void whenTrackingChanged(Runnable refresh) {
    trackingWatchers.add(refresh);
  }

  @Override
  public void chooseChangeSet(String name) {
    model.settings().chooseChangeSet(name);
  }

  @Override
  public Locale locale() {
    return AppMessages.locale();
  }
}
