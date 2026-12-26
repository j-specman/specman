package classman.model.live;

import classman.model.live.event.ModelChange;
import classman.model.live.event.ModelListener;

import java.util.ArrayList;
import java.util.List;

/** Remembers the bundles of changes which it is told, as short texts: {@code CHANGED name of Kunde},
 * {@code ADDED Kunde in Core at 1}, {@code REMOVED Kunde in Core at 0}. */
class RecordingListener implements ModelListener {
  final List<List<String>> bundles = new ArrayList<>();

  @Override
  public void modelChanged(List<ModelChange> changes) {
    List<String> texts = new ArrayList<>();
    for (ModelChange change : changes) {
      texts.add(text(change));
    }
    bundles.add(texts);
  }

  void clear() {
    bundles.clear();
  }

  private static String text(ModelChange change) {
    String element = nameOf(change.element());
    switch (change.type()) {
      case CHANGED:
        return "CHANGED " + change.property().name() + " of " + element;
      case ADDED:
        return "ADDED " + element + " in " + parentName(change) + " at " + change.index();
      default:
        return "REMOVED " + element + " in " + parentName(change) + " at " + change.index();
    }
  }

  private static String parentName(ModelChange change) {
    return change.parent() == null ? "model" : nameOf(change.parent());
  }

  private static String nameOf(AbstractElement_LIMO element) {
    if (element instanceof AbstractNode_LIMO node) {
      return node.name.get();
    }
    if (element instanceof AbstractMember_LIMO member) {
      return member.name.get();
    }
    if (element instanceof Stereotype_LIMO stereotype) {
      return stereotype.name.get();
    }
    return element.getClass().getSimpleName();
  }
}
