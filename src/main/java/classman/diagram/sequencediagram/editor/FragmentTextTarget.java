package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;

import java.awt.geom.Rectangle2D;

/** A text of a fragment which the user can type: the guard of an operand, the free text behind the operator or the
 * stereotype, or the free text of the stereotype. */
final class FragmentTextTarget {
  final FragmentModel_V001 fragment;
  /** The operand whose guard it is, null for the free text of the fragment and for its stereotype. */
  final OperandModel_V001 operand;
  /** Where the text stands in the diagram, or would stand, without the square brackets of a guard or the angle brackets
   * of a stereotype. */
  final Rectangle2D area;
  private final boolean isStereotype;

  FragmentTextTarget(FragmentModel_V001 fragment, OperandModel_V001 operand, Rectangle2D area) {
    this(fragment, operand, area, false);
  }

  private FragmentTextTarget(FragmentModel_V001 fragment, OperandModel_V001 operand, Rectangle2D area,
                             boolean isStereotype) {
    this.fragment = fragment;
    this.operand = operand;
    this.area = area;
    this.isStereotype = isStereotype;
  }

  /** @return the target for the text between the angle brackets of the stereotype row of the fragment */
  static FragmentTextTarget stereotypeOf(FragmentModel_V001 fragment, Rectangle2D area) {
    return new FragmentTextTarget(fragment, null, area, true);
  }

  boolean isGuard() {
    return operand != null;
  }

  boolean isStereotype() {
    return isStereotype;
  }
}
