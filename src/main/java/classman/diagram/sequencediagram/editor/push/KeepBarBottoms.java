package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;

/** A bar whose end message moves while the bar stays (the message goes down or up inside the bar) keeps its bottom: the
 * extension takes up what the message gives away, so the bar is neither lengthened nor shortened by the drag of a message.
 * A bar which moves as a whole, because its start moves too, is left alone, as is a bar without an end message. */
final class KeepBarBottoms implements PushRule {
  @Override
  public boolean apply(PushRun run, SequenceDiagramLayout layout, EventPlaces places) {
    boolean written = false;
    for (ActivationArea area : layout.activationAreas) {
      ActivationModel_V001 activation = area.activation;
      Rectangle2D.Double before = run.baselineBar(activation);
      if (before == null || activation.toId == null || hasMoved(activation.fromId, layout, run, places)
          || !hasMoved(activation.toId, layout, run, places)) {
        continue;
      }
      double growth = area.bar.getMaxY() - before.getMaxY();
      if (Math.abs(growth) > PushRun.ROUNDING) {
        int extension = Math.max(0, activation.extension - (int) Math.round(growth));
        if (extension != activation.extension) {
          run.edits.setExtension(activation, extension);
          written = true;
        }
      }
    }
    return written;
  }

  private static boolean hasMoved(String messageId, SequenceDiagramLayout layout, PushRun run, EventPlaces places) {
    for (MessageArea area : layout.messageAreas) {
      MessageModel_V001 message = area.message;
      if (messageId.equals(message.id)) {
        return Math.abs(run.movedBy(message, places)) > PushRun.ROUNDING;
      }
    }
    return false;
  }
}
