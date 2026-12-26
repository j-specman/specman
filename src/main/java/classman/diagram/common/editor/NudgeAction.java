package classman.diagram.common.editor;

import javax.swing.AbstractAction;
import java.awt.event.ActionEvent;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.IntSupplier;

/** The action of an arrow key which moves the selection by a step in the direction of the key. The step is asked at every
 * key press, so an editor can let it depend on its state. While the selection can't move that way the action is
 * disabled, which leaves the key to whatever else is bound to it, the scroll pane around the canvas. */
class NudgeAction extends AbstractAction {
  private final int directionX;
  private final int directionY;
  private final IntSupplier step;
  private final BiPredicate<Integer, Integer> canNudge;
  private final BiConsumer<Integer, Integer> nudge;
  private final Runnable showDiagram;

  NudgeAction(int directionX, int directionY, IntSupplier step, BiPredicate<Integer, Integer> canNudge,
              BiConsumer<Integer, Integer> nudge, Runnable showDiagram) {
    this.directionX = directionX;
    this.directionY = directionY;
    this.step = step;
    this.canNudge = canNudge;
    this.nudge = nudge;
    this.showDiagram = showDiagram;
  }

  @Override
  public boolean isEnabled() {
    return canNudge.test(directionX * step.getAsInt(), directionY * step.getAsInt());
  }

  @Override
  public void actionPerformed(ActionEvent e) {
    nudge.accept(directionX * step.getAsInt(), directionY * step.getAsInt());
    showDiagram.run();
  }
}
