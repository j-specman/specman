package classman.app;

import classman.diagram.common.editor.EditorHost;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.live.event.ModelChange;
import classman.model.live.event.ModelListener;

import java.util.List;
import java.util.Locale;

/** What a class diagram editor in the stand-alone application gets from the model: the source of the diagram, with its
 * stereotypes translated, and the one history of the whole model. Each source which the editor reports is one step of
 * that history. The editor is told when the source or the profile changes, so that it shows what undo, redo or an edit
 * in the tree has done. Until the diagrams are tied to the model elements, the diagram is a source text of its own. */
class StandaloneEditorHost implements EditorHost, ModelListener {
  private final ClassmanModel_LIMO model;
  private final Diagram_LIMO diagram;
  private final ClassDiagramStereotypeTranslation translation;
  private Runnable whenChangedOutside = () -> { };

  StandaloneEditorHost(ClassmanModel_LIMO model, Diagram_LIMO diagram, ClassDiagramStereotypeTranslation translation) {
    this.model = model;
    this.diagram = diagram;
    this.translation = translation;
    model.addListener(this);
  }

  /** @param refresh is run when the source which the editor gets from {@link #source()} may be another one, whoever
   * changed it, the editor itself included. It must not change the model. */
  void whenChangedOutside(Runnable refresh) {
    whenChangedOutside = refresh;
  }

  /** Stops telling the editor what happens to the model. */
  void close() {
    model.removeListener(this);
  }

  @Override
  public void modelChanged(List<ModelChange> changes) {
    if (changes.stream().anyMatch(this::concernsEditor)) {
      whenChangedOutside.run();
    }
  }

  private boolean concernsEditor(ModelChange change) {
    return change.property() == diagram.source || change.element() instanceof Stereotype_LIMO;
  }

  @Override
  public void sourceChanged(String source) {
    model.compose(() -> diagram.source.set(translation.fromEditor(source)));
  }

  @Override
  public String source() {
    return translation.toEditor(diagram.source.get());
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
    return null;
  }

  @Override
  public String currentChangeSet() {
    return model.settings().changeSetName.get();
  }

  @Override
  public void trackChanges(boolean enabled) {
  }

  @Override
  public void chooseChangeSet(String name) {
  }

  @Override
  public Locale locale() {
    return Locale.ENGLISH;
  }
}
