package classman.app.tree;

import classman.diagram.common.editor.AbstractEditorPalette;
import classman.diagram.common.render.ChangePalette;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Relation_LIMO;

import javax.swing.JLabel;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.UIManager;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.TreePath;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/** A tree of elements of the live model, whose nodes are shown, and edited if the tree is editable, by their names. The
 * members of a class and its relations can't be edited in the tree yet. */
public class ElementTree extends JTree {
  private TreePath[] selectionBeforePress = new TreePath[0];
  private Point lastPress;
  private Rectangle dropMark;
  private boolean isDropMarkOutline;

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

  /** Makes the tree show the change marks of its elements.
   * @param marks says what to show, null for no marks
   * @param palette gives the colors of the change sets */
  public void showMarks(TreeMarks marks, ChangePalette palette) {
    ((ElementTreeCellRenderer) getCellRenderer()).showMarks(marks, palette);
    repaint();
  }

  /** Makes the tree refuse names which the check doesn't allow. Only for a tree which is editable.
   * @param problemReporter tells the user what is wrong with a name */
  public void setNameCheck(NameCheck nameCheck, Consumer<String> problemReporter) {
    ((ElementTreeCellEditor) getCellEditor()).setNameCheck(nameCheck, problemReporter);
  }

  /** The tree has changed its selection when the press reaches the listeners which were added later, so the selection
   * as it was before is kept here. */
  @Override
  protected void processMouseEvent(MouseEvent e) {
    if (e.getID() == MouseEvent.MOUSE_PRESSED) {
      TreePath[] selected = getSelectionPaths();
      selectionBeforePress = selected == null ? new TreePath[0] : selected;
      lastPress = e.getPoint();
    }
    super.processMouseEvent(e);
  }

  /** @return whether the point is on the icon in front of the name of a row, and not on the name, false for a row
   * without such an icon or where there is no row */
  public boolean isOnIconAt(Point point) {
    TreePath path = getPathForLocation(point.x, point.y);
    if (path == null) {
      return false;
    }
    Object node = path.getLastPathComponent();
    Component row = getCellRenderer().getTreeCellRendererComponent(this, node, false, isExpanded(path),
      getModel().isLeaf(node), getRowForPath(path), false);
    if (!(row instanceof JLabel label) || label.getIcon() == null) {
      return false;
    }
    int iconEnd = getPathBounds(path).x + label.getInsets().left + label.getIcon().getIconWidth() + label.getIconTextGap() / 2;
    return point.x < iconEnd;
  }

  /** @return the selected paths as they were when the mouse was last pressed, before the press changed them */
  public TreePath[] selectionBeforePress() {
    return selectionBeforePress.clone();
  }

  /** @return the path of the row on which the mouse was pressed last, null if there was none. It is known when the tree
   * asks whether a drag may start, which is before the press has selected the row. */
  public TreePath pathAtLastPress() {
    return lastPress == null ? null : getPathForLocation(lastPress.x, lastPress.y);
  }

  /** Shows where something which is dragged over the tree would be put, instead of the mark which was shown before.
   * @param area the line between two rows, or the row of the node which the thing would be put into
   * @param isOutline true to frame the area, false to fill it */
  public void showDropMark(Rectangle area, boolean isOutline) {
    clearDropMark();
    dropMark = area;
    isDropMarkOutline = isOutline;
    repaintMark(area);
  }

  /** Takes the mark of the place where something would be put away. */
  public void clearDropMark() {
    Rectangle old = dropMark;
    dropMark = null;
    if (old != null) {
      repaintMark(old);
    }
  }

  private void repaintMark(Rectangle area) {
    repaint(area.x - 1, area.y - 1, area.width + 2, area.height + 2);
  }

  @Override
  protected void paintComponent(Graphics g) {
    super.paintComponent(g);
    if (dropMark != null) {
      g.setColor(UIManager.getColor("Tree.selectionBackground"));
      if (isDropMarkOutline) {
        g.drawRect(dropMark.x, dropMark.y, dropMark.width - 1, dropMark.height - 1);
      }
      else {
        g.fillRect(dropMark.x, dropMark.y, dropMark.width, dropMark.height);
      }
    }
  }

  @Override
  public boolean isPathEditable(TreePath path) {
    // A string is the title of the profile, which no element stands for and which has no name to change.
    Object element = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
    return super.isPathEditable(path)
      && !(element instanceof AbstractMember_LIMO || element instanceof Relation_LIMO || element instanceof String);
  }

  @Override
  public String convertValueToText(Object value, boolean selected, boolean expanded, boolean leaf, int row,
                                   boolean hasFocus) {
    return ElementTreeCellRenderer.textOf(value);
  }
}
