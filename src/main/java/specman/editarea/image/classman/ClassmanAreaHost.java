package specman.editarea.image.classman;

import java.util.Locale;

import static specman.Specman.editor;

/** What every Classman diagram editor gets from Specman, whatever the form of the diagram: it reports its source to
 * the edit area, which records it as an undoable edit, and asks Specman's history for undo and redo. */
abstract class ClassmanAreaHost {
  private final ClassmanImageEditArea area;

  ClassmanAreaHost(ClassmanImageEditArea area) {
    this.area = area;
  }

  public void sourceChanged(String source) {
    area.changeSource(source);
  }

  public String source() {
    return area.getSource();
  }

  public void undo() {
    editor().getUndoManager().undo();
  }

  public void redo() {
    editor().getUndoManager().redo();
  }

  public Locale locale() {
    return Locale.getDefault();
  }
}
