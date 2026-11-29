package classman.sequencediagram.editor;

import classman.common.editor.ResizeSide;
import classman.sequencediagram.model.v001.LifelineModel_V001;

/** A side of the head of a lifeline which the mouse is at, where dragging changes the width of the head. */
class LifelineEdge {
  final LifelineModel_V001 lifeline;
  final ResizeSide side;

  LifelineEdge(LifelineModel_V001 lifeline, ResizeSide side) {
    this.lifeline = lifeline;
    this.side = side;
  }
}
