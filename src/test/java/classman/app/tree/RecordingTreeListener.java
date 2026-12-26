package classman.app.tree;

import javax.swing.event.TreeModelEvent;
import javax.swing.event.TreeModelListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Remembers what a tree model tells, as short texts: {@code CHANGED Kunde}, {@code INSERTED Kunde in Core at [1]},
 * {@code REMOVED Kunde in Core at [0]}. */
class RecordingTreeListener implements TreeModelListener {
  final List<String> events = new ArrayList<>();

  @Override
  public void treeNodesChanged(TreeModelEvent e) {
    Object changed = e.getChildren() == null ? e.getTreePath().getLastPathComponent() : e.getChildren()[0];
    events.add("CHANGED " + ElementTreeCellRenderer.textOf(changed));
  }

  @Override
  public void treeNodesInserted(TreeModelEvent e) {
    events.add("INSERTED " + childAndPlace(e));
  }

  @Override
  public void treeNodesRemoved(TreeModelEvent e) {
    events.add("REMOVED " + childAndPlace(e));
  }

  @Override
  public void treeStructureChanged(TreeModelEvent e) {
    events.add("STRUCTURE");
  }

  private static String childAndPlace(TreeModelEvent e) {
    return ElementTreeCellRenderer.textOf(e.getChildren()[0]) + " in "
      + ElementTreeCellRenderer.textOf(e.getTreePath().getLastPathComponent()) + " at " + Arrays.toString(e.getChildIndices());
  }
}
