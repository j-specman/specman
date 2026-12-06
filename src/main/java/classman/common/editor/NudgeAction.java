package classman.common.editor;

import javax.swing.AbstractAction;
import java.awt.event.ActionEvent;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

/** The action of an arrow key which moves the selection by a fixed distance. While the selection can't move that way
 * the action is disabled, which leaves the key to whatever else is bound to it, the scroll pane around the canvas. */
class NudgeAction extends AbstractAction {
  private final int dx;
  private final int dy;
  private final BiPredicate<Integer, Integer> canNudge;
  private final BiConsumer<Integer, Integer> nudge;
  private final Runnable showDiagram;

  NudgeAction(int dx, int dy, BiPredicate<Integer, Integer> canNudge, BiConsumer<Integer, Integer> nudge,
              Runnable showDiagram) {
    this.dx = dx;
    this.dy = dy;
    this.canNudge = canNudge;
    this.nudge = nudge;
    this.showDiagram = showDiagram;
  }

  @Override
  public boolean isEnabled() {
    return canNudge.test(dx, dy);
  }

  @Override
  public void actionPerformed(ActionEvent e) {
    nudge.accept(dx, dy);
    showDiagram.run();
  }
}
