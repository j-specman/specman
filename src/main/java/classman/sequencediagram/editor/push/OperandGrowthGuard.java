package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.FragmentArea;
import classman.sequencediagram.render.OperandArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * A message which is pulled down and stays in its operand must not make the operand bigger: it waits higher, as high as
 * the operand has room for it, until the mouse is past the bottom of the operand and the message goes out (see
 * {@link Rehoming}). The layout tells how much the operand has grown, and the message is held that much higher. Made before
 * the push, because it needs to know which operand each message was in.
 */
final class OperandGrowthGuard {
  private static final int MAX_PASSES = 4;
  private final SequenceDiagramModel_V001 model;
  private final Set<MessageModel_V001> group;
  private final SourceNesting nesting;
  private final Map<MessageModel_V001, OperandModel_V001> homes = new IdentityHashMap<>();

  OperandGrowthGuard(SequenceDiagramModel_V001 model, Set<MessageModel_V001> group) {
    this.model = model;
    this.group = group;
    this.nesting = new SourceNesting(model);
    for (MessageModel_V001 message : group) {
      OperandModel_V001 home = nesting.homeOf(message);
      if (home != null) {
        homes.put(message, home);
      }
    }
  }

  /** Holds the messages which have made their operand grow, as often as it takes.
   * @param baseline the layout of the model before the push
   * @return true if a message has been held */
  boolean hold(PushRun run, Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter,
               SequenceDiagramLayout baseline) {
    CarriedFragments carried = new CarriedFragments(model, nesting, group);
    boolean hasHeld = false;
    for (int pass = 0; pass < MAX_PASSES; pass++) {
      SequenceDiagramLayout now = layouter.apply(model);
      boolean isHeld = false;
      for (EventModel_V001 event : model.timeline()) {
        isHeld |= holdIfGrown(run, event, now, baseline, carried);
      }
      hasHeld |= isHeld;
      if (!isHeld) {
        break;
      }
    }
    return hasHeld;
  }

  private boolean holdIfGrown(PushRun run, EventModel_V001 event, SequenceDiagramLayout now,
                              SequenceDiagramLayout baseline, CarriedFragments carried) {
    OperandModel_V001 home = event instanceof MessageModel_V001 message ? homes.get(message) : null;
    if (home == null || nesting.listOf(event) != home.events || carried.containList(home.events)) {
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
