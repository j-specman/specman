package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Works out what moving a bar or a message down or up does to the rest of the diagram (rules 5 to 8 and 10 of the editor
 * specification, and the page of details on dragging up) and writes it to the model: the {@code y} of what moves, the
 * extension of the bars which have to reach further down, and the place of events in the source. The layout is the judge:
 * the solver writes, lays the diagram out and looks what it did to the events and bars. Down, it repeats until no rule
 * finds anything more to do, which ends because only things move down. Up, nothing is pulled along: the group which
 * moves goes as far as {@link UpwardLimit} says and the rest stays.
 */
public final class PushSolver {
  private static final int MAX_PASSES = 200;
  private final Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter;
  private final List<PushRule> rules = List.of(new HoldEventsInPlace(), new CarryInitiatedActivations(),
    new CoverMessages(), new ReorderUnrelatedEvents());
  private final List<PushRule> rulesForUpwards = List.of(new HoldEventsInPlace());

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
   * of them meets what stays, the row of the event before it on a lifeline, an operand, or the heads. Compute it before
   * the first push of a gesture, or after taking back the last one.
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public double upwardLimitOfBar(SequenceDiagramModel_V001 model, ActivationModel_V001 bar) {
    return limitOf(model, baseline -> messagesAt(baseline, bar));
  }

  /** @return how far the message can move up, with what moves with it, see {@link #upwardLimitOfBar} */
  public double upwardLimitOfMessage(SequenceDiagramModel_V001 model, MessageModel_V001 message) {
    return limitOf(model, baseline -> List.of(message));
  }

  /** Moves the bar up by the distance, or as far as it can go, with all the messages at it. Nothing else moves: what
   * would have followed the moved messages up stays where it was.
   * @return what was written, nothing if the distance isn't positive or the bar can't move
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits pushBarUp(SequenceDiagramModel_V001 model, ActivationModel_V001 bar, int distance) {
    return pushUp(model, distance, baseline -> messagesAt(baseline, bar));
  }

  /** Moves the message up by the distance, or as far as it can go, see {@link #pushBarUp}.
   * @return what was written, nothing if the distance isn't positive or the message can't move
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits pushMessageUp(SequenceDiagramModel_V001 model, MessageModel_V001 message, int distance) {
    return pushUp(model, distance, baseline -> List.of(message));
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
      for (MessageModel_V001 seed : seeds.apply(baseline)) {
        run.raise(seed, run.baseline.of(seed) + distance, run.baseline);
      }
      settle(run, rules);
    }
    catch (RuntimeException problem) {
      run.edits.revert();
      throw problem;
    }
    return run.edits;
  }

  private double limitOf(SequenceDiagramModel_V001 model,
                         Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    Set<MessageModel_V001> group = MovingGroup.of(model, baseline, seeds.apply(baseline));
    return UpwardLimit.of(model, baseline, layouter, group);
  }

  private SequenceModelEdits pushUp(SequenceDiagramModel_V001 model, int distance,
                                    Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    PushRun run = new PushRun(model, baseline);
    if (distance <= 0) {
      return run.edits;
    }
    Set<MessageModel_V001> group = MovingGroup.of(model, baseline, seeds.apply(baseline));
    double reach = Math.min(distance, Math.floor(UpwardLimit.of(model, baseline, layouter, group)));
    if (reach <= 0) {
      return run.edits;
    }
    try {
      for (MessageModel_V001 message : group) {
        run.place(message, run.baseline.of(message) - reach);
      }
      new ReorderMovedUp(group, run::desiredY).reorder(run, run.baseline);
      settle(run, rulesForUpwards);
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
