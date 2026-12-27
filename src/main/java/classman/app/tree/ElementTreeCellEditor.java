package classman.app.tree;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellEditor;
import javax.swing.tree.DefaultTreeCellRenderer;
import java.util.EventObject;
import java.util.function.Consumer;

/** The editor for the names in the tree. It starts only when the code asks for it, by the menu or {@link DoubleClickRename},
 * and not by itself when the user clicks a selected node again and waits, which is what a
 * tree of Swing does otherwise and what surprises users here. A name which the {@link NameCheck} refuses isn't accepted:
 * the user is told why, and goes on typing. */
class ElementTreeCellEditor extends DefaultTreeCellEditor {
  private final JTree tree;
  private NameCheck nameCheck;
  private Consumer<String> problemReporter = problem -> { };

  ElementTreeCellEditor(JTree tree, DefaultTreeCellRenderer renderer) {
    super(tree, renderer);
    this.tree = tree;
  }

  void setNameCheck(NameCheck nameCheck, Consumer<String> problemReporter) {
    this.nameCheck = nameCheck;
    this.problemReporter = problemReporter;
  }

  @Override
  public boolean isCellEditable(EventObject event) {
    return event == null && super.isCellEditable(null);
  }

  @Override
  public boolean stopCellEditing() {
    String problem = problemOfTypedName();
    if (problem != null) {
      problemReporter.accept(problem);
      return false;
    }
    return super.stopCellEditing();
  }

  private String problemOfTypedName() {
    if (nameCheck == null || tree.getEditingPath() == null) {
      return null;
    }
    String name = String.valueOf(getCellEditorValue()).trim();
    if (name.isEmpty()) {
      return null;
    }
    Object edited = ((DefaultMutableTreeNode) tree.getEditingPath().getLastPathComponent()).getUserObject();
    return nameCheck.problemOf(edited, name);
  }
}
