package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.RelationText;
import classman.diagram.common.editor.PaletteDragAdapter;
import classman.model.live.Relation_LIMO;
import common.input.RunnableAction;

import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.BiConsumer;

/**
 * Makes a relation row in the model tree a drag source for the diagram editors. While the mouse is dragged, a small window
 * with the text of the relation follows it. Where the mouse is released over anything but the tree, the relation and the
 * screen point are reported. Over the tree nothing happens, since the order of the relations has no meaning.
 */
class RelationDrag extends MouseAdapter {
  private static final int SELECTION_MODIFIERS = InputEvent.SHIFT_DOWN_MASK | InputEvent.CTRL_DOWN_MASK
    | InputEvent.META_DOWN_MASK;
  private static final String CANCEL_KEY = "cancelRelationDrag";

  private final ElementTree tree;
  private final BiConsumer<Relation_LIMO, Point> droppedOutside;
  private final PaletteDragAdapter adapter = new PaletteDragAdapter(this::label, () -> null, this::drop, () -> { });
  private TreePath pressedPath;
  private Relation_LIMO dragged;

  /** @param droppedOutside is run with the relation and the screen point where it was dropped, if that was not over the
   * tree */
  RelationDrag(ElementTree tree, BiConsumer<Relation_LIMO, Point> droppedOutside) {
    this.tree = tree;
    this.droppedOutside = droppedOutside;
    tree.addMouseListener(this);
    tree.addMouseMotionListener(this);
    bindCancelKey();
  }

  /** Esc ends the drag without dropping anything. Without a drag the key does what it did before. */
  private void bindCancelKey() {
    KeyStroke escape = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0);
    Object previousKey = tree.getInputMap(JComponent.WHEN_FOCUSED).get(escape);
    Action previous = previousKey == null ? null : tree.getActionMap().get(previousKey);
    tree.getInputMap(JComponent.WHEN_FOCUSED).put(escape, CANCEL_KEY);
    tree.getActionMap().put(CANCEL_KEY, new RunnableAction(() -> {
      if (adapter.isDragging()) {
        cancelDrag();
      }
      else if (previous != null) {
        previous.actionPerformed(new ActionEvent(tree, ActionEvent.ACTION_PERFORMED, null));
      }
    }));
  }

  private void cancelDrag() {
    adapter.cancel();
    tree.setSelectionPath(pressedPath);
    dragged = null;
  }

  @Override
  public void mousePressed(MouseEvent e) {
    dragged = null;
    pressedPath = tree.getPathForLocation(e.getX(), e.getY());
    boolean isSelectionChangeAsked = (e.getModifiersEx() & SELECTION_MODIFIERS) != 0;
    if (pressedPath != null && !isSelectionChangeAsked && userObjectOf(pressedPath) instanceof Relation_LIMO relation) {
      dragged = relation;
      adapter.mousePressed(e);
    }
  }

  @Override
  public void mouseDragged(MouseEvent e) {
    if (dragged != null) {
      adapter.mouseDragged(e);
    }
  }

  @Override
  public void mouseReleased(MouseEvent e) {
    if (dragged == null) {
      return;
    }
    boolean wasDragging = adapter.isDragging();
    adapter.mouseReleased(e);
    if (wasDragging) {
      tree.setSelectionPath(pressedPath);
    }
    dragged = null;
  }

  private void drop(Point screenPoint) {
    Point inTree = new Point(screenPoint);
    SwingUtilities.convertPointFromScreen(inTree, tree);
    if (!tree.getVisibleRect().contains(inTree)) {
      droppedOutside.accept(dragged, screenPoint);
    }
  }

  private String label() {
    return RelationText.of(dragged);
  }

  private static Object userObjectOf(TreePath path) {
    return ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
  }
}
