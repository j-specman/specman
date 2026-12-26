package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.diagram.common.editor.PaletteDragAdapter;
import classman.model.live.Classifier_LIMO;

import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.Point;
import java.awt.event.InputEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Makes the classes in the model tree a drag source. A press without Shift or Ctrl on one of several selected classes
 * keeps all of them selected and takes them along, as the user expects of a selection to drag; a press on another class
 * takes only that one. While the mouse is dragged, a small window with the name follows it, and where the mouse is
 * released, the classes and the screen point are reported. A click on one of several selected classes, without a drag,
 * selects that one only, like a click does in other lists. The selection which the tree makes while the mouse is dragged
 * over it is put back after the drop.
 */
class TreeClassDrag extends MouseAdapter {
  private static final int SELECTION_MODIFIERS = InputEvent.SHIFT_DOWN_MASK | InputEvent.CTRL_DOWN_MASK
    | InputEvent.META_DOWN_MASK;

  private final ElementTree tree;
  private final BiConsumer<List<Classifier_LIMO>, Point> dropped;
  private final PaletteDragAdapter adapter = new PaletteDragAdapter(this::label, () -> null, this::drop, () -> { });
  private List<Classifier_LIMO> dragged = List.of();
  private Classifier_LIMO pressed;
  private boolean isSelectionKept;

  /** @param dropped is run with the classes and the screen point where they were dropped */
  TreeClassDrag(ElementTree tree, BiConsumer<List<Classifier_LIMO>, Point> dropped) {
    this.tree = tree;
    this.dropped = dropped;
    tree.addMouseListener(this);
    tree.addMouseMotionListener(this);
  }

  @Override
  public void mousePressed(MouseEvent e) {
    dragged = List.of();
    pressed = classAt(e.getPoint());
    if (pressed == null) {
      return;
    }
    boolean isSelectionChangeAsked = (e.getModifiersEx() & SELECTION_MODIFIERS) != 0;
    List<Classifier_LIMO> before = classesOf(tree.selectionBeforePress());
    isSelectionKept = !isSelectionChangeAsked && before.size() > 1 && before.contains(pressed);
    if (isSelectionKept) {
      dragged = before;
      selectAgain(dragged);
    }
    else {
      List<Classifier_LIMO> selected = classesOf(tree.getSelectionPaths());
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

  private void drop(Point screenPoint) {
    selectAgain(dragged);
    dropped.accept(dragged, screenPoint);
  }

  private String label() {
    return dragged.size() == 1 ? dragged.get(0).name.get() : AppTexts.draggedClasses(dragged.size());
  }

  private Classifier_LIMO classAt(Point at) {
    TreePath path = tree.getPathForLocation(at.x, at.y);
    return path != null && userObjectOf(path) instanceof Classifier_LIMO classifier ? classifier : null;
  }

  private static List<Classifier_LIMO> classesOf(TreePath[] paths) {
    List<Classifier_LIMO> classes = new ArrayList<>();
    if (paths != null) {
      for (TreePath path : paths) {
        if (userObjectOf(path) instanceof Classifier_LIMO classifier) {
          classes.add(classifier);
        }
      }
    }
    return classes;
  }

  private void selectAgain(List<Classifier_LIMO> classes) {
    if (tree.getModel() instanceof ModelTreeModel treeModel) {
      TreePath[] paths = classes.stream().map(treeModel::treeNodeOf).filter(node -> node != null)
        .map(node -> new TreePath(node.getPath())).toArray(TreePath[]::new);
      tree.setSelectionPaths(paths);
    }
  }

  private static Object userObjectOf(TreePath path) {
    return ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
  }
}
