package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.ArrayList;
import java.util.List;

/** What the tests of the editor look for: arrowheads or starts of arrows which hang in the air. */
final class HangingEnds {
  private HangingEnds() {
  }

  /** @return a description of every arrow end which is not on the bar it hangs at, empty if all are */
  static List<String> of(SequenceDiagramLayout layout) {
    List<String> hanging = new ArrayList<>();
    for (MessageArea area : layout.messageAreas) {
      for (boolean atStart : new boolean[] {true, false}) {
        ActivationArea bar = layout.activationOf(area.message, atStart);
        boolean hasBar = atStart || !area.message.kind.endsAtMiddleOfLifeline();
        double y = area.yOf(atStart);
        if (hasBar && bar != null && (y < bar.bar.getY() || y > bar.bar.getMaxY())) {
          hanging.add(area.message.id + (atStart ? " start" : " end") + " at " + y + ", bar " + bar.bar.getY() + ".."
            + bar.bar.getMaxY());
        }
      }
    }
    return hanging;
  }
}
