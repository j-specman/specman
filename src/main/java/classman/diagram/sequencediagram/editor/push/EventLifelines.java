package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;

import java.util.HashSet;
import java.util.Set;

/** Which lifelines an event touches, which says whether two events have an order which must be kept. */
public final class EventLifelines {
  private EventLifelines() {
  }

  /** @return true if both events touch one lifeline: their order is the order of what happens there */
  public static boolean share(EventModel_V001 first, EventModel_V001 second) {
    Set<String> common = of(first);
    common.retainAll(of(second));
    return !common.isEmpty();
  }

  /** @return true if the event touches the lifeline */
  static boolean touches(EventModel_V001 event, String lifelineId) {
    return of(event).contains(lifelineId);
  }

  private static Set<String> of(EventModel_V001 event) {
    Set<String> lifelineIds = new HashSet<>();
    if (event instanceof DestroyModel_V001 destroy) {
      lifelineIds.add(destroy.lifelineId);
    }
    else if (event instanceof MessageModel_V001 message) {
      if (message.fromId != null) {
        lifelineIds.add(message.fromId);
      }
      if (message.toId != null) {
        lifelineIds.add(message.toId);
      }
    }
    return lifelineIds;
  }
}
