package classman.sequencediagram.editor.push;

import java.util.ArrayList;
import java.util.List;

/** Where a group of messages stands when the mouse is a distance below where it went down, given what is in the way: the
 * group is held at a barrier until the mouse is a resistance further, and at least all the way across it, then it tears
 * through and jumps to the mouse. The
 * place only depends on the distance, so the user gets back to every place by moving the mouse back. */
public final class Pull {
  /** How far the group has moved down. */
  public final double position;
  /** The barriers it has torn through, in the order of the way. */
  public final List<Barrier> torn;
  /** True if the group is held at a barrier. */
  public final boolean isHeld;

  private Pull(double position, List<Barrier> torn, boolean isHeld) {
    this.position = position;
    this.torn = torn;
    this.isHeld = isHeld;
  }

  /** @param distance how far the mouse is below where it went down, not negative
   * @param barriers what is in the way, in the order of the way
   * @param resistance how much further than a barrier the mouse has to go to tear through it, times its weight */
  public static Pull of(double distance, List<Barrier> barriers, double resistance) {
    List<Barrier> torn = new ArrayList<>();
    double floor = 0;
    for (Barrier barrier : barriers) {
      if (distance < barrier.stopAt) {
        return new Pull(Math.max(distance, floor), torn, false);
      }
      double wayAcross = Math.max(resistance * barrier.weight, barrier.beyond - barrier.stopAt);
      if (barrier.isWall || distance < barrier.stopAt + wayAcross) {
        return new Pull(barrier.stopAt, torn, true);
      }
      floor = barrier.beyond;
      torn.add(barrier);
    }
    return new Pull(Math.max(distance, floor), torn, false);
  }
}
