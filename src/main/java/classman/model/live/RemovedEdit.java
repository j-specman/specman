package classman.model.live;

import classman.model.live.undo.Edit;

/** An element which was taken out of a list. */
class RemovedEdit<E extends AbstractElement_LIMO> implements Edit {
  private final ElementList<E> list;
  private final int index;
  private final E element;

  RemovedEdit(ElementList<E> list, int index, E element) {
    this.list = list;
    this.index = index;
    this.element = element;
  }

  @Override
  public void undo() {
    list.insert(index, element);
  }

  @Override
  public void redo() {
    list.remove(element);
  }
}
