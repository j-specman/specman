package classman.app.tree;

import javax.swing.DefaultCellEditor;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.text.AbstractDocument;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellEditor;
import javax.swing.tree.DefaultTreeCellRenderer;
import java.awt.Component;
import java.awt.event.ActionListener;
import java.util.EventObject;
import java.util.function.Consumer;

/** The editor for the names in the tree. It starts only when the code asks for it, by the menu or {@link DoubleClickRename},
 * and not by itself when the user clicks a selected node again and waits, which is what a
 * tree of Swing does otherwise and what surprises users here. The {@link NameCheck} keeps characters out which no name has
 * while the user types, and a name which it refuses isn't accepted, whether the user presses Enter or leaves the field:
 * the user is told why, and goes on typing. */
class ElementTreeCellEditor extends DefaultTreeCellEditor {
  private final JTree tree;
  private NameCheck nameCheck;
  private Consumer<String> problemReporter = problem -> { };
  private boolean isStarting;

  ElementTreeCellEditor(JTree tree, DefaultTreeCellRenderer renderer) {
    super(tree, renderer);
    this.tree = tree;
    if (realEditor instanceof DefaultCellEditor cellEditor && cellEditor.getComponent() instanceof JTextField field) {
      routeEnterThroughCheck(field);
      ((AbstractDocument) field.getDocument()).setDocumentFilter(new TypingFilter(this::mayBeTyped));
    }
  }

  /** The editor of Swing ends the editing at Enter by itself, which would skip the check of the name. */
  private void routeEnterThroughCheck(JTextField field) {
    for (ActionListener listener : field.getActionListeners()) {
      field.removeActionListener(listener);
    }
    field.addActionListener(e -> stopCellEditing());
  }

  /** The name the editor starts with is shown as it is, so that a name which is not allowed can be corrected. */
  private boolean mayBeTyped(String text) {
    return isStarting || nameCheck == null || nameCheck.allowsTyping(editedObject(), text);
  }

  /** @return the element the field edits, null if the tree has no editing going on */
  private Object editedObject() {
    return tree.getEditingPath() == null ? null
      : ((DefaultMutableTreeNode) tree.getEditingPath().getLastPathComponent()).getUserObject();
  }

  void setNameCheck(NameCheck nameCheck, Consumer<String> problemReporter) {
    this.nameCheck = nameCheck;
    this.problemReporter = problemReporter;
  }

  @Override
  public Component getTreeCellEditorComponent(JTree tree, Object value, boolean isSelected, boolean expanded,
                                              boolean leaf, int row) {
    isStarting = true;
    try {
      return super.getTreeCellEditorComponent(tree, value, isSelected, expanded, leaf, row);
    }
    finally {
      isStarting = false;
    }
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
    return nameCheck.problemOf(editedObject(), name);
  }
}
