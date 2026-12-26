package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.common.render.Scene;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramRenderer;

/** The diagram which the style dialog of a fragment shows: an alt with two operands over two lifelines. With a change set
 * it is a new fragment, whose operands have the color of the change set. */
final class SequenceFragmentPreview {

  private SequenceFragmentPreview() {
  }

  /** @param stereotype the stereotype of the fragment which the style is for, null if it has none
   * @return the picture of the fragment in the style */
  static Scene scene(SequenceDiagramRenderer renderer, ElementStyleModel_V001 style, String changeSet,
                     String stereotype) {
    return renderer.layout(of(style, changeSet, stereotype));
  }

  /** @return a diagram with the lifelines A and B and an alt over them, which has a copy of the style. Names and guards
   * are the same in every language, so the preview needs no texts of its own. */
  private static SequenceDiagramModel_V001 of(ElementStyleModel_V001 style, String changeSet, String stereotype) {
    FragmentModel_V001 fragment = new FragmentModel_V001(FragmentOperator_V001.ALT);
    fragment.style = style.copy();
    fragment.stereotype = stereotype;
    fragment.operands.add(operand("a", changeSet));
    fragment.operands.add(operand("b", changeSet));
    if (changeSet != null) {
      fragment.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
    }
    SequenceDiagramModel_V001 diagram = new SequenceDiagramModel_V001(null);
    diagram.elements.add(lifeline("A", "11111111"));
    diagram.elements.add(lifeline("B", "22222222"));
    diagram.elements.add(fragment);
    return diagram;
  }

  private static LifelineModel_V001 lifeline(String name, String id) {
    LifelineModel_V001 lifeline = new LifelineModel_V001(name);
    lifeline.id = id;
    return lifeline;
  }

  private static OperandModel_V001 operand(String guard, String changeSet) {
    OperandModel_V001 operand = new OperandModel_V001();
    operand.guard = guard;
    if (changeSet != null) {
      operand.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
    }
    return operand;
  }
}
