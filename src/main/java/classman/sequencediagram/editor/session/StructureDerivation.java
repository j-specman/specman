package classman.sequencediagram.editor.session;

import classman.sequencediagram.editor.push.EventLifelines;
import classman.sequencediagram.editor.push.SequenceModelEdits;
import classman.sequencediagram.editor.push.SourceNesting;
import classman.sequencediagram.model.v001.DestroyModel_V001;
import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.FragmentArea;
import classman.sequencediagram.render.MessageArea;
import classman.sequencediagram.render.OperandArea;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Derives the structure of the source from the geometry at the drop: the rows which a gesture has moved are put into the
 * list and the operand which their wanted y says, among the rows which stay put and keep their place in the structure.
 * A moved row gets its wanted y written. An operand which has lost a row keeps its height as a least height, so that the
 * gesture changes nothing else. The model must be settled before the gesture, see {@link SessionGeometry}.
 *
 * <p>A row beside a fragment (it doesn't reach under the box) changes its side of the fragment only when it has passed the
 * whole box: a row which stood before the fragment in the source stays before it until its y is below the box, a row
 * which stood after it stays after it until its y is above the box.
 */
public final class StructureDerivation {
  private final SequenceDiagramModel_V001 model;
  private final SessionGeometry geometry;
  private final SourceNesting nesting;
  private final List<EventModel_V001> sourceOrder = new ArrayList<>();
  private Map<EventModel_V001, Double> structureY;
  private Set<EventModel_V001> passed = Set.of();
  private boolean isKeepingOrderOnLifelines;

  /** @param geometry the picture of the model as it was before the gesture */
  public StructureDerivation(SequenceDiagramModel_V001 model, SessionGeometry geometry) {
    this.model = model;
    this.geometry = geometry;
    this.nesting = new SourceNesting(model);
    geometry.rows().forEach(row -> sourceOrder.add(row.event));
  }

  /** A moved row then never passes a row which touches one of its lifelines, whatever its y: the order on a lifeline is
   * what happens there, and a group of rows which is moved as a whole (a bar with its messages) is not meant to change
   * it. What stands in the way is pushed down by the settler instead.
   * @return this */
  public StructureDerivation keepingOrderOnLifelines() {
    isKeepingOrderOnLifelines = true;
    return this;
  }

  /** Puts each moved row where its y says.
   * @param wanted the moved messages and destroys with the y each of them is to stand at
   * @return what was written, which can be taken back; nothing if no row changes its place
   * @throws IllegalArgumentException if a y is in the header row of an operand, or a moved row is a fragment; nothing is
   * written then */
  public SequenceModelEdits derive(Map<EventModel_V001, Double> wanted) {
    return derive(wanted, wanted);
  }

  /** Like {@link #derive(Map)}, but the place in the structure comes from one y and the y which is written is another:
   * a row which has to wait higher is in the list where the user's mouse has put it.
   * @param written the y each moved row gets
   * @param byStructure the y which tells where each moved row belongs in the structure */
  public SequenceModelEdits derive(Map<EventModel_V001, Double> written, Map<EventModel_V001, Double> byStructure) {
    return derive(written, byStructure, Set.of());
  }

  /** Like {@link #derive(Map, Map)}, with the rows which the moved rows have torn through: at the same height as one of
   * them a moved row stands on the other side of it than before, everywhere else it keeps its side.
   * @param passed the rows which the gesture has passed */
  public SequenceModelEdits derive(Map<EventModel_V001, Double> written, Map<EventModel_V001, Double> byStructure,
                                   Set<EventModel_V001> passed) {
    this.structureY = byStructure;
    this.passed = passed;
    SequenceModelEdits edits = new SequenceModelEdits();
    List<EventModel_V001> moved = inOrderOfWantedY(byStructure);
    List<OperandModel_V001> operandsBefore = new ArrayList<>();
    List<Object> listsBefore = new ArrayList<>();
    List<Integer> indicesBefore = new ArrayList<>();
    List<Integer> ysBefore = new ArrayList<>();
    try {
      for (EventModel_V001 event : moved) {
        operandsBefore.addAll(nesting.operandsOf(event));
        listsBefore.add(nesting.listOf(event));
        ysBefore.add(event.y);
        indicesBefore.add(SourceNesting.indexIn(nesting.listOf(event), event));
        edits.remove(writable(nesting.listOf(event)), event);
      }
      for (EventModel_V001 event : moved) {
        insert(event, edits);
        edits.setY(event, (int) Math.round(written.get(event)));
      }
      keepHeightOfOperandsWhichLostRows(moved, operandsBefore, edits);
    }
    catch (IllegalArgumentException cannotBePlaced) {
      edits.revert();
      throw cannotBePlaced;
    }
    if (isUnchanged(moved, listsBefore, indicesBefore, ysBefore, written)) {
      edits.revert();
    }
    return edits;
  }

  /** @return true if each moved row is where it was in the structure and has the y it had */
  private boolean isUnchanged(List<EventModel_V001> moved, List<Object> listsBefore, List<Integer> indicesBefore,
                              List<Integer> ysBefore, Map<EventModel_V001, Double> written) {
    for (int i = 0; i < moved.size(); i++) {
      EventModel_V001 event = moved.get(i);
      List<?> list = nesting.listOf(event);
      boolean isSamePlace = list == listsBefore.get(i) && SourceNesting.indexIn(list, event) == indicesBefore.get(i);
      boolean isSameY = ysBefore.get(i) != null && ysBefore.get(i) == (int) Math.round(written.get(event));
      if (!isSamePlace || !isSameY) {
        return false;
      }
    }
    return true;
  }

  private List<EventModel_V001> inOrderOfWantedY(Map<EventModel_V001, Double> wanted) {
    List<EventModel_V001> moved = new ArrayList<>(wanted.keySet());
    for (EventModel_V001 event : moved) {
      if (!(event instanceof MessageModel_V001 || event instanceof DestroyModel_V001)) {
        throw new IllegalArgumentException("Only messages and destroys can be put by their y");
      }
    }
    moved.sort(Comparator.comparingDouble((EventModel_V001 event) -> wanted.get(event))
      .thenComparingInt(sourceOrder::indexOf));
    return moved;
  }

  private void insert(EventModel_V001 event, SequenceModelEdits edits) {
    Rectangle2D frame = geometry.rowOf(event).frame;
    insertInto(model.elements, event, structureY.get(event), frame, edits);
  }

  /** Puts the event into the list, or into the operand of a fragment of it which holds the y, as deep as they nest. */
  private void insertInto(List<?> level, EventModel_V001 event, double y, Rectangle2D frame, SequenceModelEdits edits) {
    int firstOfTime = level.size();
    int lastAbove = -1;
    for (int i = 0; i < level.size(); i++) {
      Object element = level.get(i);
      if (element instanceof MessageModel_V001 || element instanceof DestroyModel_V001) {
        firstOfTime = Math.min(firstOfTime, i);
        lastAbove = isAbove((EventModel_V001) element, event, y) ? i : lastAbove;
      }
      else if (element instanceof FragmentModel_V001 fragment) {
        firstOfTime = Math.min(firstOfTime, i);
        FragmentArea area = geometry.areaOf(fragment);
        if (!area.isBeside(frame) && area.box.y <= y && y < reachBelow(area, event)) {
          insertInto(operandHolding(area, y).events, event, y, frame, edits);
          return;
        }
        lastAbove = isAbove(fragment, area, event, y, frame) ? i : lastAbove;
      }
    }
    edits.add(writable(level), lastAbove >= 0 ? lastAbove + 1 : firstOfTime, event);
  }

  /** @return true if the row which is not moving stands above the y, or at it and was before the moved row in the source:
   * at the same height the moved row keeps its side, so that the order never changes without a reason, unless the moved
   * row has torn through that row */
  private boolean isAbove(EventModel_V001 row, EventModel_V001 moved, double y) {
    boolean wasAbove = sourceOrder.indexOf(row) < sourceOrder.indexOf(moved);
    if (isKeepingOrderOnLifelines && EventLifelines.share(row, moved)) {
      return wasAbove;
    }
    double rowY = yOf(row);
    return rowY < y || rowY == y && wasAbove != passed.contains(row);
  }

  /** @return the place of a row which is not moving: where it stands, or where the gesture has put it already */
  private double yOf(EventModel_V001 row) {
    return structureY.containsKey(row) ? structureY.get(row) : geometry.rowOf(row).y;
  }

  /** @return the y from which a row stands below the box: the least place which the layout gives a row under a fragment,
   * a clearance below the box for its text, and then its arrow. A row whose y is between the bottom of the box and this
   * stays in the last operand, so it leaves the fragment only when it fits at the y of the mouse with its text. */
  private double reachBelow(FragmentArea area, EventModel_V001 event) {
    SessionRow row = geometry.rowOf(event);
    return area.box.getMaxY() + MessageArea.ROW_CLEARANCE + row.y - row.frame.getMinY();
  }

  /** @return true if the fragment goes before the event, which is not in it, in the source */
  private boolean isAbove(FragmentModel_V001 fragment, FragmentArea area, EventModel_V001 event, double y,
                          Rectangle2D frame) {
    if (!area.isBeside(frame)) {
      return reachBelow(area, event) <= y;
    }
    boolean stoodBefore = sourceOrder.indexOf(event) < sourceOrder.indexOf(fragment);
    return stoodBefore ? area.box.getMaxY() < y : y >= area.box.y;
  }

  private static OperandModel_V001 operandHolding(FragmentArea area, double y) {
    OperandArea operand = SessionGeometry.operandAt(area, y);
    if (y < operand.contentTop) {
      throw new IllegalArgumentException("The y " + y + " is in the header of an operand");
    }
    return operand.operand;
  }

  private void keepHeightOfOperandsWhichLostRows(List<EventModel_V001> moved, List<OperandModel_V001> before,
                                                 SequenceModelEdits edits) {
    List<OperandModel_V001> after = new ArrayList<>();
    moved.forEach(event -> after.addAll(nesting.operandsOf(event)));
    for (OperandModel_V001 operand : before) {
      if (after.stream().noneMatch(kept -> kept == operand)) {
        keepHeight(operand, edits);
      }
    }
  }

  private void keepHeight(OperandModel_V001 operand, SequenceModelEdits edits) {
    int height = (int) Math.ceil(geometry.areaOf(operand).box.height);
    if (operand.height == null || operand.height < height) {
      edits.setOperandHeight(operand, height);
    }
  }

  @SuppressWarnings("unchecked")
  private static List<Object> writable(List<?> list) {
    return (List<Object>) list;
  }
}
