package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Whether a group of messages, and the fragments which move with it as a whole, which has been put at another place (a jump over what stood in its way) has room there
 * without anything else having to give way: no other row moved, no bar of someone else was made longer, the group stands
 * where it was put, and each end of a message hangs at the bar it names, and at none which it doesn't name. Takes the
 * state of the model before the jump, and is asked after it.
 */
final class JumpFit {
  /** What a y or an arrow end may be off by and still count as the same place. */
  private static final double TOLERANCE = 1;
  private final SequenceDiagramModel_V001 model;
  private final Set<MessageModel_V001> group;
  private final Predicate<EventModel_V001> isMovingAlong;
  private final Map<EventModel_V001, Integer> ysBefore = new IdentityHashMap<>();
  private final Map<ActivationModel_V001, Integer> extensionsBefore = new IdentityHashMap<>();

  /** @param model the model before the jump, settled
   * @param isMovingAlong true for the rows besides the messages of the group which are put at a place of their own with
   * it: the fragments which move as a whole */
  JumpFit(SequenceDiagramModel_V001 model, Set<MessageModel_V001> group, Predicate<EventModel_V001> isMovingAlong) {
    this.model = model;
    this.group = group;
    this.isMovingAlong = isMovingAlong;
    model.rows().forEach(row -> ysBefore.put(row, row.y));
    model.activations().forEach(activation -> extensionsBefore.put(activation, activation.extension));
  }

  /** @param wanted the place of each message of the group, and of each fragment which moves as a whole, which the jump
   * asked for
   * @param layout the layout of the model after the jump */
  boolean isFitAfter(Map<EventModel_V001, Double> wanted, SequenceDiagramLayout layout) {
    return isGroupWhereWanted(wanted) && isRestUntouched() && areEndsAtTheirBars(layout);
  }

  private boolean isGroupWhereWanted(Map<EventModel_V001, Double> wanted) {
    for (MessageModel_V001 message : group) {
      if (message.y == null || Math.abs(message.y - wanted.get(message)) > TOLERANCE) {
        return false;
      }
    }
    for (Map.Entry<EventModel_V001, Double> entry : wanted.entrySet()) {
      if (entry.getKey() instanceof FragmentModel_V001 fragment
          && (fragment.y == null || Math.abs(fragment.y - entry.getValue()) > TOLERANCE)) {
        return false;
      }
    }
    return true;
  }

  /** @return true if no row outside of the group has another y, and no bar which the group doesn't own is longer or shorter */
  private boolean isRestUntouched() {
    for (EventModel_V001 row : model.rows()) {
      if (!(row instanceof MessageModel_V001 message && group.contains(message)) && !isMovingAlong.test(row)
          && !Objects.equals(ysBefore.get(row), row.y)) {
        return false;
      }
    }
    for (ActivationModel_V001 activation : model.activations()) {
      if (!isOwnedByGroup(activation) && extensionsBefore.get(activation) != activation.extension) {
        return false;
      }
    }
    return true;
  }

  private boolean areEndsAtTheirBars(SequenceDiagramLayout layout) {
    for (MessageModel_V001 message : group) {
      for (boolean atStart : new boolean[] {true, false}) {
        String lifelineId = atStart ? message.fromId : message.toId;
        if (lifelineId != null && !isEndAtItsBars(layout, message, atStart, lifelineId)) {
          return false;
        }
      }
    }
    return true;
  }

  /** @return true if the bars of other owners which cover the end are exactly those which the message names on that
   * lifeline (a self message names the bar it leaves and the bar it arrives at), and the named bar of another owner covers
   * the end */
  private boolean isEndAtItsBars(SequenceDiagramLayout layout, MessageModel_V001 message, boolean atStart,
                                 String lifelineId) {
    double y = layout.areaOf(message).yOf(atStart);
    Set<String> named = new HashSet<>();
    addNamedOn(named, message.fromId, message.fromActivationId, lifelineId);
    addNamedOn(named, message.toId, message.toActivationId, lifelineId);
    Map<String, Boolean> covering = new HashMap<>();
    for (ActivationArea area : layout.activationAreas) {
      if (area.activation.lifelineId.equals(lifelineId) && !isOwnedByGroup(area.activation)) {
        boolean isCovering = area.bar.getY() - TOLERANCE <= y && y <= area.bar.getMaxY() + TOLERANCE;
        covering.put(area.activation.id, isCovering);
        if (isCovering && !named.contains(area.activation.id)) {
          return false;
        }
      }
    }
    String namedAtEnd = atStart ? message.fromActivationId : message.toActivationId;
    return namedAtEnd == null || !covering.containsKey(namedAtEnd) || covering.get(namedAtEnd);
  }

  private static void addNamedOn(Set<String> named, String endLifelineId, String activationId, String lifelineId) {
    if (activationId != null && lifelineId.equals(endLifelineId)) {
      named.add(activationId);
    }
  }

  /** @return true if a message of the group starts the activation: it moves with the group */
  private boolean isOwnedByGroup(ActivationModel_V001 activation) {
    return group.stream().anyMatch(message -> message.id != null && message.id.equals(activation.fromId));
  }
}
