package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Makes room for a lifeline which has been put into a diagram. The lifeline stands where it was dropped, but not closer
 * than the least distance to the head of the one left of it, nor left of the left side of the diagram. What stands right
 * of that place moves to the right, all together, as far as it takes for the new head to fit in front of the next one:
 * the lifelines, and the notes which have a position of their own right of the place. Nothing moves left, and nothing
 * moves if there was room.
 */
class LifelineRoom {
  private final SequenceDiagramModel_V001 model;
  private final SequenceDiagramLayout layout;

  /** @param layout the diagram with the lifeline which is to get room, laid out with its name */
  LifelineRoom(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout) {
    this.model = model;
    this.layout = layout;
  }

  void make(LifelineModel_V001 added) {
    double dropX = added.x;
    double half = layout.areaOf(added).head.width / 2;
    double distance = LifelineArea.MIN_HEAD_DISTANCE;
    double leftmostCenter = half;
    List<LifelineArea> right = new ArrayList<>();
    for (LifelineArea other : layout.lifelineAreas) {
      if (other.lifeline == added) {
        continue;
      }
      if (other.centerX() < dropX) {
        leftmostCenter = Math.max(leftmostCenter, other.head.getMaxX() + distance + half);
      }
      else {
        right.add(other);
      }
    }
    double center = Math.ceil(Math.max(dropX, leftmostCenter));
    added.x = (int) center;
    double shift = 0;
    for (LifelineArea other : right) {
      shift = Math.max(shift, center + half + distance - other.head.x);
    }
    moveRightPartBy((int) Math.ceil(shift), right, dropX);
  }

  private void moveRightPartBy(int shift, List<LifelineArea> right, double dropX) {
    if (shift <= 0) {
      return;
    }
    for (LifelineArea other : right) {
      if (other.lifeline.x != null) {
        other.lifeline.x += shift;
      }
    }
    for (SequenceNoteModel_V001 note : model.notes()) {
      if (note.position != null && note.position.x >= dropX) {
        note.position = new PositionModel_V001(note.position.x + shift, note.position.y);
      }
    }
  }
}
