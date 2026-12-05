package classman.sequencediagram.editor;

import classman.sequencediagram.editor.push.Barrier;
import classman.sequencediagram.editor.push.MessageMover;
import classman.sequencediagram.editor.push.Pull;
import classman.sequencediagram.editor.push.PushSolver;
import classman.sequencediagram.editor.push.ReleasedEnd;
import classman.sequencediagram.editor.push.SequenceModelEdits;
import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/** The dragging of the arrow of a message up or down (rules 6, 10 and 11 of the editor specification): the bar which the
 * message starts goes with it, and so does everything at that bar. Down it is held at the places where something would
 * change in what the diagram says: at the bottom of a bar it hangs at, and in front of the next event on its lifelines.
 * Only when the user pulls on until the mouse is past the line of the event, or a good stretch further for a bar, it tears
 * through: it goes behind the event, and its end leaves
 * the bar. The ends which have left hang where they are, and when the user lets go they get the bars they need, see
 * {@link #finish()}. Up it is the same the other way round, held at the top of a bar and behind the previous event, and
 * at the heads and the fragments for good. */
class MessageDrag extends PushDrag {
  private final SequenceDiagramModel_V001 model;
  private final MessageModel_V001 message;
  private final PushSolver solver;
  private final MessageMover mover;
  private final Supplier<NewBars> newBars;
  private List<Barrier> barriersBelow;
  private List<Barrier> barriersAbove;
  private List<Barrier> tornBelow = List.of();
  private List<Barrier> tornAbove = List.of();
  private List<ReleasedEnd> released = List.of();
  private Boolean movesOnGeometry;

  /** @param newBars gives the helper which prepares the activations to add at the end of the drag */
  MessageDrag(SequenceDiagramModel_V001 model, MessageModel_V001 message, PushSolver solver, double pressedY,
              Supplier<NewBars> newBars) {
    super(model, pressedY);
    this.model = model;
    this.message = message;
    this.solver = solver;
    this.mover = solver.messageMover();
    this.newBars = newBars;
  }

  @Override
  protected SequenceModelEdits pushDown(int distance) {
    if (barriersBelow == null) {
      barriersBelow = solver.barriersBelow(model, message);
    }
    Pull pull = Pull.of(distance, barriersBelow, tornBelow);
    return pushHeld(true, reachOf(pull), pull.torn);
  }

  @Override
  protected SequenceModelEdits pushUp(int distance) {
    if (barriersAbove == null) {
      barriersAbove = solver.barriersAbove(model, message);
    }
    Pull pull = Pull.of(distance, barriersAbove, tornAbove);
    return pushHeld(false, reachOf(pull), pull.torn);
  }

  /** @param torn the barriers the mouse position has torn through */
  private SequenceModelEdits pushHeld(boolean isDown, int reach, List<Barrier> torn) {
    Supplier<SequenceModelEdits> pushToPlace = () -> {
      setTorn(isDown, torn);
      return push(isDown, reach, torn);
    };
    return stayAtAllowedPlace(pushToPlace.get(), movesOnGeometry(), pushToPlace);
  }

  private void setTorn(boolean isDown, List<Barrier> torn) {
    if (isDown) {
      tornBelow = torn;
    }
    else {
      tornAbove = torn;
    }
  }

  private SequenceModelEdits push(boolean isDown, int reach, List<Barrier> torn) {
    SequenceModelEdits edits;
    if (movesOnGeometry()) {
      edits = isDown ? mover.down(model, message, reach, torn) : mover.up(model, message, reach, torn);
    }
    else {
      edits = isDown ? solver.pushMessageDown(model, message, reach, torn)
        : solver.pushMessageUp(model, message, reach, torn);
    }
    released = edits.isEmpty() ? List.of() : Barrier.releasedEndsOf(torn);
    return edits;
  }

  /** @return true if the message is moved on the geometry, see {@link MessageMover}; asked before the first move, while
   * the model is as it was at the press */
  private boolean movesOnGeometry() {
    if (movesOnGeometry == null) {
      movesOnGeometry = mover.movesOnGeometry(model, message);
    }
    return movesOnGeometry;
  }

  /** @return the whole distance which the group is moved: held, it doesn't go beyond the barrier, else it is at least there */
  private static int reachOf(Pull pull) {
    return (int) (pull.isHeld ? Math.floor(pull.position) : Math.ceil(pull.position));
  }

  /** Gives the ends which have left their bars the bars they need: where no bar is at the new place of an end, a short
   * one starts there, and a synchronous call gets a nested bar of its own at its target. An end at a bar there is already
   * names that bar later, when the change is reported. */
  @Override
  public void finish() {
    if (released.isEmpty()) {
      return;
    }
    SequenceModelEdits added = solver.completeRelease(model, released, this::activationsToAdd);
    adopt(added);
  }

  private List<ActivationModel_V001> activationsToAdd(SequenceDiagramLayout layout) {
    NewBars prepared = newBars.get();
    List<ActivationModel_V001> activations = new ArrayList<>();
    for (MessageModel_V001 leaving : ReleasedEnd.messagesOf(released)) {
      Set<String> staying = lifelinesStayingAt(leaving);
      activations.addAll(ImplicitActivations.preparedForNewMessage(leaving, layout, staying, prepared));
    }
    return activations;
  }

  /** @return the IDs of the lifelines at whose end the message stays in its bar: those it needs no bar at */
  private Set<String> lifelinesStayingAt(MessageModel_V001 leaving) {
    Set<String> staying = new HashSet<>();
    staying.add(leaving.fromId);
    staying.add(leaving.toId);
    for (ReleasedEnd end : released) {
      if (end.message == leaving) {
        staying.remove(end.lifelineId());
      }
    }
    return staying;
  }
}
