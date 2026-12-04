package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;

import java.awt.geom.Rectangle2D;

/** A text of a fragment which the user can type: the guard of an operand, or the free text behind the operator. */
final class FragmentTextTarget {
  final FragmentModel_V001 fragment;
  /** The operand whose guard it is, null for the free text of the fragment. */
  final OperandModel_V001 operand;
  /** Where the text stands in the diagram, or would stand, without the square brackets of a guard. */
  final Rectangle2D area;

  FragmentTextTarget(FragmentModel_V001 fragment, OperandModel_V001 operand, Rectangle2D area) {
    this.fragment = fragment;
    this.operand = operand;
    this.area = area;
  }

  boolean isGuard() {
    return operand != null;
  }
}
