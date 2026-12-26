package classman.diagram.sequencediagram.editor.push;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.ArrayList;
import java.util.List;

/** Where events stand in the nesting of the source: the top level holds events and fragments, a fragment holds operands, an
 * operand holds events and fragments again. Asks the model as it is now, so it can be used while events are moved. */
public final class SourceNesting {
  private final SequenceDiagramModel_V001 model;

  public SourceNesting(SequenceDiagramModel_V001 model) {
    this.model = model;
  }

  /** @return the operands which the event is in, the outermost first, empty for the top level
   * @throws IllegalArgumentException if the model doesn't hold the event */
  public List<OperandModel_V001> operandsOf(EventModel_V001 event) {
    List<OperandModel_V001> found = operandsOf(model.elements, event, List.of());
    if (found == null) {
      throw new IllegalArgumentException("The model doesn't hold the event");
    }
    return found;
  }

  /** @return the list which holds the event: the top level of the source, or the events of an operand */
  public List<?> listOf(EventModel_V001 event) {
    List<OperandModel_V001> operands = operandsOf(event);
    return operands.isEmpty() ? model.elements : operands.get(operands.size() - 1).events;
  }

  /** @return the innermost operand which holds the event, null if it is in the top level */
  OperandModel_V001 homeOf(EventModel_V001 event) {
    List<OperandModel_V001> operands = operandsOf(event);
    return operands.isEmpty() ? null : operands.get(operands.size() - 1);
  }

  /** @return the fragments around the list, the outermost first, empty for the top level
   * @throws IllegalArgumentException if the list isn't one of the model */
  List<FragmentModel_V001> fragmentsAround(List<?> list) {
    List<FragmentModel_V001> found = fragmentsAround(model.elements, list, List.of());
    if (found == null) {
      throw new IllegalArgumentException("The list isn't part of the model");
    }
    return found;
  }

  /** @return the position of the element in the list, found by identity */
  public static int indexIn(List<?> list, Object element) {
    for (int i = 0; i < list.size(); i++) {
      if (list.get(i) == element) {
        return i;
      }
    }
    throw new IllegalArgumentException("The list doesn't hold the element");
  }

  private static List<OperandModel_V001> operandsOf(List<? extends AbstractElementModel_V001> level,
                                                    EventModel_V001 event, List<OperandModel_V001> around) {
    for (AbstractElementModel_V001 element : level) {
      if (element == event) {
        return around;
      }
      if (element instanceof FragmentModel_V001 fragment) {
        for (OperandModel_V001 operand : fragment.operands) {
          List<OperandModel_V001> deeper = new ArrayList<>(around);
          deeper.add(operand);
          List<OperandModel_V001> found = operandsOf(operand.events, event, deeper);
          if (found != null) {
            return found;
          }
        }
      }
    }
    return null;
  }

  private static List<FragmentModel_V001> fragmentsAround(List<? extends AbstractElementModel_V001> level, List<?> target,
                                                          List<FragmentModel_V001> around) {
    if (level == target) {
      return around;
    }
    for (AbstractElementModel_V001 element : level) {
      if (element instanceof FragmentModel_V001 fragment) {
        List<FragmentModel_V001> deeper = new ArrayList<>(around);
        deeper.add(fragment);
        for (OperandModel_V001 operand : fragment.operands) {
          List<FragmentModel_V001> found = fragmentsAround(operand.events, target, deeper);
          if (found != null) {
            return found;
          }
        }
      }
    }
    return null;
  }
}
