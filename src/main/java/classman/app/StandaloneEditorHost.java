package classman.app;

import classman.diagram.common.editor.EditorHost;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AssocLink_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.live.event.ModelChange;
import classman.model.live.event.ModelListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/** What a class diagram editor in the stand-alone application gets from the model: the source of the diagram with what
 * the model says about its classes (see {@link ClassDiagramProjection}) and its stereotypes translated, and the one
 * history of the whole model. Each source which the editor reports is one step of that history. The editor is told when
 * the source, a class or the profile changes, so that it shows what undo, redo or an edit in the tree has done. What
 * the editor changes of a class or its members, and the classes it creates, go to the model, in the same step as the
 * source. What the editor deletes with Delete is deleted in the model too, after the user was told what else goes with
 * it, see {@link ModelDeletion}. A class which the editor takes out of the diagram in another way, by hiding it, stays
 * in the model. */
class StandaloneEditorHost implements EditorHost, ModelListener {
  private final StereotypeTranslation translation;
  private ClassmanModel_LIMO model;
  private Diagram_LIMO diagram;
  private DeletionConfirmer deletionConfirmer = warning -> true;
  private Set<String> confirmedDeletions = Set.of();
  private Runnable whenSourceChanged = () -> { };
  private Runnable whenLookChanged = () -> { };
  private Consumer<String> showingInModel = id -> { };

  StandaloneEditorHost(ClassmanModel_LIMO model, Diagram_LIMO diagram, StereotypeTranslation translation) {
    this.model = model;
    this.diagram = diagram;
    this.translation = translation;
    model.addListener(this);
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
  }

  /** Stops telling the editor what happens to the model. */
  void close() {
    model.removeListener(this);
  }

  @Override
  public void modelChanged(List<ModelChange> changes) {
    if (changes.stream().anyMatch(change -> change.element() instanceof Stereotype_LIMO)) {
      whenLookChanged.run();
    }
    else if (changes.stream().anyMatch(this::changesWhatDiagramShows)) {
      whenSourceChanged.run();
    }
  }

  /** @return whether the change is one of the source of the diagram, or of a class, which the diagram shows */
  private boolean changesWhatDiagramShows(ModelChange change) {
    return change.property() == diagram.source || change.element() instanceof Classifier_LIMO
      || change.element() instanceof AbstractMember_LIMO || change.element() instanceof Relation_LIMO;
  }

  @Override
  public void sourceChanged(String source) {
    ClassDiagramProjection projection = projection();
    String fileSource = translation.fromEditor(source);
    Set<String> placedNow = PlacedElements.idsIn(fileSource);
    List<AbstractElement_LIMO> deleted = deletedTargets(placedNow);
    confirmedDeletions = Set.of();
    model.compose(() -> {
      projection.giveToModel(fileSource, diagram.source.get(), diagram.parent());
      if (!deleted.isEmpty()) {
        new ModelDeletion(model, deleted, diagram).perform();
      }
      diagram.source.set(projection.stored(fileSource));
    });
  }

  /** @return the elements which the user confirmed to delete and which the editor took out of the diagram */
  private List<AbstractElement_LIMO> deletedTargets(Set<String> placedNow) {
    List<AbstractElement_LIMO> deleted = new ArrayList<>();
    for (String id : confirmedDeletions) {
      AbstractElement_LIMO element = model.find(id);
      if (!placedNow.contains(id) && isDeletableFromEditor(element)) {
        deleted.add(element);
      }
    }
    return deleted;
  }

  private static boolean isDeletableFromEditor(AbstractElement_LIMO element) {
    return element instanceof Classifier_LIMO || element instanceof Relation_LIMO || element instanceof AssocLink_LIMO;
  }

  /** @param confirmer asks the user before elements are deleted in the model which take other things with them */
  void askBeforeDeleting(DeletionConfirmer confirmer) {
    deletionConfirmer = confirmer;
  }

  @Override
  public boolean confirmDelete(Set<String> ids) {
    confirmedDeletions = Set.of();
    List<AbstractElement_LIMO> targets = ids.stream().map(model::find).filter(StandaloneEditorHost::isDeletableFromEditor)
      .toList();
    if (targets.isEmpty()) {
      return true;
    }
    DeletionWarning warning = new ModelDeletion(model, targets, diagram).warning();
    if (warning != null && !deletionConfirmer.confirm(warning)) {
      return false;
    }
    confirmedDeletions = ids;
    return true;
  }

  @Override
  public boolean canHide() {
    return true;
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

  @Override
  public String source() {
    return translation.toEditor(projection().project(diagram.source.get()));
  }

  private ClassDiagramProjection projection() {
    return new ClassDiagramProjection(model);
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
