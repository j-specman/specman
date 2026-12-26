package classman.app.tree;

import classman.diagram.common.editor.AbstractEditorPalette;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Relation_LIMO;

import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.TreePath;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

/** A tree of elements of the live model, whose nodes are shown, and edited if the tree is editable, by their names. The
 * members of a class and its relations can't be edited in the tree yet. */
public class ElementTree extends JTree {
  private TreePath[] selectionBeforePress = new TreePath[0];

  /** @param editable true if the user can rename the nodes in place, which a double click and the menu start */
  public ElementTree(boolean editable) {
    setCellRenderer(new ElementTreeCellRenderer());
    setShowsRootHandles(true);
    setEditable(editable);
    setInvokesStopCellEditing(true);
    if (editable) {
      setCellEditor(new ElementTreeCellEditor(this, (DefaultTreeCellRenderer) getCellRenderer()));
      setToggleClickCount(0);
      addMouseListener(new DoubleClickRename(this));
      getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "none");
    }
    setFont(getFont().deriveFont(getFont().getSize2D() * AbstractEditorPalette.TEXT_SCALE));
    setRowHeight(0);
  }

  /** The tree has changed its selection when the press reaches the listeners which were added later, so the selection
   * as it was before is kept here. */
  @Override
  protected void processMouseEvent(MouseEvent e) {
    if (e.getID() == MouseEvent.MOUSE_PRESSED) {
      TreePath[] selected = getSelectionPaths();
      selectionBeforePress = selected == null ? new TreePath[0] : selected;
    }
    super.processMouseEvent(e);
  }

  /** @return the selected paths as they were when the mouse was last pressed, before the press changed them */
  public TreePath[] selectionBeforePress() {
    return selectionBeforePress.clone();
  }

  @Override
  public boolean isPathEditable(TreePath path) {
    Object element = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
    return super.isPathEditable(path) && !(element instanceof AbstractMember_LIMO || element instanceof Relation_LIMO);
  }

  @Override
  public String convertValueToText(Object value, boolean selected, boolean expanded, boolean leaf, int row,
                                   boolean hasFocus) {
    return ElementTreeCellRenderer.textOf(value);
  }
}
