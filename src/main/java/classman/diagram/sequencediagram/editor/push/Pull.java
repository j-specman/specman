package classman.diagram.sequencediagram.editor.push;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Where a group of messages stands when the mouse is a distance below where it went down, given what is in the way: the
 * group is held at a barrier until the mouse has gone as far as the barrier says, then it tears through and jumps to the
 * mouse. It stays torn through when the mouse comes back, as far as the barrier says. So the place depends on the
 * distance and on the barriers which the group was torn through before. */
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
   * @param tornBefore the barriers which the group was torn through at the last mouse position */
  public static Pull of(double distance, List<Barrier> barriers, Collection<Barrier> tornBefore) {
    List<Barrier> torn = new ArrayList<>();
    double floor = 0;
    for (Barrier barrier : barriers) {
      if (distance <= barrier.stopAt) {
        return new Pull(Math.max(distance, floor), torn, false);
      }
      boolean isStillTorn = tornBefore.contains(barrier) && distance >= barrier.releaseAt;
      if (barrier.isWall || distance < barrier.tearAt && !isStillTorn) {
        return new Pull(barrier.stopAt, torn, true);
      }
      floor = barrier.beyond;
      torn.add(barrier);
    }
    return new Pull(Math.max(distance, floor), torn, false);
  }
}
