package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.List;
import java.util.function.Function;

/**
 * Works out what moving a bar or a message down does to the rest of the diagram (rules 5 to 8 and 10 of the editor
 * specification) and writes it to the model: the {@code y} of what moves, the extension of the bars which have to reach
 * further down, and the place of events in the source. The layout is the judge: the solver writes, lays the diagram out
 * and looks what it did to the events and bars, until no rule finds anything more to do. Only things move down, which is
 * why that ends.
 */
public final class PushSolver {
  private static final int MAX_PASSES = 200;
  private final Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter;
  private final List<PushRule> rules = List.of(new HoldEventsInPlace(), new CarryInitiatedActivations(),
    new CoverMessages(), new ReorderUnrelatedEvents());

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
    return push(model, distance, baseline -> {
      ActivationArea area = baseline.areaOf(bar);
      if (area == null) {
        throw new IllegalArgumentException("The diagram has no such activation");
      }
      return List.copyOf(baseline.messagesAtBar(area));
    });
  }

  /** Moves the message down by the distance, with what moves with it: the activation it starts.
   * @return what was written, nothing if the distance isn't positive
   * @throws IllegalArgumentException as for {@link #pushBarDown} */
  public SequenceModelEdits pushMessageDown(SequenceDiagramModel_V001 model, MessageModel_V001 message, int distance) {
    return push(model, distance, baseline -> List.of(message));
  }

  private SequenceModelEdits push(SequenceDiagramModel_V001 model, int distance,
                                  Function<SequenceDiagramLayout, List<MessageModel_V001>> seeds) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    PushRun run = new PushRun(model, baseline);
    if (distance <= 0) {
      return run.edits;
    }
    try {
      EventPlaces places = run.baseline;
      for (MessageModel_V001 seed : seeds.apply(baseline)) {
        run.raise(seed, run.baseline.of(seed) + distance, places);
      }
      settle(run);
    }
    catch (RuntimeException problem) {
      run.edits.revert();
      throw problem;
    }
    return run.edits;
  }

  private void settle(PushRun run) {
    for (int pass = 0; pass < MAX_PASSES; pass++) {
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
    throw new IllegalStateException("The push of the diagram doesn't settle");
  }
}
