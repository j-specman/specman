package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.DestroyArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;

/** Keeps the events where they were while something is taken out of the diagram: an event without a y follows the one
 * before it, so when that goes, it would move up, and the user would see the diagram change where nothing was deleted.
 * An event which moved gets the y it had, one at a time from the top, as long as that is what it takes: the events below
 * it follow it, so only a few get a y. What the deleted element held, bars and rows, simply goes. */
public final class EventKeeping {
  private EventKeeping() {
  }

  /** Writes a y to the events without one which have moved since the layout, as far as needed to bring every event back
   * to its place. Events which are gone, and events with a y of their own, are left alone.
   * @param before the layout before the deletion
   * @param layouter lays out a model, throws an IllegalArgumentException if it can't be laid out
   * @throws IllegalArgumentException if the diagram can't be laid out */
  public static void keepInPlace(SequenceDiagramModel_V001 model, SequenceDiagramLayout before,
                                 Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter) {
    Map<EventModel_V001, Double> wanted = placesIn(before);
    EventModel_V001 moved = firstMoved(wanted, layouter.apply(model));
    while (moved != null) {
      moved.y = (int) Math.round(wanted.get(moved));
      moved = firstMoved(wanted, layouter.apply(model));
    }
  }

  private static EventModel_V001 firstMoved(Map<EventModel_V001, Double> wanted, SequenceDiagramLayout layout) {
    for (MessageArea area : layout.messageAreas) {
      if (isMovedWithoutY(area.message, area.arrowY, wanted)) {
        return area.message;
      }
    }
    for (DestroyArea area : layout.destroyAreas) {
      if (isMovedWithoutY(area.destroy, area.y, wanted)) {
        return area.destroy;
      }
    }
    return null;
  }

  private static boolean isMovedWithoutY(EventModel_V001 event, double now, Map<EventModel_V001, Double> wanted) {
    Double was = wanted.get(event);
    return was != null && event.y == null && Math.abs(now - was) >= PushRun.ROUNDING;
  }

  private static Map<EventModel_V001, Double> placesIn(SequenceDiagramLayout layout) {
    Map<EventModel_V001, Double> places = new IdentityHashMap<>();
    for (MessageArea area : layout.messageAreas) {
      places.put(area.message, area.arrowY);
    }
    for (DestroyArea area : layout.destroyAreas) {
      places.put(area.destroy, area.y);
    }
    return places;
  }
}
