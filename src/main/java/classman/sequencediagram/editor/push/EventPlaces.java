package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.render.DestroyArea;
import classman.sequencediagram.render.MessageArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.IdentityHashMap;
import java.util.Map;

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

  double of(EventModel_V001 event) {
    return ys.get(event);
  }
}
