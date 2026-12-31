package classman.app;

import classman.diagram.common.model.v001.change.TextSlot_V001;
import classman.diagram.common.model.v001.change.TextTracking_V001;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;

/**
 * What the model tree does to the model while changes are tracked: a new element is marked as added, a new name is a
 * change of the name with the old one as backup, and a deleted element is marked as removed instead of going, with
 * everything which would go with it, see {@link ModelDeletion#markAsRemoved}. The rules are those of Specman and of the
 * diagram editors: an element which a change set has added is deleted for real, one which is removed already stays as it
 * is, and what lies in an added or removed element is changed without a mark. Without tracking nothing is marked.
 */
final class TrackedModelEdits {
  private final ClassmanModel_LIMO model;

  TrackedModelEdits(ClassmanModel_LIMO model) {
    this.model = model;
  }

  /** @return the change set whose marks are written, null if changes are not tracked */
  String trackedChangeSet() {
    return model.settings().trackedChangeSet();
  }

  /** Marks the element which the user has just made as added, if changes are tracked. */
  void markAdded(AbstractElement_LIMO created) {
    String changeSet = trackedChangeSet();
    if (changeSet != null) {
      created.change.set(new ChangeModel_V001(ChangeType_V001.ADDED, changeSet));
    }
  }

  /** Gives the node the name: as a change of the change set while changes are tracked, else as a plain new name. */
  void rename(AbstractNode_LIMO node, String newName) {
    TextSlot_V001 name = TextSlot_V001.mandatory(node.name::get, node.name::set, node.nameChange::get,
      node.nameChange::set);
    model.compose(() -> TextTracking_V001.set(name, newName, trackedChangeSet(), node.change.get() == null));
  }

  /** @return whether deleting the element means marking it as removed, which it does while changes are tracked unless a
   * change set has added the element, which then goes for real */
  boolean marksInsteadOfDeleting(AbstractElement_LIMO element) {
    return trackedChangeSet() != null && !isAdded(element);
  }

  /** @return whether a change set has marked the element as removed already */
  boolean isRemoved(AbstractElement_LIMO element) {
    ChangeModel_V001 mark = element.change.get();
    return mark != null && mark.type == ChangeType_V001.REMOVED;
  }

  private static boolean isAdded(AbstractElement_LIMO element) {
    ChangeModel_V001 mark = element.change.get();
    return mark != null && mark.type == ChangeType_V001.ADDED;
  }
}
