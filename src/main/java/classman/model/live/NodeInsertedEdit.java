package classman.model.live;

import classman.model.live.undo.Edit;

/** A node which was inserted into a package. */
class NodeInsertedEdit implements Edit {
  private final Package_LIMO parent;
  private final int index;
  private final Node_LIMO node;

  NodeInsertedEdit(Package_LIMO parent, int index, Node_LIMO node) {
    this.parent = parent;
    this.index = index;
    this.node = node;
  }

  @Override
  public void undo() {
    parent.removeInternal(node);
  }

  @Override
  public void redo() {
    parent.insertInternal(index, node);
  }
}
