package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** The state of one push: where everything was before it, what the solver wants to move where, and what it has written. */
final class PushRun {
  /** What is less than this away counts as not moved, and as the same place. */
  static final double ROUNDING = 1;
  /** What is less than this away counts as the same y. */
  static final double SAME_Y = 0.01;
  final SequenceDiagramModel_V001 model;
  final EventPlaces baseline;
  final SequenceModelEdits edits = new SequenceModelEdits();
  private final Map<EventModel_V001, Double> wanted = new IdentityHashMap<>();
  private final Set<EventModel_V001> passed = Collections.newSetFromMap(new IdentityHashMap<>());
  private final Map<ActivationModel_V001, Rectangle2D.Double> baselineBars = new IdentityHashMap<>();
  private final Map<ActivationModel_V001, String> baselineEnds = new IdentityHashMap<>();

  PushRun(SequenceDiagramModel_V001 model, SequenceDiagramLayout baselineLayout) {
    this.model = model;
    this.baseline = new EventPlaces(baselineLayout);
    for (ActivationArea area : baselineLayout.activationAreas) {
      baselineBars.put(area.activation, area.bar);
      baselineEnds.put(area.activation, area.activation.toId);
    }
  }

  Rectangle2D.Double baselineBar(ActivationModel_V001 activation) {
    return baselineBars.get(activation);
  }

  /** @return true if the change which the push follows has let the bar end at another message than before: that is the
   * caller's wish, as for a bar which reaches down to the return of its call, and no reason to push other bars away */
  boolean hasNewEnd(ActivationModel_V001 activation) {
    return baselineBars.containsKey(activation) && !Objects.equals(baselineEnds.get(activation), activation.toId);
  }

  /** @return how far the event is lower now than before the push */
  double movedBy(EventModel_V001 event, EventPlaces now) {
    return now.of(event) - baseline.of(event);
  }

  /** @return where the event should be: where the push has put it, or where it was */
  double desiredY(EventModel_V001 event) {
    return wanted.getOrDefault(event, baseline.of(event));
  }

  /** Writes the y which puts the event at the wanted y or lower, unless it is there already or a y at least as low was
   * written before.
   * @param now where the events are in the layout which the push has to improve
   * @return true if the event was written */
  boolean raise(EventModel_V001 event, double y, EventPlaces now) {
    Double known = wanted.get(event);
    if (now.of(event) >= y - SAME_Y || known != null && known >= y - SAME_Y) {
      return false;
    }
    wanted.put(event, y);
    edits.setY(event, (int) Math.ceil(y));
    return true;
  }

  /** @return true if the push has put the event at a place of its own */
  boolean isWanted(EventModel_V001 event) {
    return wanted.containsKey(event);
  }

  /** Notes that a moved event has been put behind this one, which stays where it is. */
  void markPassed(EventModel_V001 event) {
    passed.add(event);
  }

  /** @return true if a moved event has been put behind this one */
  boolean isPassed(EventModel_V001 event) {
    return passed.contains(event);
  }

  /** Writes the y which puts the event at the place, higher or lower than it is, whatever it is now. */
  void place(EventModel_V001 event, double y) {
    wanted.put(event, y);
    edits.setY(event, (int) Math.ceil(y));
  }

  /** Notes that the event moves to the place, without writing a y: it flows along with the row which holds it. */
  void follow(EventModel_V001 event, double y) {
    wanted.put(event, y);
  }

  /** Lets the bar reach further down by the distance, rounded up to the units of an extension.
   * @return true */
  boolean extend(ActivationModel_V001 activation, double distance) {
    edits.setExtension(activation, activation.extension + (int) Math.ceil(distance));
    return true;
  }
}
