package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.render.FragmentArea;

/** What is written of how far a side of a fragment box stands from the middle of its outermost covered lifeline. */
final class FragmentReaches {
  /** What is less than this beyond the reach which the layout makes by itself counts as no reach of its own. */
  private static final double ROUNDING = 1;

  private FragmentReaches() {
  }

  /** @return the reach to write, null if it is no more than the layout makes it by itself */
  static Integer of(double reach) {
    return reach > FragmentArea.INSET + ROUNDING ? (Integer) (int) Math.round(reach) : null;
  }
}
