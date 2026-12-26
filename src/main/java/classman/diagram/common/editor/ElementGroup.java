package classman.diagram.common.editor;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** The elements of a diagram which are selected together, in the order in which they were put in. */
public class ElementGroup<T> {
  private final Set<T> members = new LinkedHashSet<>();

  public boolean isEmpty() { return members.isEmpty(); }

  public boolean contains(T element) { return members.contains(element); }

  public List<T> members() { return List.copyOf(members); }

  public void replace(Collection<? extends T> elements) {
    members.clear();
    members.addAll(elements);
  }

  public void clear() { members.clear(); }

  public void retain(Predicate<T> keep) { members.removeIf(element -> !keep.test(element)); }
}
