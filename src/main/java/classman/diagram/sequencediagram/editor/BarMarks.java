package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;

/** What shows the user, while a message is drawn or an end of it is hung, which bar the end would hang at: a bar there
 * is at the y is framed, and where a new bar would be made, a ghost of it is shown, dashed. A call which ends at a
 * running bar starts a nested bar there (rule 4 of the editor specification), so that is a ghost as well. */
final class BarMarks {
  private BarMarks() {
  }

  /** @return the bar to frame: the innermost bar of the lifeline at the y, unless the end starts a nested bar; null if
   * there is none to frame */
  static Rectangle2D framedBar(SequenceDiagramLayout layout, String lifelineId, double y, boolean startsNested) {
    ActivationArea bar = layout.barAt(lifelineId, y);
    return bar != null && !startsNested ? bar.bar : null;
  }

  /** @return where the new bar would be, null if the end hangs at a bar which is there */
  static Rectangle2D ghostBar(SequenceDiagramLayout layout, String lifelineId, double lifelineX, double y,
                              boolean startsNested) {
    ActivationArea bar = layout.barAt(lifelineId, y);
    if (bar != null && !startsNested) {
      return null;
    }
    return ActivationArea.newBarFrame(lifelineX, y, bar == null ? 0 : bar.level + 1);
  }
}
