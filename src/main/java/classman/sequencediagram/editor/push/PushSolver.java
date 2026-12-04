package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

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

  /** Moves the bar down by the distance with all the messages at it, in the units of the diagram.
   * @return what was written, to take it back with {@link SequenceModelEdits#revert()}; nothing if the distance isn't
   * positive
   * @throws IllegalArgumentException if the activation isn't one of the model, or the diagram can't be laid out after
   * the push; the model is as before then */
  public SequenceModelEdits pushBarDown(SequenceDiagramModel_V001 model, ActivationModel_V001 bar, int distance) {
    return pushDown(model, distance, baseline -> messagesAt(baseline, bar));
  }

  /** Moves the message down by the distance, with what moves with it: the activation it starts.
   * @return what was written, nothing if the distance isn't positive
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits pushMessageDown(SequenceDiagramModel_V001 model, MessageModel_V001 message, int distance) {
    return pushDown(model, distance, baseline -> List.of(message));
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

  /** @return how far the message can move down with what moves with it (the bar which it starts, and all the messages at
   * that bar) without leaving a bar which stays: the messages stop a gap above the bottom of the bars they hang at. Compute
   * it before the first push of a gesture, or after taking back the last one.
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public double downwardLimitOfMessage(SequenceDiagramModel_V001 model, MessageModel_V001 message) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    return HangingBars.down(baseline, MovingGroup.of(model, baseline, List.of(message)));
  }

  /** Moves the bar up by the distance, or as far as it can go, with all the messages at it. Nothing else moves: what
   * would have followed the moved messages up stays where it was.
   * @return what was written, nothing if the distance isn't positive or the bar can't move
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits pushBarUp(SequenceDiagramModel_V001 model, ActivationModel_V001 bar, int distance) {
    Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds = baseline -> messagesAt(baseline, bar);
    return pushUp(model, distance, seeds,
      upwardCap(model, seeds, baseline -> NestedBarLimits.of(model, baseline, bar).up()));
  }

  /** Moves the message up by the distance, or as far as it can go, see {@link #pushBarUp}.
   * @return what was written, nothing if the distance isn't positive or the message can't move
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits pushMessageUp(SequenceDiagramModel_V001 model, MessageModel_V001 message, int distance) {
    Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds = baseline -> List.of(message);
    return pushUp(model, distance, seeds, upwardCap(model, seeds, NO_CAP));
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
      settle(run, List.of(new CoverMessages()));
    }
    catch (RuntimeException problem) {
      run.edits.revert();
      throw problem;
    }
    return run.edits;
  }

  private List<MessageModel_V001> messagesAt(SequenceDiagramLayout baseline, ActivationModel_V001 bar) {
    ActivationArea area = baseline.areaOf(bar);
    if (area == null) {
      throw new IllegalArgumentException("The diagram has no such activation");
    }
    return List.copyOf(baseline.messagesAtBar(area));
  }

  private SequenceModelEdits pushDown(SequenceDiagramModel_V001 model, int distance,
                                      Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    PushRun run = new PushRun(model, baseline);
    if (distance <= 0) {
      return run.edits;
    }
    try {
      Set<MessageModel_V001> group = MovingGroup.of(model, baseline, seeds.apply(baseline));
      for (MessageModel_V001 message : group) {
        run.place(message, run.baseline.of(message) + distance);
      }
      new ReorderMovedDown(group, run::desiredY).reorder(run, run.baseline);
      new GapOpening(run, layouter, baseline, FollowerEvents.afterGroup(run, group)).open();
      settle(run, List.of(new CoverMessages()));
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
    return Math.min(UpwardLimit.of(model, baseline, layouter, group), cap.applyAsDouble(baseline));
  }

  private SequenceModelEdits pushUp(SequenceDiagramModel_V001 model, int distance,
                                    Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds,
                                    ToDoubleFunction<SequenceDiagramLayout> cap) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    PushRun run = new PushRun(model, baseline);
    if (distance <= 0) {
      return run.edits;
    }
    Set<MessageModel_V001> group = MovingGroup.of(model, baseline, seeds.apply(baseline));
    double limit = Math.min(UpwardLimit.of(model, baseline, layouter, group), cap.applyAsDouble(baseline));
    double reach = Math.min(distance, Math.floor(limit));
    if (reach <= 0) {
      return run.edits;
    }
    try {
      for (MessageModel_V001 message : group) {
        run.place(message, run.baseline.of(message) - reach);
      }
      new ReorderMovedUp(group, run::desiredY).reorder(run, run.baseline);
      settle(run, List.of(new HoldEventsInPlace()));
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
