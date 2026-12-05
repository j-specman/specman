package classman.sequencediagram.editor.push;

import classman.sequencediagram.editor.session.SessionGeometry;
import classman.sequencediagram.editor.session.StructureDerivation;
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

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Moves a message which is alone (it starts no bar with other messages at it) up or down on the geometry of the settled
 * diagram. The wanted y comes from the mouse distance: down as it is, up as far as {@link UpwardLimit} lets it. The
 * structure is derived from that y ({@link StructureDerivation}), the settler pushes what stands too near down together
 * and writes the y of every row, and the rules for bars which the user has tuned (bars keep their bottom, bars reach the
 * messages which have left them) follow. A message does not make an operand bigger and does not push a fragment down: it
 * waits higher, as high as there is room for it, until the mouse has gone past the bottom of the operand or the fragment
 * and the message goes out. A y in the header row of an operand, or in a fragment which doesn't cover both lifelines of
 * the message, takes the message nowhere: nothing moves and the edits are marked as forbidden.
 */
public final class MessageMover {
  private static final int MAX_PASSES = 200;
  private static final int MAX_HOLDS = 4;
  private static final List<PushRule> RULES_DOWN = List.of(new KeepBarBottoms(), new CoverMessages());
  private static final List<PushRule> RULES_UP = List.of(new KeepBarBottoms());
  private final Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter;
  private final SequenceSettler settler;

  /** @param layouter lays out a model, throws an IllegalArgumentException if it can't be laid out */
  public MessageMover(Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter) {
    this.layouter = layouter;
    this.settler = new SequenceSettler(layouter);
  }

  /** @return true if the message moves alone: it starts no bar which has other messages at it */
  public boolean isAlone(SequenceDiagramModel_V001 model, MessageModel_V001 message) {
    return MovingGroup.of(model, layouter.apply(model), List.of(message)).size() == 1;
  }

  /** Moves the message down by the distance, and lets it tear through the barriers, see {@link PushSolver}.
   * @return what was written, to take back with {@link SequenceModelEdits#revert()}; nothing if the distance isn't positive
   * @throws IllegalArgumentException if the diagram can't be laid out; the model is as before then */
  public SequenceModelEdits down(SequenceDiagramModel_V001 model, MessageModel_V001 message, int distance,
                                 List<Barrier> torn) {
    return move(model, message, distance, true, torn);
  }

  /** Moves the message up by the distance, or as far as it can go, see {@link #down}. */
  public SequenceModelEdits up(SequenceDiagramModel_V001 model, MessageModel_V001 message, int distance,
                               List<Barrier> torn) {
    return move(model, message, distance, false, torn);
  }

  private SequenceModelEdits move(SequenceDiagramModel_V001 model, MessageModel_V001 message, int distance,
                                  boolean isDown, List<Barrier> torn) {
    SequenceModelEdits all = new SequenceModelEdits();
    if (distance <= 0) {
      return all;
    }
    try {
      settler.settle(model, all::setY);
      SequenceDiagramLayout baseline = layouter.apply(model);
      double start = new EventPlaces(baseline).of(message);
      double reach = isDown ? distance : reachUp(model, baseline, message, distance);
      SequenceModelEdits made = reach > 0
        ? settledMove(model, baseline, message, start, isDown ? start + reach : start - reach, torn, isDown)
        : new SequenceModelEdits();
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

  /** @return how far the message can go up: the least of the distance and what the heads and fragments let it, measured
   * on the model with the message in the place which the distance asks for */
  private double reachUp(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline, MessageModel_V001 message,
                         int distance) {
    Set<MessageModel_V001> group = Set.of(message);
    List<Barrier> tearable = Barriers.above(model, baseline, group);
    double start = new EventPlaces(baseline).of(message);
    SequenceModelEdits probe = new SequenceModelEdits();
    try {
      probe.append(derived(model, baseline, message, start - distance, start - distance,
        Barrier.passedEventsOf(tearable)));
      return Math.min(distance, Math.floor(UpwardLimit.of(model, baseline, layouter, group, tearable)));
    }
    catch (IllegalArgumentException headerRow) {
      return distance;
    }
    finally {
      probe.revert();
    }
  }

  /** Puts the message into the structure where the wanted y says, at that y or as high as it may wait, and makes the
   * diagram settled again. */
  private SequenceModelEdits settledMove(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline,
                                         MessageModel_V001 message, double start, double wanted, List<Barrier> torn,
                                         boolean isDown) {
    double y = wanted;
    SequenceModelEdits attempt = attempt(model, baseline, message, y, wanted, torn, isDown);
    for (int hold = 0; isDown && hold < MAX_HOLDS && !attempt.isForbidden() && y > start; hold++) {
      double held = heldAmount(model, baseline, message);
      if (held <= PushRun.ROUNDING) {
        break;
      }
      attempt.revert();
      y = Math.max(start, y - Math.ceil(held));
      attempt = attempt(model, baseline, message, y, wanted, torn, isDown);
    }
    return attempt;
  }

  private SequenceModelEdits attempt(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline,
                                     MessageModel_V001 message, double y, double structureY, List<Barrier> torn,
                                     boolean isDown) {
    PushRun run = new PushRun(model, baseline);
    if (isPlaced(run, baseline, message, y, structureY, torn)) {
      raiseToLeastPlace(run, message);
      settle(run, isDown ? RULES_DOWN : RULES_UP);
    }
    else {
      run.edits.revert();
      run.edits.markForbidden();
    }
    return run.edits;
  }

  /** Lifts the message to the least place which the layout gives it where it is now, by itself: what stands below it is
   * pushed by the settler only as far as the message at its place really touches it. Without this the settler would
   * take the shortfall of the message as the distance by which everything below has to move, and the rows below would
   * move up again while the mouse goes on down. */
  private void raiseToLeastPlace(PushRun run, MessageModel_V001 message) {
    double place = layouter.apply(run.model).rowYOf(message);
    if (place > message.y + PushRun.SAME_Y) {
      run.edits.setY(message, (int) Math.ceil(place));
    }
  }

  /** Releases the torn ends and puts the message into the structure where its y says.
   * @return false if no place can take it: the header row of an operand, or a fragment which doesn't cover the message */
  private boolean isPlaced(PushRun run, SequenceDiagramLayout baseline, MessageModel_V001 message, double y,
                           double structureY, List<Barrier> torn) {
    EndRelease.apply(run, baseline, Barrier.releasedEndsOf(torn));
    try {
      run.edits.append(derived(run.model, baseline, message, y, structureY, Barrier.passedEventsOf(torn)));
    }
    catch (IllegalArgumentException headerRow) {
      return false;
    }
    return isCovered(run.model, message);
  }

  /** @param y the y which is written
   * @param structureY the y which tells where the message belongs in the structure
   * @throws IllegalArgumentException if the structure y is in the header row of an operand */
  private static SequenceModelEdits derived(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline,
                                            MessageModel_V001 message, double y, double structureY,
                                            Set<EventModel_V001> passed) {
    return new StructureDerivation(model, new SessionGeometry(model, baseline))
      .derive(Map.of(message, y), Map.of(message, structureY), passed);
  }

  /** @return false if a fragment around the message covers lifelines of the diagram but not both ends of the message: its
   * box would have to grow to the lifeline, which the user doesn't want */
  private static boolean isCovered(SequenceDiagramModel_V001 model, MessageModel_V001 message) {
    SourceNesting nesting = new SourceNesting(model);
    for (FragmentModel_V001 fragment : nesting.fragmentsAround(nesting.listOf(message))) {
      Set<String> covered = FragmentCoverage_V001.of(model, fragment);
      boolean isOutside = message.fromId != null && !covered.contains(message.fromId)
        || message.toId != null && !covered.contains(message.toId);
      if (!covered.isEmpty() && isOutside) {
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

  /** @return how far the operand which holds the message has grown, or a fragment which doesn't hold it has been pushed
   * down, by what is written to the model now: the message has to wait that much higher */
  private double heldAmount(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline,
                            MessageModel_V001 message) {
    SequenceDiagramLayout now = layouter.apply(model);
    double held = 0;
    OperandModel_V001 home = new SourceNesting(model).homeOf(message);
    if (home != null) {
      held = Math.max(held, bottomOf(now, home) - bottomOf(baseline, home));
    }
    for (FragmentArea area : now.fragmentAreas) {
      FragmentArea before = baseline.areaOf(area.fragment);
      if (before != null && !holds(area.fragment, message)) {
        held = Math.max(held, area.box.y - before.box.y);
      }
    }
    return held;
  }

  private static boolean holds(FragmentModel_V001 fragment, MessageModel_V001 message) {
    return fragment.contents().stream().anyMatch(element -> element == message);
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
