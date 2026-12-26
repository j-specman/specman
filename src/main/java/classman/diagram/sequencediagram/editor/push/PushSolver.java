package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Writes the edits which insert and complete things in the diagram: a message which the user has drawn (a draft, then its
 * bars), the bars which a torn or re-hung message end needs, and a new fragment. The layout is the judge: the solver
 * writes, lays the diagram out and looks what it did to the events and bars; what follows a new row moves down together by
 * the least distance which makes room ({@link GapOpening}). Moving what exists is done by {@link MessageMover}.
 */
public final class PushSolver {
  private static final int MAX_PASSES = 200;
  private final Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter;

  /** @param layouter lays out a model, throws an IllegalArgumentException if it can't be laid out */
  public PushSolver(Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter) {
    this.layouter = layouter;
  }

  /** @return the mover for messages which move alone, working on the same layouts as this solver */
  public MessageMover messageMover() {
    return new MessageMover(layouter);
  }

  /** @return what stands in the way of the message when it is pulled down, with what moves with it, nearest first: ask on
   * the diagram as it was when the mouse went down.
   * @throws IllegalArgumentException if the diagram can't be laid out */
  public List<Barrier> barriersBelow(SequenceDiagramModel_V001 model, MessageModel_V001 message) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    Set<MessageModel_V001> group = MovingGroup.of(model, baseline, List.of(message));
    return group.size() > 1 ? List.of() : Barriers.below(model, baseline, group);
  }

  /** Gives the released ends the bars they need, when the user lets go: the activations are added to the model, and the
   * events which follow move down together as far as they need to, as for a new message ({@link #completeInsertion}).
   * Ends which hang at a bar of the new place already need nothing.
   * @param released the ends which {@link MessageMover} released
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

  /** @return true if the bar can be hung onto the lifeline by {@link #hangBar}: it is another lifeline, no self message
   * binds the bar to another one, the lifeline exists over the span of the bar and has room for it
   * @throws IllegalArgumentException if the bar isn't one of the diagram, or the diagram can't be laid out */
  public boolean canHangBar(SequenceDiagramModel_V001 model, ActivationModel_V001 bar, String lifelineId) {
    return new BarHanging(layouter.apply(model), bar).fitsOn(lifelineId);
  }

  /** @return true if a self message started the bar, so that it belongs to the bar of that message and can't be hung onto
   * another lifeline
   * @throws IllegalArgumentException if the bar isn't one of the diagram, or the diagram can't be laid out */
  public boolean isBarBound(SequenceDiagramModel_V001 model, ActivationModel_V001 bar) {
    return new BarHanging(layouter.apply(model), bar).isBound();
  }

  /** Hangs the bar onto another lifeline, at the y it has: the bar, the bars inside of it and the ends of all the messages
   * at them get the lifeline, nothing else is written, no y moves.
   * @return what was written, to take it back with {@link SequenceModelEdits#revert()}; if the layout fails, the writes
   * are taken back and the exception goes on
   * @throws IllegalArgumentException if the bar can't be hung there, see {@link #canHangBar}, or the diagram can't be
   * laid out */
  public SequenceModelEdits hangBar(SequenceDiagramModel_V001 model, ActivationModel_V001 bar, String lifelineId) {
    BarHanging hanging = new BarHanging(layouter.apply(model), bar);
    if (!hanging.fitsOn(lifelineId)) {
      throw new IllegalArgumentException("The bar doesn't fit onto the lifeline");
    }
    SequenceModelEdits edits = new SequenceModelEdits();
    try {
      hanging.hangOnto(lifelineId, edits);
      layouter.apply(model);
    }
    catch (RuntimeException problem) {
      edits.revert();
      throw problem;
    }
    return edits;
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

  /** @return what stands in the way of the message when it is pulled up, with what moves with it, nearest first: ask on
   * the diagram as it was when the mouse went down.
   * @throws IllegalArgumentException if the diagram can't be laid out */
  public List<Barrier> barriersAbove(SequenceDiagramModel_V001 model, MessageModel_V001 message) {
    SequenceDiagramLayout baseline = layouter.apply(model);
    Set<MessageModel_V001> group = MovingGroup.of(model, baseline, List.of(message));
    return group.size() > 1 ? List.of() : Barriers.above(model, baseline, group);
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
    InsertionPlace place = InsertionSlot.of(model, baseline, run.baseline, y, Set.of(), reachOf(baseline, message, y));
    run.edits.add(place.list, place.index, message);
    run.edits.setY(message, y);
    message.isDraft = true;
    return run.edits;
  }

  /** @return what the message takes up sideways: from its first to its last end at a lifeline or a dot, so that a
   * fragment which it is beside is no place for it; null if no end is known */
  private static Rectangle2D reachOf(SequenceDiagramLayout baseline, MessageModel_V001 message, int y) {
    List<Double> xs = new ArrayList<>();
    for (String id : new String[] {message.fromId, message.toId}) {
      LifelineArea lifeline = id == null ? null : baseline.lifelineAreaWithId(id);
      if (lifeline != null) {
        xs.add(lifeline.centerX());
      }
    }
    if (message.openEndX != null) {
      xs.add((double) message.openEndX);
    }
    if (xs.isEmpty()) {
      return null;
    }
    double least = Collections.min(xs);
    return new Rectangle2D.Double(least, y, Collections.max(xs) - least, 0);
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
      settle(run, List.of(new CoverMessages(), new ContainSelfCalls()));
    }
    catch (RuntimeException problem) {
      run.edits.revert();
      throw problem;
    }
    return run.edits;
  }

  /** Lets the bars reach down to the messages which the layout has moved down on its own, as it does for the rows beside
   * a fragment which a dragged lifeline makes wider: a bar which a moved message hangs at gets longer, so that the
   * message doesn't hang in the air. Nothing is written for messages which didn't move.
   * @param baseline the layout of the diagram before the change which moved the rows
   * @return what was written, to take it back with {@link SequenceModelEdits#revert()}; if the layout fails, the writes
   * are taken back and the exception goes on
   * @throws IllegalArgumentException if the diagram can't be laid out */
  public SequenceModelEdits coverMovedMessages(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline) {
    PushRun run = new PushRun(model, baseline);
    try {
      settle(run, List.of(new CoverMessages()));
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
