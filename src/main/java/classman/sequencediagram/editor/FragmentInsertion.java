package classman.sequencediagram.editor;

import classman.common.editor.ElementIds;
import classman.common.model.v001.ChangeModel_V001;
import classman.common.model.v001.ChangeType_V001;
import classman.sequencediagram.editor.push.PushSolver;
import classman.sequencediagram.editor.push.SequenceModelEdits;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.FragmentArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

/** Puts the fragment which a drawing makes into the model: it gets IDs, and the mark of the change set on the fragment and
 * on each of its operands, which are new as well, if changes are tracked, and goes to the place of its y. The layout is
 * the judge: if it doesn't put the box where it was drawn, the
 * fragment is taken out again. */
final class FragmentInsertion {
  /** What is less than this away counts as the same place. */
  private static final double ROUNDING = 1.5;

  private FragmentInsertion() {
  }

  /** @param changeSet the change set which tracks the change, null if changes aren't tracked
   * @param layouter lays out the model, throws an IllegalArgumentException if it can't
   * @return true if the fragment is in the model now, false if it was left out: the model is as before then */
  static boolean insert(SequenceDiagramModel_V001 model, FragmentDrawing drawing, ElementIds ids, String changeSet,
                        PushSolver pushSolver, Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter) {
    FragmentModel_V001 fragment = drawing.fragment();
    giveIds(model, fragment, ids);
    if (changeSet != null) {
      fragment.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
      for (OperandModel_V001 operand : fragment.operands) {
        operand.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
      }
    }
    SequenceModelEdits edits;
    try {
      edits = drawing.takenIn().isEmpty()
        ? pushSolver.insertFragment(model, fragment, drawing.enclosing())
        : pushSolver.messageMover().fragmentInserted(model, fragment, drawing.enclosing(), drawing.takenIn());
    }
    catch (IllegalArgumentException cannotGoThere) {
      return false;
    }
    if (!isWhereDrawn(model, fragment, drawing.box(), layouter, hasTakenInFragment(drawing))) {
      edits.revert();
      return false;
    }
    return true;
  }

  /** @return true if the box holds a fragment: the layout makes the new box wider than drawn then, by an inset around it */
  private static boolean hasTakenInFragment(FragmentDrawing drawing) {
    return drawing.takenIn().stream().anyMatch(FragmentModel_V001.class::isInstance);
  }

  private static void giveIds(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment, ElementIds ids) {
    Set<String> taken = new HashSet<>(model.usedIds());
    fragment.id = ids.newIdNotIn(taken);
    taken.add(fragment.id);
    for (OperandModel_V001 operand : fragment.operands) {
      operand.id = ids.newIdNotIn(taken);
      taken.add(operand.id);
    }
  }

  private static boolean isWhereDrawn(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment,
                                      Rectangle2D.Double drawn, Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter,
                                      boolean mayBeWider) {
    try {
      FragmentArea area = layouter.apply(model).areaOf(fragment);
      if (area == null || Math.abs(area.box.y - fragment.y) >= ROUNDING) {
        return false;
      }
      if (mayBeWider) {
        return area.box.x <= drawn.x + ROUNDING && area.box.getMaxX() >= drawn.getMaxX() - ROUNDING;
      }
      return Math.abs(area.box.x - drawn.x) < ROUNDING && Math.abs(area.box.width - drawn.width) < ROUNDING;
    }
    catch (IllegalArgumentException cannotBeLaidOut) {
      return false;
    }
  }
}
