package classman.diagram.common.editor;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/** The base of the hosts a kind of diagram makes from the general host: it passes on everything which every diagram
 * editor gets, so that the subclass adds only what its kind needs. */
public abstract class DelegatingEditorHost implements EditorHost {
  private final EditorHost base;

  protected DelegatingEditorHost(EditorHost base) {
    this.base = base;
  }

  @Override
  public void sourceChanged(String source) {
    base.sourceChanged(source);
  }

  @Override
  public String source() {
    return base.source();
  }

  @Override
  public void undo() {
    base.undo();
  }

  @Override
  public void redo() {
    base.redo();
  }

  @Override
  public boolean isUndoGlobal() {
    return base.isUndoGlobal();
  }

  @Override
  public boolean canUndo() {
    return base.canUndo();
  }

  @Override
  public boolean canRedo() {
    return base.canRedo();
  }

  @Override
  public String trackedChangeSet() {
    return base.trackedChangeSet();
  }

  @Override
  public String currentChangeSet() {
    return base.currentChangeSet();
  }

  @Override
  public void trackChanges(boolean enabled) {
    base.trackChanges(enabled);
  }

  @Override
  public void chooseChangeSet(String name) {
    base.chooseChangeSet(name);
  }

  @Override
  public void whenTrackingChanged(Runnable refresh) {
    base.whenTrackingChanged(refresh);
  }

  @Override
  public Locale locale() {
    return base.locale();
  }

  @Override
  public boolean confirmDelete(Set<String> ids) {
    return base.confirmDelete(ids);
  }

  @Override
  public boolean canHide() {
    return base.canHide();
  }

  @Override
  public boolean canShowInModel() {
    return base.canShowInModel();
  }

  @Override
  public List<HostClass> classes() {
    return base.classes();
  }

  @Override
  public void showInModel(String id) {
    base.showInModel(id);
  }

  @Override
  public boolean knowsDiagram(String id) {
    return base.knowsDiagram(id);
  }

  @Override
  public boolean canOpenDiagram(String id) {
    return base.canOpenDiagram(id);
  }

  @Override
  public void openDiagram(String id) {
    base.openDiagram(id);
  }

  @Override
  public boolean canShowConfigInModel(String name) {
    return base.canShowConfigInModel(name);
  }

  @Override
  public void showConfigInModel(String name) {
    base.showConfigInModel(name);
  }
}
