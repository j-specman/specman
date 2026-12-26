package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.render.DestroyArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/** The y of every message and destroy of a layout: the arrow, for a self message the one which leaves. */
final class EventPlaces {
  private final Map<EventModel_V001, Double> ys = new IdentityHashMap<>();

  EventPlaces(SequenceDiagramLayout layout) {
    for (MessageArea area : layout.messageAreas) {
      ys.put(area.message, area.arrowY);
    }
    for (DestroyArea area : layout.destroyAreas) {
      ys.put(area.destroy, area.y);
    }
  }

  private EventPlaces(EventPlaces other) {
    ys.putAll(other.ys);
  }

  /** @return the same places, except that the given events stand where the function says */
  EventPlaces with(Set<? extends EventModel_V001> events, ToDoubleFunction<EventModel_V001> where) {
    EventPlaces changed = new EventPlaces(this);
    for (EventModel_V001 event : events) {
      changed.ys.put(event, where.applyAsDouble(event));
    }
    return changed;
  }

  double of(EventModel_V001 event) {
    return ys.get(event);
  }
}
