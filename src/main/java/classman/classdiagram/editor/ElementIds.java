package classman.classdiagram.editor;

import classman.classdiagram.model.v001.ElementId_V001;

import java.util.Random;
import java.util.Set;

/** Makes up the IDs of new diagram elements, see {@link ElementId_V001}. */
public class ElementIds {
  private final Random random;

  public ElementIds(Random random) {
    this.random = random;
  }

  public String newIdNotIn(Set<String> taken) {
    String id;
    do {
      id = ElementId_V001.random(random);
    }
    while (taken.contains(id));
    return id;
  }
}
