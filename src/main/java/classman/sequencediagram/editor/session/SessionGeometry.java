package classman.sequencediagram.editor.session;

import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.FragmentArea;
import classman.sequencediagram.render.OperandArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * A picture of a settled diagram for the gestures of the editor: the rows with their y and frame in the order of the source,
 * and the boxes of fragments and operands, which tell what holds a y. It is read-only and has no distances of its own,
 * everything is taken from the layout.
 */
public final class SessionGeometry {
  private final SequenceDiagramLayout layout;
  private final List<SessionRow> rows;

  /** @param layout the layout of the model, which should be the settled one */
  public SessionGeometry(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout) {
    this.layout = layout;
    List<SessionRow> sessionRows = new ArrayList<>();
    for (EventModel_V001 event : model.rows()) {
      sessionRows.add(new SessionRow(event, layout.rowYOf(event), layout.rowFrameOf(event)));
    }
    this.rows = List.copyOf(sessionRows);
  }

  /** @return the rows in the order of the source, the top of a fragment before what is inside of it */
  public List<SessionRow> rows() {
    return rows;
  }

  /** @return the row of the event, null if it has none */
  public SessionRow rowOf(EventModel_V001 event) {
    for (SessionRow row : rows) {
      if (row.event == event) {
        return row;
      }
    }
    return null;
  }

  /** @return the operands whose box holds the y, from the outermost to the innermost, none at the top level. At the line
   * between two operands of a fragment it is the upper one. */
  public List<OperandArea> operandsAt(double y) {
    List<OperandArea> operands = new ArrayList<>();
    for (FragmentArea fragment : layout.fragmentAreas) {
      if (fragment.box.y <= y && y <= fragment.box.getMaxY()) {
        operands.add(operandAt(fragment, y));
      }
    }
    return operands;
  }

  /** @return true if the y is in the header row of the innermost operand which holds it, where no event may stand */
  public boolean isInHeaderRow(double y) {
    List<OperandArea> operands = operandsAt(y);
    return !operands.isEmpty() && y < operands.get(operands.size() - 1).contentTop;
  }

  private static OperandArea operandAt(FragmentArea fragment, double y) {
    for (OperandArea operand : fragment.operands) {
      if (y <= operand.box.getMaxY()) {
        return operand;
      }
    }
    return fragment.operands.get(fragment.operands.size() - 1);
  }
}
