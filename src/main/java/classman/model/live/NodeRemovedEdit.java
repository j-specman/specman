package classman.model.live;

import classman.model.live.undo.Edit;

/** A node which was taken out of a package. */
class NodeRemovedEdit implements Edit {
  private final Package_LIMO parent;
  private final int index;
  private final Node_LIMO node;

  NodeRemovedEdit(Package_LIMO parent, int index, Node_LIMO node) {
    this.parent = parent;
    this.index = index;
    this.node = node;
  }

  @Override
  public void undo() {
    parent.insertInternal(index, node);
  }

  @Override
  public void redo() {
    parent.removeInternal(node);
  }
}
