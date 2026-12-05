package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.FragmentArea;
import classman.sequencediagram.render.MessageArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * Works out what moving a bar or a message down or up does to the rest of the diagram (rules 5 to 8 and 10 of the editor
 * specification, and the page of details on dragging up) and writes it to the model: the {@code y} of what moves, the
 * extension of the bars which have to reach further down, and the place of events in the source. The layout is the judge:
 * the solver writes, lays the diagram out and looks what it did to the events and bars. Down, the group which moves goes
 * where it is put, the events it passes and has nothing to do with stay, and what follows it moves down together by the
 * least distance which makes room ({@link GapOpening}), so no distance below changes. Up, nothing is pulled along: the
 * group goes as far as {@link UpwardLimit} says and the rest stays.
 */
public final class PushSolver {
  private static final int MAX_PASSES = 200;
  private static final ToDoubleFunction<SequenceDiagramLayout> NO_CAP = layout -> Double.POSITIVE_INFINITY;
  private final Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter;

  /** @param layouter lays out a model, throws an IllegalArgumentException if it can't be laid out */
  public PushSolver(Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter) {
    this.layouter = layouter;
  }

  /** @return the mover for messages which move alone, working on the same layouts as this solver */
  public MessageMover messageMover() {
    return new MessageMover(layouter);
  }

  /** Moves the bar down by the distance with all the messages at it, in the units of the diagram.
   * @return what was written, to take it back with {@link SequenceModelEdits#revert()}; nothing if the distance isn't
   * positive
   * @throws IllegalArgumentException if the activation isn't one of the model, or the diagram can't be laid out after
   * the push; the model is as before then */
  public SequenceModelEdits pushBarDown(SequenceDiagramModel_V001 model, ActivationModel_V001 bar, int distance) {
    return pushDown(model, distance, baseline -> messagesAt(baseline, bar), List.of(), false);
  }

  /** Moves the message down by the distance, with what moves with it: the activation it starts. No end of it leaves
   * the bar it hangs at, and it goes behind no event.
   * @return what was written, nothing if the distance isn't positive
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits pushMessageDown(SequenceDiagramModel_V001 model, MessageModel_V001 message, int distance) {
    return pushMessageDown(model, message, distance, List.of());
  }

  /** Moves the message down by the distance, with what moves with it, and lets it tear through the barriers (rules 10 and
   * 11): it goes behind the events which stand in them, and the ends in them leave the bars they hang at. The released
   * ends hang where the layout puts them until {@link #completeRelease} gives them bars.
   * @param torn the barriers which the message has torn through, see {@link #barriersBelow}
   * @return what was written, nothing if the distance isn't positive
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits pushMessageDown(SequenceDiagramModel_V001 model, MessageModel_V001 message, int distance,
                                            List<Barrier> torn) {
    return pushDown(model, distance, baseline -> List.of(message), torn, true);
  }

  /** @return what stands in the way of the message when it is pulled down, with what moves with it, nearest first: ask on
   * the diagram as it was when the mouse went down.
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public List<Barrier> barriersBelow(SequenceDiagramModel_V001 model, MessageModel_V001 message) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    Set<MessageModel_V001> group = MovingGroup.of(model, baseline, List.of(message));
    return group.size() > 1 ? List.of() : Barriers.below(model, baseline, group);
  }

  /** Gives the released ends the bars they need, when the user lets go: the activations are added to the model, and the
   * events which follow move down together as far as they need to, as for a new message ({@link #completeInsertion}).
   * Ends which hang at a bar of the new place already need nothing.
   * @param released the ends which {@link #pushMessageDown} released
   * @param newBars tells the activations to add, given the layout with the released ends in their new place
   * @return what was written, to be taken back with the push; if the layout fails, the writes are taken back and the
   * exception goes on
   * @throws IllegalArgumentException if the diagram can't be laid out */
  public SequenceModelEdits completeRelease(SequenceDiagramModel_V001 model, List<ReleasedEnd> released,
                                            Function<SequenceDiagramLayout, List<ActivationModel_V001>> newBars) {
    SequenceDiagramLayout pending = layouter.apply(model);
    PushRun run = new PushRun(model, pending);
    try {
      List<ActivationModel_V001> bars = newBars.apply(pending);
      for (ActivationModel_V001 bar : bars) {
        run.edits.add(model.elements, model.elements.size(), bar);
      }
      if (!bars.isEmpty()) {
        new GapOpening(run, layouter, pending, FollowerEvents.afterMessage(model, firstOf(released, pending))).open();
        settle(run, List.of(new CoverMessages()));
      }
    }
    catch (RuntimeException problem) {
      run.edits.revert();
      throw problem;
    }
    return run.edits;
  }

  /** Hangs one end of the message onto another lifeline, at the y it has (rule 12 of the editor specification): the end
   * leaves the bar it hung at, and a bar which the message ended ends at the last message which stays at it now
   * ({@link EndRelease}); a bar which the message started goes, the caller has seen to it that no other message is at
   * it. Then the end gets the bars which it needs at the new lifeline, as for a new message ({@link #completeRelease}).
   * @param atStart true for the start of the arrow, false for its end
   * @param lifelineId the lifeline the end goes to
   * @param newBars tells the activations to add, given the layout with the end at its new lifeline
   * @return what was written, to take it back with {@link SequenceModelEdits#revert()}; if the layout fails, the writes
   * are taken back and the exception goes on
   * @throws IllegalArgumentException if the diagram can't be laid out */
  public SequenceModelEdits hangEnd(SequenceDiagramModel_V001 model, MessageModel_V001 message, boolean atStart,
                                    String lifelineId,
                                    Function<SequenceDiagramLayout, List<ActivationModel_V001>> newBars) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    PushRun run = new PushRun(model, baseline);
    List<ReleasedEnd> hung = List.of(new ReleasedEnd(message, atStart));
    try {
      ActivationArea left = baseline.activationOf(message, atStart);
      if (left != null && message.id != null && message.id.equals(left.activation.fromId)) {
        run.edits.setActivationName(message, atStart, null);
        run.edits.remove(model.elements, left.activation);
      }
      else {
        EndRelease.apply(run, baseline, hung);
      }
      run.edits.setLifeline(message, atStart, lifelineId);
      run.edits.append(completeRelease(model, hung, newBars));
    }
    catch (RuntimeException problem) {
      run.edits.revert();
      throw problem;
    }
    return run.edits;
  }

  private MessageModel_V001 firstOf(List<ReleasedEnd> released, SequenceDiagramLayout layout) {
    Set<MessageModel_V001> releasing = ReleasedEnd.messagesOf(released);
    for (MessageArea area : layout.messageAreas) {
      if (releasing.contains(area.message)) {
        return area.message;
      }
    }
    throw new IllegalArgumentException("None of the released ends belongs to the diagram");
  }

  /** @return how far the bar can move up with all the messages at it and what moves with them: until the top of the first
   * of them meets what stays, the row of the event before it on a lifeline, an operand, or the heads; a bar which a self
   * message started stays a distance below the message which started its outer bar (rule 9). Compute it before the
   * first push of a gesture, or after taking back the last one.
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public double upwardLimitOfBar(SequenceDiagramModel_V001 model, ActivationModel_V001 bar) {
    Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds = baseline -> messagesAt(baseline, bar);
    return limitOf(model, seeds, upwardCap(model, seeds, baseline -> NestedBarLimits.of(model, baseline, bar).up()));
  }

  /** @return how far the message can move up, with what moves with it, see {@link #upwardLimitOfBar} */
  public double upwardLimitOfMessage(SequenceDiagramModel_V001 model, MessageModel_V001 message) {
    Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds = baseline -> List.of(message);
    return limitOf(model, seeds, upwardCap(model, seeds, NO_CAP));
  }

  /** Moves the bar up by the distance, or as far as it can go, with all the messages at it. Nothing else moves: what
   * would have followed the moved messages up stays where it was.
   * @return what was written, nothing if the distance isn't positive or the bar can't move
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits pushBarUp(SequenceDiagramModel_V001 model, ActivationModel_V001 bar, int distance) {
    Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds = baseline -> messagesAt(baseline, bar);
    return pushUp(model, distance, seeds,
      upwardCap(model, seeds, baseline -> NestedBarLimits.of(model, baseline, bar).up()), List.of(), false);
  }

  /** Moves the message up by the distance, or as far as it can go, see {@link #pushBarUp}.
   * @return what was written, nothing if the distance isn't positive or the message can't move
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits pushMessageUp(SequenceDiagramModel_V001 model, MessageModel_V001 message, int distance) {
    Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds = baseline -> List.of(message);
    return pushUp(model, distance, seeds, upwardCap(model, seeds, NO_CAP), List.of(), false);
  }

  /** Moves the message up by the distance, or as far as the heads and fragments let it, and lets it tear through the
   * barriers (rules 10 and 11): it goes before the events which stand in them, and the ends in them leave the bars they
   * hang at, see {@link #pushMessageDown(SequenceDiagramModel_V001, MessageModel_V001, int, List)}.
   * @param torn the barriers which the message has torn through, see {@link #barriersAbove}
   * @return what was written, nothing if the distance isn't positive or the message can't move
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits pushMessageUp(SequenceDiagramModel_V001 model, MessageModel_V001 message, int distance,
                                          List<Barrier> torn) {
    Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds = baseline -> List.of(message);
    return pushUp(model, distance, seeds, upwardCap(model, seeds, NO_CAP), torn, true);
  }

  /** @return what stands in the way of the message when it is pulled up, with what moves with it, nearest first: ask on
   * the diagram as it was when the mouse went down.
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public List<Barrier> barriersAbove(SequenceDiagramModel_V001 model, MessageModel_V001 message) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    Set<MessageModel_V001> group = MovingGroup.of(model, baseline, List.of(message));
    return group.size() > 1 ? List.of() : Barriers.above(model, baseline, group);
  }


  /** @return the limit which the bars next to the group set, and the other one given */
  private ToDoubleFunction<SequenceDiagramLayout> upwardCap(SequenceDiagramModel_V001 model,
                                                            Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds,
                                                            ToDoubleFunction<SequenceDiagramLayout> other) {
    return baseline -> Math.min(other.applyAsDouble(baseline),
      HangingBars.up(baseline, MovingGroup.of(model, baseline, seeds.apply(baseline))));
  }

  /** Puts a message which the user has just drawn into the model, where its y says, between the events above and below it
   * (in an operand if the y is inside of a fragment), as a draft: it is shown at its y and takes no row, so that nothing
   * moves until {@link #completeInsertion} is called. Without a y the message goes to the end of the source and is no
   * draft.
   * @param y the y of the arrow, null for the end of the source
   * @return what was written: reverting takes the message out again
   * @throws IllegalArgumentException if the y is in the header row of an operand, or the diagram can't be laid out */
  public SequenceModelEdits insertDraft(SequenceDiagramModel_V001 model, MessageModel_V001 message, Integer y) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    PushRun run = new PushRun(model, baseline);
    if (y == null) {
      run.edits.add(model.elements, model.elements.size(), message);
      return run.edits;
    }
    InsertionPlace place = InsertionSlot.of(model, baseline, run.baseline, y);
    run.edits.add(place.list, place.index, message);
    run.edits.setY(message, y);
    message.isDraft = true;
    return run.edits;
  }

  /** Puts a new fragment into the model at the place of its y: behind the events above it, inside of the operand which
   * holds that y, as deep as the fragments nest. Nothing else is written, a fragment which is drawn in free room moves
   * nothing.
   * @param fragment has its y
   * @param enclosing the fragments around the place where the box was drawn: the new one goes into their operands, and
   * not into other fragments which stand beside it at that y
   * @return what was written: reverting takes the fragment out again
   * @throws IllegalArgumentException if the y is in the header row of an operand, or the diagram can't be laid out */
  public SequenceModelEdits insertFragment(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment,
                                           Set<FragmentModel_V001> enclosing) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    PushRun run = new PushRun(model, baseline);
    InsertionPlace place = InsertionSlot.of(model, baseline, run.baseline, fragment.y, enclosing::contains);
    run.edits.add(place.list, place.index, fragment);
    return run.edits;
  }

  /** Completes a message which was put into the model by {@link #insertDraft}: the {@code change} gives it its text, its
   * bars and takes the draft mark off, and then the room is made which the message needs, and no more. Everything which
   * follows it in the time moves down together, so no distance between the messages below it changes; bars which reach
   * over the gap get longer because their messages move. Nothing moves if the message fits where it is: its text
   * touches no arrow above or below, and its new bars have room on their lifelines. If the layout fails the solver's
   * writes are taken back, not the change, and the exception goes on.
   * @return what the solver wrote
   * @throws IllegalArgumentException if the diagram can't be laid out */
  public SequenceModelEdits completeInsertion(SequenceDiagramModel_V001 model, MessageModel_V001 message,
                                              Runnable change) {
    SequenceDiagramLayout pending = layouter.apply(model);
    PushRun run = new PushRun(model, pending);
    try {
      change.run();
      new GapOpening(run, layouter, pending, FollowerEvents.afterMessage(model, message)).open();
      settle(run, List.of(new CoverMessages(), new ContainNewSelfCalls()));
    }
    catch (RuntimeException problem) {
      run.edits.revert();
      throw problem;
    }
    return run.edits;
  }

  /** Moves the fragment down by the distance with everything inside of it (rule 21 of the editor specification): the
   * messages inside and the ones at the bars they start move with it, so those bars reach out of the fragment as far as
   * before and the ones which reach in from above get longer; what follows moves down together by as much as it has to to
   * make room, as for a message which is moved down ({@link GapOpening}). No event changes its place in the order.
   * @return what was written, nothing if the distance isn't positive
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits pushFragmentDown(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment, int distance) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    PushRun run = new PushRun(model, baseline);
    if (distance <= 0) {
      return run.edits;
    }
    try {
      FragmentGroup group = FragmentGroup.of(model, baseline, fragment);
      for (EventModel_V001 event : group.placed()) {
        run.place(event, FragmentGroup.placeOf(event, baseline, run.baseline) + distance);
      }
      for (EventModel_V001 event : group.flowing()) {
        run.follow(event, FragmentGroup.placeOf(event, baseline, run.baseline) + distance);
      }
      new GapOpening(run, layouter, baseline, FollowerEvents.afterFragment(model, fragment, group::moves)).open();
      settle(run, List.of(new CoverMessages()));
    }
    catch (RuntimeException problem) {
      run.edits.revert();
      throw problem;
    }
    return run.edits;
  }

  /** Moves the fragment up by the distance, or as far as it can go: it stops at the first thing above it, an event before
   * it or the header row of the operand which holds it. Everything inside moves with it, and nothing else does: what
   * follows stays where it is, the bars which reach out below are shorter by what the fragment has moved.
   * @return what was written, nothing if the fragment can't move up
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits pushFragmentUp(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment, int distance) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    PushRun run = new PushRun(model, baseline);
    if (distance <= 0) {
      return run.edits;
    }
    FragmentGroup group = FragmentGroup.of(model, baseline, fragment);
    Set<EventModel_V001> loosened = group.measured();
    FragmentPassing passing = new FragmentPassing(model, baseline, fragment);
    double reach = Math.min(distance, Math.floor(UpwardLimit.of(model, baseline, layouter, loosened, group.measured(),
      List.of(), scratch -> passing.pass(scratch, Double.NEGATIVE_INFINITY))));
    if (reach <= 0) {
      return run.edits;
    }
    try {
      for (EventModel_V001 event : group.placed()) {
        run.place(event, FragmentGroup.placeOf(event, baseline, run.baseline) - reach);
      }
      for (EventModel_V001 event : group.flowing()) {
        run.follow(event, FragmentGroup.placeOf(event, baseline, run.baseline) - reach);
      }
      passing.pass(run, baseline.areaOf(fragment).box.y - reach);
      settle(run, List.of(new HoldEventsInPlace()));
    }
    catch (RuntimeException problem) {
      run.edits.revert();
      throw problem;
    }
    return run.edits;
  }

  /** Puts the bottom of the fragment at the y, or as high as its content allows (rule 22 of the editor specification, in
   * its simple form): the last operand takes the difference, which is written as its height, or not at all when the
   * content decides. What is inside stays where it is. What follows stays too, but for what the box has grown over, which
   * moves down together by as much as it has to ({@link GapOpening}); no event changes its place.
   * @return what was written, to take back with {@link SequenceModelEdits#revert()}
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits resizeFragmentBottom(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment,
                                                 int wantedBottom) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    PushRun run = new PushRun(model, baseline);
    try {
      FragmentArea area = baseline.areaOf(fragment);
      if (Math.abs(wantedBottom - area.box.getMaxY()) < PushRun.ROUNDING) {
        return run.edits;
      }
      OperandModel_V001 last = fragment.operands.get(fragment.operands.size() - 1);
      double operandTop = area.operands.get(area.operands.size() - 1).box.y;
      run.edits.setOperandHeight(last, null);
      double leastBottom = layouter.apply(model).areaOf(fragment).box.getMaxY();
      double bottom = Math.max(wantedBottom, leastBottom);
      boolean isLeast = bottom <= leastBottom + PushRun.SAME_Y;
      run.edits.setOperandHeight(last, isLeast ? null : (Integer) (int) Math.ceil(bottom - operandTop));
      makeRoomBelow(run, baseline, fragment);
    }
    catch (RuntimeException problem) {
      run.edits.revert();
      throw problem;
    }
    return run.edits;
  }

/** Puts a new operand behind the last one of the fragment, as high as its least height. What follows the fragment stays,
 * but for what the box has grown over, see {@link #resizeFragmentBottom}.
 * @return what was written, to take back with {@link SequenceModelEdits#revert()}
 * @throws IllegalArgumentException as for {@link #pushBarDown} */
public SequenceModelEdits appendOperand(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment,
                                        OperandModel_V001 operand) {
  SequenceDiagramLayout baseline = layouter.apply(model);
  PushRun run = new PushRun(model, baseline);
  try {
    run.edits.add(fragment.operands, fragment.operands.size(), operand);
    makeRoomBelow(run, baseline, fragment);
  }
  catch (RuntimeException problem) {
    run.edits.revert();
    throw problem;
  }
  return run.edits;
}

/** Lets the operand at the index and the one below it change places, with everything inside of them: what has a y of
 * its own moves by the height of the other operand, the rest flows along. The box keeps its height.
 * @return what was written, to take back with {@link SequenceModelEdits#revert()}; the caller looks whether the
 * diagram is all right: bars which run from one operand to the other can run backwards then
 * @throws IllegalArgumentException as for {@link #pushBarDown} */
public SequenceModelEdits swapOperands(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment, int upperIndex) {
  SequenceDiagramLayout baseline = layouter.apply(model);
  PushRun run = new PushRun(model, baseline);
  try {
    FragmentArea area = baseline.areaOf(fragment);
    OperandModel_V001 upper = fragment.operands.get(upperIndex);
    OperandModel_V001 lower = fragment.operands.get(upperIndex + 1);
    double upperHeight = area.operands.get(upperIndex).box.height;
    double lowerHeight = area.operands.get(upperIndex + 1).box.height;
    run.edits.swap(fragment.operands, upperIndex, upperIndex + 1);
    moveContents(run, baseline, upper, lowerHeight);
    moveContents(run, baseline, lower, -upperHeight);
  }
  catch (RuntimeException problem) {
    run.edits.revert();
    throw problem;
  }
  return run.edits;
}

/** Moves what stands in the operand and has a y of its own by the distance; the rest flows along with the operand. */
private void moveContents(PushRun run, SequenceDiagramLayout baseline, OperandModel_V001 operand, double distance) {
  for (Object element : operand.contents()) {
    if (element instanceof EventModel_V001 event && event.y != null) {
      run.place(event, FragmentGroup.placeOf(event, baseline, run.baseline) + distance);
    }
  }
}

/** Lets what follows the fragment, which stays where it is, make room for the box which has grown. */
private void makeRoomBelow(PushRun run, SequenceDiagramLayout baseline, FragmentModel_V001 fragment) {
  run.follow(fragment, baseline.areaOf(fragment).box.y);
  Set<EventModel_V001> contents = Collections.newSetFromMap(new IdentityHashMap<>());
  fragment.contents().forEach(element -> {
    if (element instanceof EventModel_V001 event) {
      contents.add(event);
    }
  });
  new GapOpening(run, layouter, baseline, FollowerEvents.afterFragment(run.model, fragment, contents::contains)).open();
  settle(run, List.of(new CoverMessages()));
}

private List<MessageModel_V001> messagesAt(SequenceDiagramLayout baseline, ActivationModel_V001 bar) {
    ActivationArea area = baseline.areaOf(bar);
    if (area == null) {
      throw new IllegalArgumentException("The diagram has no such activation");
    }
    return List.copyOf(baseline.messagesAtBar(area));
  }

  private SequenceModelEdits pushDown(SequenceDiagramModel_V001 model, int distance,
                                      Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds,
                                      List<Barrier> torn, boolean isMessage) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    PushRun run = new PushRun(model, baseline);
    if (distance <= 0) {
      return run.edits;
    }
    try {
      Set<MessageModel_V001> group = MovingGroup.of(model, baseline, seeds.apply(baseline));
      EndRelease.apply(run, baseline, Barrier.releasedEndsOf(torn));
      for (MessageModel_V001 message : group) {
        run.place(message, run.baseline.of(message) + distance);
      }
      boolean isAlone = isMessage && group.size() == 1;
      DisplacementGuard displacementGuard = new DisplacementGuard(model, group, !isAlone);
      boolean isForbidden = new Rehoming(run, baseline, group, run::desiredY, !isAlone).apply();
      new ReorderMovedDown(group, run::desiredY, Barrier.passedEventsOf(torn)).reorder(run, run.baseline);
      displacementGuard.hold(run, layouter, baseline);
      new GapOpening(run, layouter, baseline, FollowerEvents.afterGroup(run, group)).open();
      settle(run, isAlone ? List.of(new KeepBarBottoms(), new CoverMessages()) : List.of(new CoverMessages()));
      if (isForbidden) {
        run.edits.markForbidden();
      }
    }
    catch (RuntimeException problem) {
      run.edits.revert();
      throw problem;
    }
    return run.edits;
  }

  private double limitOf(SequenceDiagramModel_V001 model,
                         Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds,
                         ToDoubleFunction<SequenceDiagramLayout> cap) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    Set<MessageModel_V001> group = MovingGroup.of(model, baseline, seeds.apply(baseline));
    return Math.min(UpwardLimit.of(model, baseline, layouter, group, List.of()), cap.applyAsDouble(baseline));
  }

  private SequenceModelEdits pushUp(SequenceDiagramModel_V001 model, int distance,
                                    Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds,
                                    ToDoubleFunction<SequenceDiagramLayout> cap, List<Barrier> torn,
                                    boolean mayTear) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    PushRun run = new PushRun(model, baseline);
    if (distance <= 0) {
      return run.edits;
    }
    Set<MessageModel_V001> group = MovingGroup.of(model, baseline, seeds.apply(baseline));
    boolean isAlone = mayTear && group.size() == 1;
    List<Barrier> tearable = isAlone ? Barriers.above(model, baseline, group) : List.of();
    PushRun probe = new PushRun(model, baseline);
    boolean isForbidden;
    double limit;
    try {
      isForbidden = new Rehoming(probe, baseline, group, event -> probe.baseline.of(event) - distance, !isAlone).apply();
      limit = Math.min(UpwardLimit.of(model, baseline, layouter, group, tearable),
        isAlone ? NO_CAP.applyAsDouble(baseline) : cap.applyAsDouble(baseline));
    }
    finally {
      probe.edits.revert();
    }
    double reach = Math.min(distance, Math.floor(limit));
    if (reach <= 0) {
      if (isForbidden) {
        run.edits.markForbidden();
      }
      return run.edits;
    }
    try {
      for (MessageModel_V001 message : group) {
        run.place(message, run.baseline.of(message) - reach);
      }
      isForbidden |= new Rehoming(run, baseline, group, run::desiredY, !isAlone).apply();
      EndRelease.apply(run, baseline, Barrier.releasedEndsOf(torn));
      new ReorderMovedUp(group, run::desiredY, Barrier.passedEventsOf(torn)).reorder(run, run.baseline);
      settle(run, isAlone ? List.of(new HoldEventsInPlace(), new KeepBarBottoms()) : List.of(new HoldEventsInPlace()));
      if (isForbidden) {
        run.edits.markForbidden();
      }
    }
    catch (RuntimeException problem) {
      run.edits.revert();
      throw problem;
    }
    return run.edits;
  }

  private void settle(PushRun run, List<PushRule> activeRules) {
    for (int pass = 0; pass < MAX_PASSES; pass++) {
      SequenceDiagramLayout layout = layouter.apply(run.model);
      EventPlaces places = new EventPlaces(layout);
      boolean written = false;
      for (PushRule rule : activeRules) {
        written = rule.apply(run, layout, places);
        if (written) {
          break;
        }
      }
      if (!written) {
        return;
      }
    }
    throw new IllegalStateException("The push of the diagram doesn't settle");
  }
}
