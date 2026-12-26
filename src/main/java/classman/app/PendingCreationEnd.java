package classman.app;

import classman.app.tree.ModelTreeModel;

import javax.swing.SwingUtilities;
import javax.swing.event.CellEditorListener;
import javax.swing.event.ChangeEvent;
import javax.swing.tree.TreeCellEditor;

/** Takes the place of a new element out of the tree when the user gives up typing its name. With a name, even none,
 * the tree takes it out itself, see {@link ModelTreeModel#valueForPathChanged}. The listener leaves the editor after that. */
class PendingCreationEnd implements CellEditorListener {
  private final TreeCellEditor editor;
  private final ModelTreeModel treeModel;

  PendingCreationEnd(TreeCellEditor editor, ModelTreeModel treeModel) {
    this.editor = editor;
    this.treeModel = treeModel;
  }

  @Override
  public void editingStopped(ChangeEvent e) {
    editor.removeCellEditorListener(this);
  }

  /** The place is taken out when the editor is done with its own work, which includes asking the tree. */
  @Override
  public void editingCanceled(ChangeEvent e) {
    editor.removeCellEditorListener(this);
    SwingUtilities.invokeLater(treeModel::removePending);
  }
}
