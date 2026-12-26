package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import static classman.diagram.common.render.DiagramStyle.ARROW_HALF_WIDTH;

/** What stands in the way of a group of messages which is pulled down, in the order of the way: the bottom of a bar which a
 * message of the group hangs at (and which doesn't move along), and the events on a lifeline of each message of the
 * group. They are the places where the order on a lifeline or the link to a bar would change (rules 10 and 11 of the
 * editor specification). A barrier which starts before the one in front of it ends is one with it: the end message of a
 * bar stands at the bottom of the bar, and tearing through one is tearing through both. Self messages can't be torn
 * through anything, they are held by walls, as is everything which stands before the end of a lifeline. */
final class Barriers {
  /** How far beyond the place where it is held a message is pulled to tear it off a bar: about the way over the text and
   * the line of another message and a bit more (the user wanted it to be a good stretch). */
  private static final double BAR_TEAR_DISTANCE = 10 * ARROW_HALF_WIDTH;

  private Barriers() {
  }

  /** @return the barriers in the way of the group, nearest first */
  static List<Barrier> below(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, Set<MessageModel_V001> group) {
    EventPlaces places = new EventPlaces(layout);
    Set<String> movingIds = idsOf(group);
    List<Barrier> found = new ArrayList<>();
    for (MessageArea area : layout.messageAreas) {
      MessageModel_V001 message = area.message;
      if (!group.contains(message)) {
        continue;
      }
      double bottom = Math.max(area.arrowY, area.arrivalY);
      for (boolean atStart : new boolean[] {true, false}) {
        addBarOfEnd(found, layout, area, atStart, movingIds);
        String lifelineId = atStart ? message.fromId : message.toId;
        if (lifelineId != null) {
          addNextEvent(found, model, layout, places, group, message, bottom, lifelineId);
        }
      }
    }
    return merged(found);
  }

  private static void addBarOfEnd(List<Barrier> found, SequenceDiagramLayout layout, MessageArea area, boolean atStart,
                                  Set<String> movingIds) {
    MessageModel_V001 message = area.message;
    ActivationArea bar = HangingBars.barOfEnd(layout, message, atStart);
    if (bar == null || movingIds.contains(bar.activation.fromId)) {
      return;
    }
    double y = area.yOf(atStart);
    double stopAt = Math.max(0, bar.bar.getMaxY() - ActivationArea.NESTING_GAP - y - nestedDepthBelow(layout, message, y));
    double beyond = bar.bar.getMaxY() + ActivationArea.NESTING_GAP - y;
    found.add(new Barrier(stopAt, stopAt + BAR_TEAR_DISTANCE, stopAt, Math.max(beyond, stopAt), Set.of(),
      List.of(new ReleasedEnd(message, atStart)), message.isSelf()));
  }

  /** @return how far the bar which the message starts reaches below the arrow at y, 0 if it starts none: a self message
   * which goes down takes that bar with it, and the bar it leaves has to hold it, see {@link SelfCallNesting} */
  private static double nestedDepthBelow(SequenceDiagramLayout layout, MessageModel_V001 message, double y) {
    if (!message.isSelf()) {
      return 0;
    }
    for (ActivationArea started : layout.activationAreas) {
      if (message.id != null && message.id.equals(started.activation.fromId)) {
        return Math.max(0, started.bar.getMaxY() - y);
      }
    }
    return 0;
  }

  private static void addNextEvent(List<Barrier> found, SequenceDiagramModel_V001 model, SequenceDiagramLayout layout,
                                   EventPlaces places, Set<MessageModel_V001> group, MessageModel_V001 message,
                                   double bottom, String lifelineId) {
    for (EventModel_V001 next : eventsAround(model, group, message, lifelineId, true)) {
      boolean isOverSameStretch = isOverTheSameStretch(layout, message, next);
      double stopAt = Math.max(0, isOverSameStretch
        ? topOf(next, layout, places) - MessageArea.ROW_CLEARANCE - bottom
        : places.of(next) - bottom);
      double beyond = Math.max(stopAt, standsBehind(next, message, isOverSameStretch, layout, places) - places.of(message));
      boolean isWall = message.isSelf() || next instanceof DestroyModel_V001 || isLifelineStartOrEnd(next);
      Set<EventModel_V001> passed = Collections.newSetFromMap(new IdentityHashMap<>());
      passed.add(next);
      found.add(new Barrier(stopAt, beyond, beyond, beyond, passed, List.of(), isWall));
    }
  }

  /** @return the lowest y which the arrow of the message has to have to stand behind the event with its text, as the
   * layout puts it: clear of the event if the two are over the same stretch, else just below its arrow. The message tears
   * through the event only when the mouse is at least that far down, so that it fits there and doesn't jump below the
   * mouse. */
  private static double standsBehind(EventModel_V001 event, MessageModel_V001 message, boolean isOverSameStretch,
                                     SequenceDiagramLayout layout, EventPlaces places) {
    if (!isOverSameStretch) {
      return places.of(event) + 1;
    }
    double textToArrow = places.of(message) - layout.areaOf(message).frame().getMinY();
    return bottomOf(event, layout, places) + MessageArea.ROW_CLEARANCE + textToArrow;
  }

  /** @return the highest y which the arrow of the message may have to stand before the event, see {@link #standsBehind} */
  private static double standsBefore(EventModel_V001 event, boolean isOverSameStretch, SequenceDiagramLayout layout,
                                     EventPlaces places) {
    return isOverSameStretch ? topOf(event, layout, places) - MessageArea.ROW_CLEARANCE : places.of(event) - 1;
  }

  /** @return true if the arrow and text of the two rows are over the same stretch of the diagram: only then the text of the
   * one has to stay clear of the other, rows which only meet at a lifeline may stand at the same height */
  private static boolean isOverTheSameStretch(SequenceDiagramLayout layout, MessageModel_V001 message,
                                              EventModel_V001 other) {
    Rectangle2D frame = layout.areaOf(message).frame();
    Rectangle2D otherFrame = layout.rowFrameOf(other);
    return otherFrame.getMaxX() > frame.getMinX() && frame.getMaxX() > otherFrame.getMinX();
  }

  /** @return the y where the event begins: the top of its text if it has one, else its arrow */
  private static double topOf(EventModel_V001 event, SequenceDiagramLayout layout, EventPlaces places) {
    double y = places.of(event);
    if (event instanceof MessageModel_V001 message && message.text != null && !message.text.isEmpty()) {
      return Math.min(y, layout.areaOf(message).textArea.y);
    }
    return y;
  }

  /** @return the barriers in the way of the group when it is pulled up, nearest first: the top of the bar a message hangs
   * at, the bottom of a bar above its end (a nested bar), and the previous event on a lifeline of each message. As below,
   * the places are the distances which the group moves up. */
  static List<Barrier> above(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, Set<MessageModel_V001> group) {
    EventPlaces places = new EventPlaces(layout);
    Set<String> movingIds = idsOf(group);
    List<Barrier> found = new ArrayList<>();
    for (MessageArea area : layout.messageAreas) {
      MessageModel_V001 message = area.message;
      if (!group.contains(message)) {
        continue;
      }
      double top = topOf(message, layout, places);
      for (boolean atStart : new boolean[] {true, false}) {
        addBarsAboveEnd(found, layout, area, atStart, movingIds);
        String lifelineId = atStart ? message.fromId : message.toId;
        if (lifelineId != null) {
          addPreviousEvent(found, model, layout, places, group, message, top, lifelineId);
        }
      }
    }
    return merged(found);
  }

  private static void addBarsAboveEnd(List<Barrier> found, SequenceDiagramLayout layout, MessageArea area, boolean atStart,
                                      Set<String> movingIds) {
    MessageModel_V001 message = area.message;
    ActivationArea bar = HangingBars.barOfEnd(layout, message, atStart);
    if (bar == null || movingIds.contains(bar.activation.fromId)) {
      return;
    }
    double y = area.yOf(atStart);
    List<ReleasedEnd> released = List.of(new ReleasedEnd(message, atStart));
    double stopAtTop = Math.max(0, y - (bar.bar.getY() + ActivationArea.NESTING_GAP));
    double beyondTop = Math.max(stopAtTop, y - (bar.bar.getY() - ActivationArea.NESTING_GAP));
    found.add(new Barrier(stopAtTop, stopAtTop + BAR_TEAR_DISTANCE, stopAtTop, beyondTop, Set.of(), released,
      message.isSelf()));
    for (ActivationArea above : layout.activationAreas) {
      boolean isAbove = above != bar && above.bar.getMaxY() <= y
        && above.activation.lifelineId.equals(bar.activation.lifelineId)
        && !movingIds.contains(above.activation.fromId);
      if (isAbove) {
        double stopAt = Math.max(0, y - (above.bar.getMaxY() + ActivationArea.NESTING_GAP));
        double beyond = Math.max(stopAt, y - (above.bar.getMaxY() - ActivationArea.NESTING_GAP));
        found.add(new Barrier(stopAt, stopAt + BAR_TEAR_DISTANCE, stopAt, beyond, Set.of(), released, message.isSelf()));
      }
    }
  }

  private static void addPreviousEvent(List<Barrier> found, SequenceDiagramModel_V001 model, SequenceDiagramLayout layout,
                                       EventPlaces places, Set<MessageModel_V001> group, MessageModel_V001 message,
                                       double top, String lifelineId) {
    for (EventModel_V001 previous : eventsAround(model, group, message, lifelineId, false)) {
      boolean isOverSameStretch = isOverTheSameStretch(layout, message, previous);
      double stopAt = Math.max(0, isOverSameStretch
        ? top - (bottomOf(previous, layout, places) + MessageArea.ROW_CLEARANCE)
        : places.of(message) - bottomOf(previous, layout, places));
      double beyond = Math.max(stopAt, places.of(message) - standsBefore(previous, isOverSameStretch, layout, places));
      boolean isWall = message.isSelf() || isLifelineStartOrEnd(previous);
      Set<EventModel_V001> passed = Collections.newSetFromMap(new IdentityHashMap<>());
      passed.add(previous);
      found.add(new Barrier(stopAt, beyond, beyond, beyond, passed, List.of(), isWall));
    }
  }

  /** @return the events which touch the lifeline and don't move with the group, after the message (nearest first) or
   * before it (nearest first): each of them stands in the way */
  private static List<EventModel_V001> eventsAround(SequenceDiagramModel_V001 model, Set<MessageModel_V001> group,
                                                    MessageModel_V001 message, String lifelineId, boolean isAfter) {
    List<EventModel_V001> before = new ArrayList<>();
    List<EventModel_V001> after = new ArrayList<>();
    boolean isPast = false;
    for (EventModel_V001 event : model.timeline()) {
      if (event == message) {
        isPast = true;
      }
      else if (!group.contains(event) && EventLifelines.touches(event, lifelineId)) {
        (isPast ? after : before).add(event);
      }
    }
    if (isAfter) {
      return after;
    }
    Collections.reverse(before);
    return before;
  }

  /** @return true for the message which constructs or deletes a lifeline: nothing goes before the one or behind the other */
  private static boolean isLifelineStartOrEnd(EventModel_V001 event) {
    return event instanceof MessageModel_V001 message
      && (message.kind == MessageKind_V001.CREATE || message.kind == MessageKind_V001.DELETE);
  }

  /** @return the y where the event ends: its arrow, or the end of the loop of a self message */
  private static double bottomOf(EventModel_V001 event, SequenceDiagramLayout layout, EventPlaces places) {
    if (event instanceof MessageModel_V001 message) {
      MessageArea area = layout.areaOf(message);
      return Math.max(area.arrowY, area.arrivalY);
    }
    return places.of(event);
  }

  private static Set<String> idsOf(Set<MessageModel_V001> group) {
    Set<String> ids = new HashSet<>();
    for (MessageModel_V001 message : group) {
      ids.add(message.id);
    }
    return ids;
  }

  private static List<Barrier> merged(List<Barrier> found) {
    List<Barrier> sorted = new ArrayList<>(found);
    sorted.sort(Comparator.comparingDouble(barrier -> barrier.stopAt));
    List<Barrier> merged = new ArrayList<>();
    for (Barrier barrier : sorted) {
      Barrier last = merged.isEmpty() ? null : merged.get(merged.size() - 1);
      if (last != null && barrier.stopAt <= last.beyond) {
        merged.set(merged.size() - 1, join(last, barrier));
      }
      else {
        merged.add(barrier);
      }
    }
    return merged;
  }

  private static Barrier join(Barrier first, Barrier second) {
    Set<EventModel_V001> passed = Collections.newSetFromMap(new IdentityHashMap<>());
    passed.addAll(first.passed);
    passed.addAll(second.passed);
    List<ReleasedEnd> released = new ArrayList<>(first.released);
    released.addAll(second.released);
    return new Barrier(first.stopAt, Math.max(first.tearAt, second.tearAt), Math.min(first.releaseAt, second.releaseAt),
      Math.max(first.beyond, second.beyond), passed, released, first.isWall || second.isWall);
  }
}
