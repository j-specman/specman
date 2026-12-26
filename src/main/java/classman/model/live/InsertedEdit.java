package classman.model.live;

import classman.model.live.undo.Edit;

/** An element which was inserted into a list. */
class InsertedEdit<E extends AbstractElement_LIMO> implements Edit {
  private final ElementList<E> list;
  private final int index;
  private final E element;

  InsertedEdit(ElementList<E> list, int index, E element) {
    this.list = list;
    this.index = index;
    this.element = element;
  }

  @Override
  public void undo() {
    list.remove(element);
  }

  @Override
  public void redo() {
    list.insert(index, element);
  }
}
