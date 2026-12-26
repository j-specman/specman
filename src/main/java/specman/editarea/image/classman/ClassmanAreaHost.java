package specman.editarea.image.classman;

import classman.diagram.common.editor.EditorHost;
import specman.ChangeSet;

import java.util.Locale;

import static specman.ChangeSet.changeset;
import static specman.Specman.editor;

/** What every Classman diagram editor gets from Specman, whatever the kind of the diagram: it reports its source to
 * the edit area, which records it as an undoable edit, asks Specman's history for undo and redo, and tells which
 * change set it tracks. */
public class ClassmanAreaHost implements EditorHost {
  private final ClassmanImageEditArea area;

  public ClassmanAreaHost(ClassmanImageEditArea area) {
    this.area = area;
  }

  @Override
  public void sourceChanged(String source) {
    area.changeSource(source);
  }

  @Override
  public String source() {
    return area.getSource();
  }

  @Override
  public void undo() {
    editor().getUndoManager().undo();
  }

  @Override
  public void redo() {
    editor().getUndoManager().redo();
  }

  @Override
  public String trackedChangeSet() {
    return editor().aenderungenVerfolgen() ? changeset().name : null;
  }

  @Override
  public String currentChangeSet() {
    return changeset().name;
  }

  @Override
  public void trackChanges(boolean enabled) {
    editor().setChangeModeEnabled(enabled);
  }

  @Override
  public void chooseChangeSet(String name) {
    editor().updateChangeSet(ChangeSet.ALL.get(name));
  }

  @Override
  public Locale locale() {
    return Locale.getDefault();
  }
}
