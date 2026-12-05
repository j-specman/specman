package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.List;
import java.util.Set;

/** What a drag moves up or down: a message with everything which goes with it, or a bar with all the messages at it. */
final class Movement {
  private final MessageModel_V001 message;
  private final ActivationModel_V001 bar;

  private Movement(MessageModel_V001 message, ActivationModel_V001 bar) {
    this.message = message;
    this.bar = bar;
  }

  static Movement ofMessage(MessageModel_V001 message) {
    return new Movement(message, null);
  }

  static Movement ofBar(ActivationModel_V001 bar) {
    return new Movement(null, bar);
  }

  /** @return the messages which move together, see {@link MovingGroup}
   * @throws IllegalArgumentException if the bar isn't one of the layout */
  Set<MessageModel_V001> group(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout) {
    return MovingGroup.of(model, layout, seeds(layout));
  }

  /** @return true if a message is dragged and nothing goes with it: it may tear through barriers and leave its bars */
  boolean isLoneMessage(Set<MessageModel_V001> group) {
    return message != null && group.size() == 1;
  }

  /** @return how far the group can move up because of the bars next to it: it stays a gap below the bars of its
   * lifelines above it and, for a bar which a self message started, a distance below the start of the outer bar (rule 9).
   * A message which tears through has no such limit. */
  double upwardCap(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, Set<MessageModel_V001> group) {
    if (isLoneMessage(group)) {
      return Double.POSITIVE_INFINITY;
    }
    double cap = HangingBars.up(layout, group);
    return bar == null ? cap : Math.min(cap, NestedBarLimits.of(model, layout, bar).up());
  }

  private List<MessageModel_V001> seeds(SequenceDiagramLayout layout) {
    if (message != null) {
      return List.of(message);
    }
    ActivationArea area = layout.areaOf(bar);
    if (area == null) {
      throw new IllegalArgumentException("The diagram has no such activation");
    }
    return List.copyOf(layout.messagesAtBar(area));
  }
}
