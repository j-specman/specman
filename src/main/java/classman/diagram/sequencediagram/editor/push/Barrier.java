package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.EventModel_V001;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/** What stands in the way of a group of messages which is pulled down: the group stops a little before it, and when the
 * user pulls on, it tears through and ends up behind it (rule 11 of the editor specification, and the swap of rule 10).
 * Tearing through an event puts the group behind it in the source, tearing through the end of a bar takes the ends of
 * messages out of that bar. A wall can't be torn through. */
public final class Barrier {
  /** How far the group can move down before it stops at the barrier. */
  public final double stopAt;
  /** How far it has moved when it stands behind the barrier. */
  public final double beyond;
  /** The events the group is put behind when it tears through. */
  final Set<EventModel_V001> passed;
  /** The ends which leave their bars when the group tears through. */
  final List<ReleasedEnd> released;
  public final boolean isWall;
  /** How far the mouse has to be moved down or up for the group to tear through: for an event the mouse has passed its
   * line, for a bar the way which the user has to pull. */
  public final double tearAt;
  /** How far the mouse may come back after the group has torn through and it is still torn through: for a bar the place
   * where the group is held, so it goes back into the bar only when the mouse is at the bar again. */
  public final double releaseAt;

  Barrier(double stopAt, double tearAt, double releaseAt, double beyond, Set<EventModel_V001> passed,
          List<ReleasedEnd> released, boolean isWall) {
    this.stopAt = stopAt;
    this.tearAt = Math.max(tearAt, stopAt);
    this.releaseAt = Math.max(Math.min(releaseAt, this.tearAt), stopAt);
    this.beyond = beyond;
    this.passed = passed;
    this.released = released;
    this.isWall = isWall;
  }

  /** @return the ends which leave their bars when the group tears through the barrier */
  public List<ReleasedEnd> releasedEnds() {
    return released;
  }

  /** @return the ends which leave their bars when the group tears through all of the barriers */
  public static List<ReleasedEnd> releasedEndsOf(List<Barrier> barriers) {
    List<ReleasedEnd> ends = new ArrayList<>();
    for (Barrier barrier : barriers) {
      ends.addAll(barrier.released);
    }
    return ends;
  }

  /** @return the events which the group is put behind when it tears through all of the barriers */
  static Set<EventModel_V001> passedEventsOf(List<Barrier> barriers) {
    Set<EventModel_V001> events = Collections.newSetFromMap(new IdentityHashMap<>());
    for (Barrier barrier : barriers) {
      events.addAll(barrier.passed);
    }
    return events;
  }
}
