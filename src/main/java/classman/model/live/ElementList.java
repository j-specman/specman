package classman.model.live;

import classman.model.live.event.ModelChange;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * An ordered list of elements which lie in a container: the nodes of a package, the members of a class, or the
 * stereotypes, relations and links of the model. It sets the container of its elements, keeps the ID index of the model up
 * to date, and tells what is inserted or taken out. It does not record edits, the model does.
 */
class ElementList<E extends AbstractElement_LIMO> {
  private final ClassmanModel_LIMO model;
  /** Null for the lists of the model itself. */
  private final AbstractElement_LIMO container;
  private final List<E> items = new ArrayList<>();

  ElementList(ClassmanModel_LIMO model, AbstractElement_LIMO container) {
    this.model = model;
    this.container = container;
  }

  List<E> items() {
    return Collections.unmodifiableList(items);
  }

  int indexOf(E element) {
    return items.indexOf(element);
  }

  int size() {
    return items.size();
  }

  void insert(int index, E element) {
    items.add(index, element);
    element.setContainer(container);
    model.register(element);
    model.fire(ModelChange.added(element, container, index));
  }

  void remove(E element) {
    int index = items.indexOf(element);
    items.remove(index);
    element.setContainer(null);
    model.unregister(element);
    model.fire(ModelChange.removed(element, container, index));
  }
}
