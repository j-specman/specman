package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.editor.session.OrderKeeping;
import classman.diagram.sequencediagram.editor.session.SessionGeometry;
import classman.diagram.sequencediagram.editor.session.StructureDerivation;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.rules.FragmentCoverage_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.OperandArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import classman.diagram.sequencediagram.render.SequenceSettler;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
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
  private static final List<PushRule> RULES_LONE_DOWN = List.of(new KeepBarBottoms(), new CoverMessages(),
    new ContainSelfCalls());
  private static final List<PushRule> RULES_LONE_UP = List.of(new KeepBarBottoms(), new ContainSelfCalls());
  private static final List<PushRule> RULES_GROUP_DOWN = List.of(new CoverMessages());
  private static final List<PushRule> RULES_GROUP_UP = List.of();
  private final Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter;
  private final SequenceSettler settler;

  /** @param layouter lays out a model, throws an IllegalArgumentException if it can't be laid out */
  public MessageMover(Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter) {
    this.layouter = layouter;
    this.settler = new SequenceSettler(layouter);
  }

  /** Puts a new fragment into the diagram together with the messages and fragments which its box holds: they go into its
   * first operand, in the order of the source, a fragment with all that stands inside of it. A message or fragment which
   * stands in the header row of the new fragment moves down below it, with all that follows it in the source (the
   * settler does that, rigid). The diagram is settled first, like for every move.
   * @param enclosing the fragments around the place where the box was started
   * @param takenIn the messages and fragments inside of the box, which stand in the list of the box
   * @return what was written, to take back with {@link SequenceModelEdits#revert()}
   * @throws IllegalArgumentException if the box starts in the header row of an operand or the diagram can't be laid out;
   * the model is as before then */
  public SequenceModelEdits fragmentInserted(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment,
                                             Set<FragmentModel_V001> enclosing, Set<EventModel_V001> takenIn) {
    return afterSettling(model, run -> {
      SequenceDiagramLayout layout = layouter.apply(model);
      List<EventModel_V001> inSourceOrder = new ArrayList<>(model.rows());
      inSourceOrder.removeIf(row -> !takenIn.contains(row));
      SourceNesting nesting = new SourceNesting(model);
      for (EventModel_V001 message : inSourceOrder) {
        run.edits.remove(writable(nesting.listOf(message)), message);
      }
      InsertionPlace place = InsertionSlot.of(model, layout, run.baseline, fragment.y, enclosing::contains);
      run.edits.add(place.list, place.index, fragment);
      List<EventModel_V001> first = fragment.operands.get(0).events;
      for (EventModel_V001 message : inSourceOrder) {
        run.edits.add(first, first.size(), message);
      }
      settle(run, List.of());
    });
  }

  @SuppressWarnings("unchecked")
  private static List<EventModel_V001> writable(List<?> list) {
    return (List<EventModel_V001>) list;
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

  /** Moves the fragment down by the distance with everything inside of it, see {@link #down}. */
  public SequenceModelEdits fragmentDown(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment, int distance) {
    return move(model, Movement.ofFragment(fragment), distance, true, List.of());
  }

  /** Puts the bottom of the operand at the y, or as high as its content allows (rule 22 of the editor specification, in
   * its simple form, and the line between two operands): the operand takes the difference, which is written as its height
   * (a least height), or not at all when the content decides. What is inside the operand stays where it is. The operands
   * below, with everything inside of them, move by the difference, so the line between the operands is the only thing
   * which is dragged; the box of the fragment gets higher or lower with it. What follows the fragment stays, but for what
   * the box has grown over, which the settler moves down together by as much as it has to. Like every move the diagram is
   * settled first, so every row has a y.
   * @param operandIndex the operand whose bottom is dragged, the last one for the bottom of the fragment
   * @return what was written, to take back with {@link SequenceModelEdits#revert()}; nothing if the bottom stays
   * @throws IllegalArgumentException if the diagram can't be laid out; the model is as before then */
  public SequenceModelEdits operandBottom(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment, int operandIndex,
                                          int wantedBottom) {
    return afterSettling(model, run -> bottomMoved(run, fragment, operandIndex, wantedBottom));
  }

  /** Puts the operand behind the last one of the fragment, as high as its least height. What follows the fragment stays,
   * but for what the box has grown over, which the settler moves down together by as much as it has to. The diagram is
   * settled first, like for every move.
   * @return what was written, to take back with {@link SequenceModelEdits#revert()}
   * @throws IllegalArgumentException if the diagram can't be laid out; the model is as before then */
  public SequenceModelEdits operandAppended(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment,
                                            OperandModel_V001 operand) {
    return afterSettling(model, run -> {
      run.edits.add(fragment.operands, fragment.operands.size(), operand);
      settle(run, List.of(new CoverMessages()));
    });
  }

  /** Lets the operand at the index and the one below it change places, with everything inside of them: every row of the
   * upper one moves down by the height of the lower one and the other way round, so the box keeps its height and all
   * distances inside the operands stay. The caller looks whether the diagram is all right: bars which run from one operand
   * to the other can run backwards then.
   * @return what was written, to take back with {@link SequenceModelEdits#revert()}
   * @throws IllegalArgumentException if the diagram can't be laid out; the model is as before then */
  public SequenceModelEdits operandsSwapped(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment,
                                            int upperIndex) {
    return afterSettling(model, run -> {
      FragmentArea area = layouter.apply(run.model).areaOf(fragment);
      OperandModel_V001 upper = fragment.operands.get(upperIndex);
      OperandModel_V001 lower = fragment.operands.get(upperIndex + 1);
      int upperHeight = (int) Math.round(area.operands.get(upperIndex).box.height);
      int lowerHeight = (int) Math.round(area.operands.get(upperIndex + 1).box.height);
      run.edits.swap(fragment.operands, upperIndex, upperIndex + 1);
      shiftRowsOf(run, upper, lowerHeight);
      shiftRowsOf(run, lower, -upperHeight);
      settle(run, List.of(new CoverMessages()));
    });
  }

  private static void shiftRowsOf(PushRun run, OperandModel_V001 operand, int distance) {
    for (Object element : operand.contents()) {
      if (element instanceof EventModel_V001 event) {
        run.edits.setY(event, event.y + distance);
      }
    }
  }

  /** Settles the diagram, so that every row has a y, and lets the edit work on that. Nothing is left written if the edit
   * writes nothing or fails. */
  private SequenceModelEdits afterSettling(SequenceDiagramModel_V001 model, Consumer<PushRun> edit) {
    SequenceModelEdits all = new SequenceModelEdits();
    PushRun run = null;
    try {
      settler.settle(model, all::setY);
      run = new PushRun(model, layouter.apply(model));
      edit.accept(run);
      if (run.edits.isEmpty()) {
        all.revert();
      }
      else {
        all.append(run.edits);
      }
    }
    catch (RuntimeException problem) {
      if (run != null) {
        run.edits.revert();
      }
      all.revert();
      throw problem;
    }
    return all;
  }

  private void bottomMoved(PushRun run, FragmentModel_V001 fragment, int operandIndex, int wantedBottom) {
    OperandArea area = layouter.apply(run.model).areaOf(fragment).operands.get(operandIndex);
    double bottomBefore = area.box.getMaxY();
    if (Math.abs(wantedBottom - bottomBefore) < PushRun.ROUNDING) {
      return;
    }
    OperandModel_V001 operand = fragment.operands.get(operandIndex);
    Integer heightBefore = operand.height;
    run.edits.setOperandHeight(operand, null);
    double leastBottom = operandBottomOf(run.model, fragment, operandIndex);
    double bottom = Math.max(wantedBottom, leastBottom);
    Integer height = bottom <= leastBottom + PushRun.SAME_Y ? null : (Integer) (int) Math.ceil(bottom - area.box.y);
    run.edits.setOperandHeight(operand, height);
    if (Objects.equals(heightBefore, height)) {
      run.edits.revert();
      return;
    }
    int shift = (int) Math.round(operandBottomOf(run.model, fragment, operandIndex) - bottomBefore);
    for (OperandModel_V001 below : fragment.operands.subList(operandIndex + 1, fragment.operands.size())) {
      shiftRowsOf(run, below, shift);
    }
    settle(run, List.of(new CoverMessages()));
  }

  private double operandBottomOf(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment, int operandIndex) {
    return layouter.apply(model).areaOf(fragment).operands.get(operandIndex).box.getMaxY();
  }

  /** Moves the fragment up by the distance, or as far as it can go, with everything inside of it. */
  public SequenceModelEdits fragmentUp(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment, int distance) {
    return move(model, Movement.ofFragment(fragment), distance, false, List.of());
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
      movement = movement.carrying(model, group);
      double reach = isDown ? distance : reachUp(model, baseline, movement, group, distance);
      SequenceModelEdits made = !isDown && distance > reach ? jumped(model, baseline, movement, group, distance) : null;
      boolean isJumped = made != null;
      boolean isHeld = !isDown && distance > reach && !isJumped;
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
      if (isJumped) {
        all.markJumped();
      }
      if (isHeld) {
        all.markHeldAtContact();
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
      Map<EventModel_V001, Double> wanted = movement.shifted(baseline, group, -distance);
      probe.append(derived(model, baseline, orderOf(movement.isLoneMessage(group), false), false, wanted, wanted,
        Barrier.passedEventsOf(tearable)));
      double limit = movement.upwardLimit(model, baseline, layouter, group, tearable);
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
    JumpFit fit = new JumpFit(model, group, movement::isInside);
    PushRun run = new PushRun(model, baseline);
    try {
      if (isPlaced(run, baseline, movement, group, OrderKeeping.NONE, movement.isFragmentDrag(), -distance, -distance,
          List.of())) {
        settle(run, RULES_GROUP_UP);
        if (fit.isFitAfter(movement.shiftedAll(baseline, group, -distance), layouter.apply(model))) {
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

  /** Puts the group into the structure where the wanted y says, at that y or as high as it may wait, and makes the
   * diagram settled again.
   * @param shift how far the group is to move, down if it is positive */
  private SequenceModelEdits settledMove(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline,
                                         Movement movement, Set<MessageModel_V001> group, double shift,
                                         List<Barrier> torn) {
    boolean isLone = movement.isLoneMessage(group);
    boolean isDown = shift > 0;
    double applied = shift;
    SequenceModelEdits attempt = attempt(model, baseline, movement, group, isLone, applied, shift, torn);
    try {
      for (int hold = 0; isDown && hold < MAX_HOLDS && !attempt.isForbidden() && applied > 0; hold++) {
        double held = heldAmount(model, baseline, movement, group);
        if (held <= PushRun.ROUNDING) {
          break;
        }
        attempt.revert();
        applied = Math.max(0, applied - Math.ceil(held));
        attempt = attempt(model, baseline, movement, group, isLone, applied, shift, torn);
      }
    }
    catch (RuntimeException problem) {
      attempt.revert();
      throw problem;
    }
    return attempt;
  }

  private SequenceModelEdits attempt(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline, Movement movement,
                                     Set<MessageModel_V001> group, boolean isLone, double applied,
                                     double structureShift, List<Barrier> torn) {
    PushRun run = new PushRun(model, baseline);
    try {
      if (isPlaced(run, baseline, movement, group, orderOf(isLone, structureShift > 0), applied, structureShift, torn)) {
        raiseToLeastPlace(run, movement.carried(group));
        movement.noteMoved(run, baseline, applied);
        if (!isLone) {
          new GapOpening(run, layouter, baseline, movement.followers(run, group)).open();
        }
        settle(run, rulesFor(isLone, structureShift > 0));
      }
      else {
        run.edits.revert();
        run.edits.markForbidden();
      }
    }
    catch (RuntimeException problem) {
      run.edits.revert();
      throw problem;
    }
    return run.edits;
  }

  /** @return how far the moved rows may pass the rows which stay: a message which is moved alone passes what its y says,
   * a group keeps the order on its lifelines, and a group which goes down passes nothing, it pushes what follows it */
  private static OrderKeeping orderOf(boolean isLone, boolean isDown) {
    if (isLone) {
      return OrderKeeping.NONE;
    }
    return isDown ? OrderKeeping.ALL : OrderKeeping.ON_LIFELINES;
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
  private boolean isPlaced(PushRun run, SequenceDiagramLayout baseline, Movement movement, Set<MessageModel_V001> group,
                           OrderKeeping order, double applied, double structureShift, List<Barrier> torn) {
    return isPlaced(run, baseline, movement, group, order, false, applied, structureShift, torn);
  }

  /** @param mayLeaveOperands true for a fragment which is dragged by itself and has jumped: it goes into the operand which
   * holds the y of its top, also another one or none, when the fragments there cover its lifelines */
  private boolean isPlaced(PushRun run, SequenceDiagramLayout baseline, Movement movement, Set<MessageModel_V001> group,
                           OrderKeeping order, boolean mayLeaveOperands, double applied, double structureShift,
                           List<Barrier> torn) {
    EndRelease.apply(run, baseline, Barrier.releasedEndsOf(torn));
    SourceNesting before = new SourceNesting(run.model);
    Set<MessageModel_V001> carried = movement.carried(group);
    Map<MessageModel_V001, List<?>> listsBefore = new IdentityHashMap<>();
    carried.forEach(message -> listsBefore.put(message, before.listOf(message)));
    try {
      run.edits.append(derived(run.model, baseline, order, mayLeaveOperands, movement.shifted(baseline, group, applied),
        movement.shifted(baseline, group, structureShift), Barrier.passedEventsOf(torn)));
    }
    catch (IllegalArgumentException headerRow) {
      return false;
    }
    return isCovered(run.model, carried) && (!mayLeaveOperands || areFragmentsCovered(run.model, movement.fragments()))
      && isTogether(run.model, listsBefore);
  }

  /** @param order how far the moved rows may pass the ones which stay: not at all for a group which goes down
   * @param mayLeaveOperands true if a moved fragment may change its operand
   * @param written the y each message gets
   * @param byStructure the y which tells where each message belongs in the structure
   * @throws IllegalArgumentException if a structure y is in the header row of an operand */
  private static SequenceModelEdits derived(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline,
                                            OrderKeeping order, boolean mayLeaveOperands,
                                            Map<EventModel_V001, Double> written,
                                            Map<EventModel_V001, Double> byStructure, Set<EventModel_V001> passed) {
    StructureDerivation derivation = new StructureDerivation(model, new SessionGeometry(model, baseline));
    if (mayLeaveOperands) {
      derivation.changingOperandsOfFragments();
    }
    return derivation.keeping(order).derive(written, byStructure, passed);
  }

  /** @return false if a fragment around a moved fragment covers lifelines of the diagram but not all those of the moved
   * one: its box would have to grow to the lifeline, which the user doesn't want */
  private static boolean areFragmentsCovered(SequenceDiagramModel_V001 model, Set<FragmentModel_V001> moved) {
    SourceNesting nesting = new SourceNesting(model);
    for (FragmentModel_V001 fragment : moved) {
      Set<String> needed = FragmentCoverage_V001.of(model, fragment);
      for (FragmentModel_V001 around : nesting.fragmentsAround(nesting.listOf(fragment))) {
        Set<String> covered = FragmentCoverage_V001.of(model, around);
        if (!covered.isEmpty() && !covered.containsAll(needed)) {
          return false;
        }
      }
    }
    return true;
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

  /** @return how far an operand which holds a message or a carried fragment of the group has grown, or a fragment which
   * holds none has been pushed down, by what is written to the model now: the group has to wait that much higher. A
   * fragment which is dragged by itself waits for nothing: it pushes everything below it, and the operand it stands in,
   * with the fragment around it, grows as far as that takes, like the box does when its bottom edge is dragged. */
  private double heldAmount(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline, Movement movement,
                            Set<MessageModel_V001> group) {
    if (movement.isFragmentDrag()) {
      return 0;
    }
    SequenceDiagramLayout now = layouter.apply(model);
    double held = 0;
    SourceNesting nesting = new SourceNesting(model);
    List<EventModel_V001> placed = new ArrayList<>(movement.carried(group));
    placed.addAll(movement.fragments());
    for (EventModel_V001 event : placed) {
      OperandModel_V001 home = nesting.homeOf(event);
      if (home != null) {
        held = Math.max(held, bottomOf(now, home) - bottomOf(baseline, home));
      }
    }
    for (FragmentArea area : now.fragmentAreas) {
      FragmentArea before = baseline.areaOf(area.fragment);
      boolean isPushed = before != null && !movement.isInside(area.fragment) && !holdsAny(area.fragment, group);
      if (isPushed) {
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
