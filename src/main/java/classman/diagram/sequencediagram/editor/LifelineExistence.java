package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.LifelineArea;

/** Whether a lifeline is there in a stretch of the diagram: a fragment can only cover a lifeline which is. */
final class LifelineExistence {
  private LifelineExistence() {
  }

  /** @return true if the head of the lifeline is above the stretch, and the lifeline has not ended before its end */
  static boolean isThere(SequenceDiagramModel_V001 model, LifelineArea lifeline, double top, double bottom) {
    boolean hasEnded = model.isEnded(lifeline.lifeline.id);
    return top >= lifeline.head.getMaxY() && (!hasEnded || bottom <= lifeline.lineBottom);
  }
}
