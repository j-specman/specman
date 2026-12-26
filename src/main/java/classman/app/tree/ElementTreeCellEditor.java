package classman.app.tree;

import javax.swing.JTree;
import javax.swing.tree.DefaultTreeCellEditor;
import javax.swing.tree.DefaultTreeCellRenderer;
import java.util.EventObject;

/** The editor for the names in the tree. It starts only when the code asks for it, by the menu or {@link DoubleClickRename},
 * and not by itself when the user clicks a selected node again and waits, which is what a
 * tree of Swing does otherwise and what surprises users here. */
class ElementTreeCellEditor extends DefaultTreeCellEditor {
  ElementTreeCellEditor(JTree tree, DefaultTreeCellRenderer renderer) {
    super(tree, renderer);
  }

  @Override
  public boolean isCellEditable(EventObject event) {
    return event == null && super.isCellEditable(null);
  }
}
