package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.ElementIds;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

/** Gives the activations which the editor adds to the diagram an ID which nothing else has, and the change mark of the
 * change set which is tracked. */
final class NewBars {
  private final ElementIds ids;
  private final Supplier<Set<String>> takenIds;
  private final String changeSet;
  private final Set<String> given = new HashSet<>();

  /** @param takenIds the IDs the diagram uses now
   * @param changeSet the change set which tracks the changes, null if none does */
  NewBars(ElementIds ids, Supplier<Set<String>> takenIds, String changeSet) {
    this.ids = ids;
    this.takenIds = takenIds;
    this.changeSet = changeSet;
  }

  /** Gives the activation its ID and, while changes are tracked, marks it as added. */
  void prepare(ActivationModel_V001 activation) {
    Set<String> taken = new HashSet<>(takenIds.get());
    taken.addAll(given);
    activation.id = ids.newIdNotIn(taken);
    given.add(activation.id);
    if (changeSet != null) {
      activation.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
    }
  }
}
