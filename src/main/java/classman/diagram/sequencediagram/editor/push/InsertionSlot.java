package classman.diagram.sequencediagram.editor.push;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.OperandArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Where in the source an event belongs which is to stand at a y: behind the last event or fragment above that y, so that
 * the order of the source stays the order of the diagram from top to bottom. A y inside of a fragment is a place in its
 * operand, as deep as the fragments nest. */
final class InsertionSlot {
  private InsertionSlot() {
  }

  /** @param baseline the layout of the model without the new event
   * @return the place in the top level of the source, or in the events of an operand
   * @throws IllegalArgumentException if the y is in the header row of an operand, where no event stands */
  static InsertionPlace of(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline, EventPlaces places, double y) {
    return of(model, baseline, places, y, Set.of());
  }

  /** @param ignored fragments which are no place for the event, because they move away: their boxes catch no y */
  static InsertionPlace of(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline, EventPlaces places, double y,
                           Set<FragmentModel_V001> ignored) {
    return in(model.elements, model.elements, baseline, places, y, ignored, fragment -> true, null);
  }

  /** @param ignored fragments which are no place for the event, because they move away: their boxes catch no y
   * @param reach what the event takes up sideways: a fragment which it does not reach under is no place for it, it stands
   * beside it, and is a fragment above if the event goes lower than the top of it less a margin, see
   * {@link FragmentArea#PASSING_MARGIN} */
  static InsertionPlace of(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline, EventPlaces places, double y,
                           Set<FragmentModel_V001> ignored, Rectangle2D reach) {
    return in(model.elements, model.elements, baseline, places, y, ignored, fragment -> true, reach);
  }

  /** @param mayEnter tells whether the event goes into the operands of the fragment if its box holds the y; a fragment
   * which it doesn't go into and which starts above the y counts as an event above */
  static InsertionPlace of(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline, EventPlaces places, double y,
                           Predicate<FragmentModel_V001> mayEnter) {
    return in(model.elements, model.elements, baseline, places, y, Set.of(), mayEnter, null);
  }

  /** @param level the elements to look at
   * @param writable the same list, to put the event into */
  private static InsertionPlace in(List<? extends AbstractElementModel_V001> level,
                                   List<? super EventModel_V001> writable, SequenceDiagramLayout baseline,
                                   EventPlaces places, double y, Set<FragmentModel_V001> ignored,
                                   Predicate<FragmentModel_V001> mayEnter, Rectangle2D reach) {
    int firstOfTime = level.size();
    int lastAbove = -1;
    for (int i = 0; i < level.size(); i++) {
      AbstractElementModel_V001 element = level.get(i);
      if (element instanceof MessageModel_V001 || element instanceof DestroyModel_V001) {
        firstOfTime = Math.min(firstOfTime, i);
        lastAbove = places.of((EventModel_V001) element) < y ? i : lastAbove;
      }
      else if (element instanceof FragmentModel_V001 fragment) {
        firstOfTime = Math.min(firstOfTime, i);
        if (ignored.contains(fragment)) {
          continue;
        }
        FragmentArea area = baseline.areaOf(fragment);
        if (reach != null && area.isBeside(reach)) {
          lastAbove = y > area.box.y - FragmentArea.PASSING_MARGIN ? i : lastAbove;
          continue;
        }
        if (area.box.getMaxY() < y) {
          lastAbove = i;
        }
        else if (area.box.y <= y && mayEnter.test(fragment)) {
          return inside(area, baseline, places, y, ignored, mayEnter, reach);
        }
        else if (area.box.y <= y) {
          lastAbove = i;
        }
      }
    }
    return new InsertionPlace(writable, lastAbove >= 0 ? lastAbove + 1 : firstOfTime);
  }

  private static InsertionPlace inside(FragmentArea area, SequenceDiagramLayout baseline, EventPlaces places, double y,
                                       Set<FragmentModel_V001> ignored, Predicate<FragmentModel_V001> mayEnter,
                                       Rectangle2D reach) {
    OperandArea operandArea = operandAt(area, y);
    if (y < operandArea.contentTop) {
      throw new IllegalArgumentException("The y " + y + " is in the header of an operand");
    }
    List<EventModel_V001> events = operandArea.operand.events;
    return in(events, events, baseline, places, y, ignored, mayEnter, reach);
  }

  /** @return the operand whose box holds the y, the upper one if it is at the line between two; the last one if the y is
   * below all */
  private static OperandArea operandAt(FragmentArea area, double y) {
    for (OperandArea operand : area.operands) {
      Rectangle2D.Double box = operand.box;
      if (y <= box.getMaxY()) {
        return operand;
      }
    }
    return area.operands.get(area.operands.size() - 1);
  }
}
