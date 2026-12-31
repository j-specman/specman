package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.diagram.common.editor.PaletteDragAdapter;
import classman.model.live.AbstractNode_LIMO;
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
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Makes the packages, classes and diagrams in the model tree a drag source. A press without Shift or Ctrl on one of
 * several selected nodes keeps all of them selected and takes them along, as the user expects of a selection to drag; a
 * press on another node takes only that one. While the mouse is dragged, a small window with the name follows it, and
 * while it is over the tree, the place where the nodes would be put is marked, see {@link NodeDropTargets}. Where the
 * mouse is released over the tree, the nodes are moved there; anywhere else the nodes and the screen point are reported.
 * A click on one of several selected nodes, without a drag, selects that one only, like a click does in other lists. The
 * selection which the tree makes while the mouse is dragged over it is put back after the drop.
 */
class TreeNodeDrag extends MouseAdapter {
  private static final int SELECTION_MODIFIERS = InputEvent.SHIFT_DOWN_MASK | InputEvent.CTRL_DOWN_MASK
    | InputEvent.META_DOWN_MASK;
  private static final String CANCEL_KEY = "cancelNodeDrag";

  private final ElementTree tree;
  private final Supplier<ModelTreeActions> actions;
  private final BiConsumer<List<AbstractNode_LIMO>, Point> droppedOutside;
  private final PaletteDragAdapter adapter = new PaletteDragAdapter(this::label, () -> null, this::drop, () -> { });
  private final DragAutoScroll autoScroll;
  private List<AbstractNode_LIMO> dragged = List.of();
  private AbstractNode_LIMO pressed;
  private boolean isSelectionKept;

  /** @param actions gives what the tree can do now, which changes with the model; null while there is nothing to do
   * @param droppedOutside is run with the nodes and the screen point where they were dropped, if that was not over the
   * tree */
  TreeNodeDrag(ElementTree tree, Supplier<ModelTreeActions> actions,
               BiConsumer<List<AbstractNode_LIMO>, Point> droppedOutside) {
    this.tree = tree;
    this.actions = actions;
    this.droppedOutside = droppedOutside;
    this.autoScroll = new DragAutoScroll(tree, this::showTarget);
    adapter.whenMoved(this::dragMoved);
    bindCancelKey();
    tree.addMouseListener(this);
    tree.addMouseMotionListener(this);
  }

  /** Esc ends the drag without moving anything. Without a drag the key does what it did before. */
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
    autoScroll.stop();
    adapter.cancel();
    tree.clearDropMark();
    selectAgain(dragged);
    dragged = List.of();
  }

  @Override
  public void mousePressed(MouseEvent e) {
    dragged = List.of();
    pressed = nodeAt(e.getPoint());
    if (pressed == null) {
      return;
    }
    boolean isSelectionChangeAsked = (e.getModifiersEx() & SELECTION_MODIFIERS) != 0;
    List<AbstractNode_LIMO> before = nodesOf(tree.selectionBeforePress());
    isSelectionKept = !isSelectionChangeAsked && before.size() > 1 && before.contains(pressed);
    if (isSelectionKept) {
      dragged = before;
      selectAgain(dragged);
    }
    else {
      List<AbstractNode_LIMO> selected = nodesOf(tree.getSelectionPaths());
      dragged = selected.contains(pressed) ? selected : List.of(pressed);
    }
    adapter.mousePressed(e);
  }

  @Override
  public void mouseDragged(MouseEvent e) {
    if (!dragged.isEmpty()) {
      adapter.mouseDragged(e);
    }
  }

  @Override
  public void mouseReleased(MouseEvent e) {
    if (dragged.isEmpty()) {
      return;
    }
    boolean wasDragging = adapter.isDragging();
    adapter.mouseReleased(e);
    if (isSelectionKept && !wasDragging) {
      selectAgain(List.of(pressed));
    }
    dragged = List.of();
  }

  private void dragMoved(Point screenPoint) {
    autoScroll.follow(screenPoint);
    showTarget(screenPoint);
  }

  private void showTarget(Point screenPoint) {
    NodeDropTarget target = targetAt(screenPoint);
    if (target == null) {
      tree.clearDropMark();
    }
    else {
      tree.showDropMark(target.mark(), target.isOutline());
    }
  }

  private void drop(Point screenPoint) {
    autoScroll.stop();
    tree.clearDropMark();
    selectAgain(dragged);
    if (!isOverTree(screenPoint)) {
      droppedOutside.accept(dragged, screenPoint);
      return;
    }
    NodeDropTarget target = targetAt(screenPoint);
    if (target != null) {
      actions.get().moveNodes(outermostInTreeOrder(dragged), target.parent(), target.before());
    }
  }

  private NodeDropTarget targetAt(Point screenPoint) {
    ModelTreeActions currentActions = actions.get();
    if (currentActions == null || !isOverTree(screenPoint)) {
      return null;
    }
    return currentActions.dropTargetAt(pointInTree(screenPoint), outermostInTreeOrder(dragged));
  }

  private boolean isOverTree(Point screenPoint) {
    return tree.getVisibleRect().contains(pointInTree(screenPoint));
  }

  private Point pointInTree(Point screenPoint) {
    Point inTree = new Point(screenPoint);
    SwingUtilities.convertPointFromScreen(inTree, tree);
    return inTree;
  }

  /** @return the nodes which are not inside another one of them, as the tree shows them from top to bottom, since what
   * lies in a moved package goes along with it */
  private List<AbstractNode_LIMO> outermostInTreeOrder(List<AbstractNode_LIMO> nodes) {
    List<AbstractNode_LIMO> outermost = new ArrayList<>();
    for (int row = 0; row < tree.getRowCount(); row++) {
      Object element = ((DefaultMutableTreeNode) tree.getPathForRow(row).getLastPathComponent()).getUserObject();
      if (nodes.contains(element) && !isInsideAnother((AbstractNode_LIMO) element, nodes)) {
        outermost.add((AbstractNode_LIMO) element);
      }
    }
    return outermost;
  }

  private static boolean isInsideAnother(AbstractNode_LIMO node, List<AbstractNode_LIMO> nodes) {
    for (AbstractNode_LIMO parent = node.parent(); parent != null; parent = parent.parent()) {
      if (nodes.contains(parent)) {
        return true;
      }
    }
    return false;
  }

  private String label() {
    return dragged.size() == 1 ? dragged.get(0).name.get() : AppTexts.draggedElements(dragged.size());
  }

  private AbstractNode_LIMO nodeAt(Point at) {
    TreePath path = tree.getPathForLocation(at.x, at.y);
    return path != null ? nodeOf(path) : null;
  }

  private static List<AbstractNode_LIMO> nodesOf(TreePath[] paths) {
    List<AbstractNode_LIMO> nodes = new ArrayList<>();
    if (paths != null) {
      for (TreePath path : paths) {
        AbstractNode_LIMO node = nodeOf(path);
        if (node != null) {
          nodes.add(node);
        }
      }
    }
    return nodes;
  }

  /** @return the package, class or diagram of the path, null for the root of the model and for all other rows */
  private static AbstractNode_LIMO nodeOf(TreePath path) {
    Object userObject = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
    return path.getPathCount() > 1 && userObject instanceof AbstractNode_LIMO node ? node : null;
  }

  private void selectAgain(List<AbstractNode_LIMO> nodes) {
    if (tree.getModel() instanceof ModelTreeModel treeModel) {
      TreePath[] paths = nodes.stream().map(treeModel::treeNodeOf).filter(node -> node != null)
        .map(node -> new TreePath(node.getPath())).toArray(TreePath[]::new);
      tree.setSelectionPaths(paths);
    }
  }
}
