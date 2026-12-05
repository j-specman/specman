package classman.sequencediagram.editor.push;

import classman.sequencediagram.editor.session.SessionGeometry;
import classman.sequencediagram.editor.session.StructureDerivation;
import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.rules.FragmentCoverage_V001;
import classman.sequencediagram.render.FragmentArea;
import classman.sequencediagram.render.OperandArea;
import classman.sequencediagram.render.SequenceDiagramLayout;
import classman.sequencediagram.render.SequenceSettler;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Moves a message, with the bars it starts and the messages at them, or a bar with its messages, up or down on the
 * geometry of the settled diagram. The wanted y comes from the mouse distance: down as it is, up as far as
 * {@link UpwardLimit} and the bars next to the group let it. The structure is derived from that y
 * ({@link StructureDerivation}), the settler pushes what stands too near down together and writes the y of every row, and
 * the rules for bars which the user has tuned (bars keep their bottom, bars reach the messages which have left them)
 * follow. A message does not make an operand bigger and does not push a fragment down: it waits higher, as high as there
 * is room for it, until the mouse has gone past the bottom of the operand or the fragment and the message goes out. A y in
 * the header row of an operand, in a fragment which doesn't cover both lifelines of a message, or which splits the group
 * at a border, takes the group nowhere: nothing moves and the edits are marked as forbidden.
 */
public final class MessageMover {
  private static final int MAX_PASSES = 200;
  private static final int MAX_HOLDS = 4;
  private static final List<PushRule> RULES_LONE_DOWN = List.of(new KeepBarBottoms(), new CoverMessages());
  private static final List<PushRule> RULES_LONE_UP = List.of(new KeepBarBottoms());
  private static final List<PushRule> RULES_GROUP_DOWN = List.of(new CoverMessages());
  private static final List<PushRule> RULES_GROUP_UP = List.of();
  private final Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter;
  private final SequenceSettler settler;

  /** @param layouter lays out a model, throws an IllegalArgumentException if it can't be laid out */
  public MessageMover(Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter) {
    this.layouter = layouter;
    this.settler = new SequenceSettler(layouter);
  }

  /** @return true if the message is moved on the geometry: no fragment moves along with it (a fragment which holds
   * nothing but messages of the group is not built on the geometry yet) */
  public boolean movesOnGeometry(SequenceDiagramModel_V001 model, MessageModel_V001 message) {
    return movesOnGeometry(model, Movement.ofMessage(message));
  }

  /** @return true if the bar is moved on the geometry, see {@link #movesOnGeometry(SequenceDiagramModel_V001,
   * MessageModel_V001)} */
  public boolean movesOnGeometry(SequenceDiagramModel_V001 model, ActivationModel_V001 bar) {
    return movesOnGeometry(model, Movement.ofBar(bar));
  }

  private boolean movesOnGeometry(SequenceDiagramModel_V001 model, Movement movement) {
    Set<MessageModel_V001> group = movement.group(model, layouter.apply(model));
    return movement.isLoneMessage(group)
      || new CarriedFragments(model, new SourceNesting(model), group).fragments().isEmpty();
  }

  /** Moves the message down by the distance, and lets it tear through the barriers if it is alone, see {@link PushSolver}.
   * @return what was written, to take back with {@link SequenceModelEdits#revert()}; nothing if the distance isn't positive
   * @throws IllegalArgumentException if the diagram can't be laid out; the model is as before then */
  public SequenceModelEdits down(SequenceDiagramModel_V001 model, MessageModel_V001 message, int distance,
                                 List<Barrier> torn) {
    return move(model, Movement.ofMessage(message), distance, true, torn);
  }

  /** Moves the message up by the distance, or as far as it can go, see {@link #down}. */
  public SequenceModelEdits up(SequenceDiagramModel_V001 model, MessageModel_V001 message, int distance,
                               List<Barrier> torn) {
    return move(model, Movement.ofMessage(message), distance, false, torn);
  }

  /** Moves the bar down by the distance with all the messages at it, see {@link #down}. */
  public SequenceModelEdits barDown(SequenceDiagramModel_V001 model, ActivationModel_V001 bar, int distance) {
    return move(model, Movement.ofBar(bar), distance, true, List.of());
  }

  /** Moves the bar up by the distance, or as far as it can go, with all the messages at it. */
  public SequenceModelEdits barUp(SequenceDiagramModel_V001 model, ActivationModel_V001 bar, int distance) {
    return move(model, Movement.ofBar(bar), distance, false, List.of());
  }

  private SequenceModelEdits move(SequenceDiagramModel_V001 model, Movement movement, int distance, boolean isDown,
                                  List<Barrier> torn) {
    SequenceModelEdits all = new SequenceModelEdits();
    if (distance <= 0) {
      return all;
    }
    try {
      settler.settle(model, all::setY);
      SequenceDiagramLayout baseline = layouter.apply(model);
      Set<MessageModel_V001> group = movement.group(model, baseline);
      double reach = isDown ? distance : reachUp(model, baseline, movement, group, distance);
      SequenceModelEdits made = !isDown && distance > reach ? jumped(model, baseline, movement, group, distance) : null;
      if (made == null) {
        made = reach > 0
          ? settledMove(model, baseline, movement, group, isDown ? reach : -reach, torn)
          : new SequenceModelEdits();
      }
      if (made.isEmpty()) {
        boolean isForbidden = made.isForbidden();
        all.revert();
        if (isForbidden) {
          all.markForbidden();
        }
      }
      else {
        all.append(made);
      }
    }
    catch (RuntimeException problem) {
      all.revert();
      throw problem;
    }
    return all;
  }

  /** @return how far the group can go up: the least of the distance and what the heads, fragments and bars let it,
   * measured on the model with the group in the place which the distance asks for */
  private double reachUp(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline, Movement movement,
                         Set<MessageModel_V001> group, int distance) {
    List<Barrier> tearable = movement.isLoneMessage(group) ? Barriers.above(model, baseline, group) : List.of();
    SequenceModelEdits probe = new SequenceModelEdits();
    try {
      probe.append(derived(model, baseline, movement.isLoneMessage(group), shifted(baseline, group, -distance),
        shifted(baseline, group, -distance), Barrier.passedEventsOf(tearable)));
      double limit = Math.min(UpwardLimit.of(model, baseline, layouter, group, tearable),
        movement.upwardCap(model, baseline, group));
      return Math.min(distance, Math.floor(limit));
    }
    catch (IllegalArgumentException headerRow) {
      return distance;
    }
    finally {
      probe.revert();
    }
  }

  /** A group which the mouse has taken up past what stops it jumps over that, if it has room at the place of the mouse
   * without anything else giving way, see {@link JumpFit}: it goes there, in front of the rows which it has passed. A
   * message which is moved alone has its own way of passing, tearing through.
   * @return what was written, or null if the group has no room there, or moves alone: it stays where it is held */
  private SequenceModelEdits jumped(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline, Movement movement,
                                    Set<MessageModel_V001> group, int distance) {
    if (movement.isLoneMessage(group)) {
      return null;
    }
    JumpFit fit = new JumpFit(model, group);
    PushRun run = new PushRun(model, baseline);
    try {
      if (isPlaced(run, baseline, group, true, -distance, -distance, List.of())) {
        settle(run, RULES_GROUP_UP);
        Map<EventModel_V001, Double> wanted = shifted(baseline, group, -distance);
        if (fit.isFitAfter(wantedMessages(wanted), layouter.apply(model))) {
          return run.edits;
        }
      }
    }
    catch (IllegalArgumentException | IllegalStateException cannotBeLaidOut) {
      // The group has no room there: it stays where it is held.
    }
    run.edits.revert();
    return null;
  }

  private static Map<MessageModel_V001, Double> wantedMessages(Map<EventModel_V001, Double> wanted) {
    Map<MessageModel_V001, Double> messages = new IdentityHashMap<>();
    wanted.forEach((event, y) -> messages.put((MessageModel_V001) event, y));
    return messages;
  }

  /** Puts the group into the structure where the wanted y says, at that y or as high as it may wait, and makes the
   * diagram settled again.
   * @param shift how far the group is to move, down if it is positive */
  private SequenceModelEdits settledMove(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline,
                                         Movement movement, Set<MessageModel_V001> group, double shift,
                                         List<Barrier> torn) {
    boolean isLone = movement.isLoneMessage(group);
    boolean isDown = shift > 0;
    double applied = shift;
    SequenceModelEdits attempt = attempt(model, baseline, group, isLone, applied, shift, torn);
    for (int hold = 0; isDown && hold < MAX_HOLDS && !attempt.isForbidden() && applied > 0; hold++) {
      double held = heldAmount(model, baseline, group);
      if (held <= PushRun.ROUNDING) {
        break;
      }
      attempt.revert();
      applied = Math.max(0, applied - Math.ceil(held));
      attempt = attempt(model, baseline, group, isLone, applied, shift, torn);
    }
    return attempt;
  }

  private SequenceModelEdits attempt(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline,
                                     Set<MessageModel_V001> group, boolean isLone, double applied, double structureShift,
                                     List<Barrier> torn) {
    PushRun run = new PushRun(model, baseline);
    if (isPlaced(run, baseline, group, isLone, applied, structureShift, torn)) {
      raiseToLeastPlace(run, group);
      if (!isLone) {
        new GapOpening(run, layouter, baseline, FollowerEvents.afterGroup(run, group)).open();
      }
      settle(run, rulesFor(isLone, structureShift > 0));
    }
    else {
      run.edits.revert();
      run.edits.markForbidden();
    }
    return run.edits;
  }

  private static List<PushRule> rulesFor(boolean isLone, boolean isDown) {
    if (isLone) {
      return isDown ? RULES_LONE_DOWN : RULES_LONE_UP;
    }
    return isDown ? RULES_GROUP_DOWN : RULES_GROUP_UP;
  }

  /** Lifts each message of the group to the least place which the layout gives it where it is now, by itself: what stands
   * below is pushed by the settler only as far as the messages at their place really touch it. Without this the settler
   * would take the shortfall of a message as the distance by which everything below has to move, and the rows below would
   * move up again while the mouse goes on down. */
  private void raiseToLeastPlace(PushRun run, Set<MessageModel_V001> group) {
    SequenceDiagramLayout layout = layouter.apply(run.model);
    for (MessageModel_V001 message : group) {
      double place = layout.rowYOf(message);
      if (place > message.y + PushRun.SAME_Y) {
        run.edits.setY(message, (int) Math.ceil(place));
      }
    }
  }

  /** Releases the torn ends and puts the group into the structure where the y of its messages says.
   * @return false if no place can take it: the header row of an operand, a fragment which doesn't cover a message, or a
   * border which would split messages which stood in one list */
  private boolean isPlaced(PushRun run, SequenceDiagramLayout baseline, Set<MessageModel_V001> group, boolean mayReorder,
                           double applied, double structureShift, List<Barrier> torn) {
    EndRelease.apply(run, baseline, Barrier.releasedEndsOf(torn));
    SourceNesting before = new SourceNesting(run.model);
    Map<MessageModel_V001, List<?>> listsBefore = new IdentityHashMap<>();
    group.forEach(message -> listsBefore.put(message, before.listOf(message)));
    try {
      run.edits.append(derived(run.model, baseline, mayReorder, shifted(baseline, group, applied),
        shifted(baseline, group, structureShift), Barrier.passedEventsOf(torn)));
    }
    catch (IllegalArgumentException headerRow) {
      return false;
    }
    return isCovered(run.model, group) && isTogether(run.model, listsBefore);
  }

  private static Map<EventModel_V001, Double> shifted(SequenceDiagramLayout baseline, Set<MessageModel_V001> group,
                                                      double shift) {
    EventPlaces places = new EventPlaces(baseline);
    Map<EventModel_V001, Double> wanted = new IdentityHashMap<>();
    group.forEach(message -> wanted.put(message, places.of(message) + shift));
    return wanted;
  }

  /** @param mayReorder false if the messages are moved as a group, which keeps the order on the lifelines
   * @param written the y each message gets
   * @param byStructure the y which tells where each message belongs in the structure
   * @throws IllegalArgumentException if a structure y is in the header row of an operand */
  private static SequenceModelEdits derived(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline,
                                            boolean mayReorder, Map<EventModel_V001, Double> written,
                                            Map<EventModel_V001, Double> byStructure, Set<EventModel_V001> passed) {
    StructureDerivation derivation = new StructureDerivation(model, new SessionGeometry(model, baseline));
    return (mayReorder ? derivation : derivation.keepingOrderOnLifelines()).derive(written, byStructure, passed);
  }

  /** @return false if a fragment around a message covers lifelines of the diagram but not both ends of the message: its
   * box would have to grow to the lifeline, which the user doesn't want */
  private static boolean isCovered(SequenceDiagramModel_V001 model, Set<MessageModel_V001> group) {
    SourceNesting nesting = new SourceNesting(model);
    for (MessageModel_V001 message : group) {
      for (FragmentModel_V001 fragment : nesting.fragmentsAround(nesting.listOf(message))) {
        Set<String> covered = FragmentCoverage_V001.of(model, fragment);
        boolean isOutside = message.fromId != null && !covered.contains(message.fromId)
          || message.toId != null && !covered.contains(message.toId);
        if (!covered.isEmpty() && isOutside) {
          return false;
        }
      }
    }
    return true;
  }

  /** @return false if messages which stood in one list before are in different lists now: the group has been split at the
   * border of a fragment or of an operand */
  private static boolean isTogether(SequenceDiagramModel_V001 model, Map<MessageModel_V001, List<?>> listsBefore) {
    SourceNesting nesting = new SourceNesting(model);
    Map<List<?>, List<?>> listAfterOf = new IdentityHashMap<>();
    for (Map.Entry<MessageModel_V001, List<?>> entry : listsBefore.entrySet()) {
      List<?> after = nesting.listOf(entry.getKey());
      List<?> known = listAfterOf.putIfAbsent(entry.getValue(), after);
      if (known != null && known != after) {
        return false;
      }
    }
    return true;
  }

  /** The settler and the rules for bars, until neither of them has anything left to write. */
  private void settle(PushRun run, List<PushRule> rules) {
    for (int pass = 0; pass < MAX_PASSES; pass++) {
      settler.settle(run.model, run.edits::setY);
      SequenceDiagramLayout layout = layouter.apply(run.model);
      EventPlaces places = new EventPlaces(layout);
      boolean written = false;
      for (PushRule rule : rules) {
        written = rule.apply(run, layout, places);
        if (written) {
          break;
        }
      }
      if (!written) {
        return;
      }
    }
    throw new IllegalStateException("The move of the message doesn't settle");
  }

  /** @return how far an operand which holds a message of the group has grown, or a fragment which holds none has been
   * pushed down, by what is written to the model now: the group has to wait that much higher */
  private double heldAmount(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline,
                            Set<MessageModel_V001> group) {
    SequenceDiagramLayout now = layouter.apply(model);
    double held = 0;
    SourceNesting nesting = new SourceNesting(model);
    for (MessageModel_V001 message : group) {
      OperandModel_V001 home = nesting.homeOf(message);
      if (home != null) {
        held = Math.max(held, bottomOf(now, home) - bottomOf(baseline, home));
      }
    }
    for (FragmentArea area : now.fragmentAreas) {
      FragmentArea before = baseline.areaOf(area.fragment);
      if (before != null && !holdsAny(area.fragment, group)) {
        held = Math.max(held, area.box.y - before.box.y);
      }
    }
    return held;
  }

  private static boolean holdsAny(FragmentModel_V001 fragment, Set<MessageModel_V001> group) {
    return fragment.contents().stream().anyMatch(element -> element instanceof MessageModel_V001 message
      && group.contains(message));
  }

  private static double bottomOf(SequenceDiagramLayout layout, OperandModel_V001 operand) {
    for (FragmentArea fragment : layout.fragmentAreas) {
      for (OperandArea area : fragment.operands) {
        if (area.operand == operand) {
          return area.box.getMaxY();
        }
      }
    }
    return Double.NEGATIVE_INFINITY;
  }
}
