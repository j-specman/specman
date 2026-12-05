package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.FragmentArea;
import classman.sequencediagram.render.OperandArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.Set;
import java.util.function.Function;

/**
 * Messages which are pulled down push nothing which they can't pass. A message which stays in its operand must not make
 * the operand bigger, and a message which stays in front of a fragment must not push the fragment down: it waits higher, as
 * high as there is room for it, until the mouse is past the bottom of the operand or the fragment and the message goes out
 * (see {@link Rehoming}). The layout tells how much the operand has grown or the fragment has been pushed, and the messages
 * are held that much higher. The operand which counts is the one which holds the message now, after it has been moved
 * into another one, so an operand which takes a message in is kept from growing as well.
 */
final class DisplacementGuard {
  private static final int MAX_PASSES = 4;
  private final SequenceDiagramModel_V001 model;
  private final Set<MessageModel_V001> group;
  private final boolean carriesFragments;
  private final SourceNesting nesting;

  /** @param carriesFragments false for a single message which is pulled by itself, see {@link Rehoming} */
  DisplacementGuard(SequenceDiagramModel_V001 model, Set<MessageModel_V001> group, boolean carriesFragments) {
    this.model = model;
    this.group = group;
    this.carriesFragments = carriesFragments;
    this.nesting = new SourceNesting(model);
  }

  /** Holds the messages which have made their operand grow, as often as it takes.
   * @param baseline the layout of the model before the push
   * @return true if a message has been held */
  boolean hold(PushRun run, Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter,
               SequenceDiagramLayout baseline) {
    CarriedFragments carried = new CarriedFragments(model, nesting, carriesFragments ? group : Set.of());
    boolean hasHeld = false;
    for (int pass = 0; pass < MAX_PASSES; pass++) {
      SequenceDiagramLayout now = layouter.apply(model);
      boolean isHeld = false;
      for (EventModel_V001 event : model.timeline()) {
        isHeld |= holdIfGrown(run, event, now, baseline, carried);
      }
      isHeld |= holdBehindPushedFragment(run, now, baseline, carried);
      hasHeld |= isHeld;
      if (!isHeld) {
        break;
      }
    }
    return hasHeld;
  }

  private boolean holdIfGrown(PushRun run, EventModel_V001 event, SequenceDiagramLayout now,
                              SequenceDiagramLayout baseline, CarriedFragments carried) {
    boolean isMoving = event instanceof MessageModel_V001 message && group.contains(message);
    OperandModel_V001 home = isMoving ? nesting.homeOf(event) : null;
    if (home == null || carried.containList(home.events)) {
      return false;
    }
    double growth = bottomOf(now, home) - bottomOf(baseline, home);
    double floor = run.baseline.of(event);
    if (growth <= PushRun.ROUNDING || run.desiredY(event) <= floor) {
      return false;
    }
    run.place(event, Math.max(floor, run.desiredY(event) - Math.ceil(growth)));
    return true;
  }

  /** Holds the messages of the group which are in no operand-moving fragment by the distance which a fragment, which holds
   * none of them, has been pushed down. */
  private boolean holdBehindPushedFragment(PushRun run, SequenceDiagramLayout now, SequenceDiagramLayout baseline,
                                           CarriedFragments carried) {
    double pushed = 0;
    for (FragmentArea area : now.fragmentAreas) {
      FragmentArea before = baseline.areaOf(area.fragment);
      if (before != null && !carried.contain(area.fragment) && !holdsMessageOfGroup(area.fragment)) {
        pushed = Math.max(pushed, area.box.y - before.box.y);
      }
    }
    if (pushed <= PushRun.ROUNDING) {
      return false;
    }
    boolean isHeld = false;
    for (EventModel_V001 event : model.timeline()) {
      boolean isFree = event instanceof MessageModel_V001 message && group.contains(message)
        && !carried.containList(nesting.listOf(message));
      double floor = run.baseline.of(event);
      if (isFree && run.desiredY(event) > floor) {
        run.place(event, Math.max(floor, run.desiredY(event) - Math.ceil(pushed)));
        isHeld = true;
      }
    }
    return isHeld;
  }

  private boolean holdsMessageOfGroup(FragmentModel_V001 fragment) {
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
