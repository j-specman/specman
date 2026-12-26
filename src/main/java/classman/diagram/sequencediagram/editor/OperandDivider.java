package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.render.FragmentArea;

/** The line below an operand, where dragging makes the operand higher or lower: the line to the next operand, or the
 * bottom edge of the fragment for the last one. */
final class OperandDivider {
  final FragmentArea fragment;
  final int operandIndex;

  OperandDivider(FragmentArea fragment, int operandIndex) {
    this.fragment = fragment;
    this.operandIndex = operandIndex;
  }

  /** @return the y of the line when the diagram was laid out */
  double y() {
    return fragment.operands.get(operandIndex).box.getMaxY();
  }
}
