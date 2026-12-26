package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.ResizeSide;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * The dragging of the left or right side of a fragment box (rule 20 of the editor specification). The lifelines whose
 * middle the side passes are taken in or put out: the covered lifelines are written, and how far the side stands from the
 * outermost one. The side stops before a lifeline which the events inside of the fragment need, and so that one lifeline
 * stays; outwards before a lifeline which does not exist in the height of the box, and before the sides of the operand
 * around a fragment which is nested. Nothing of it is a change which a change set tracks. Cancelling takes everything back.
 */
class FragmentEdgeDrag implements DiagramGesture {
  private static final double NO_LIMIT = 1e6;

  private final SequenceDiagramModel_V001 model;
  private final FragmentModel_V001 fragment;
  private final boolean isLeft;
  private final Rectangle2D.Double boxBefore;
  private final List<LifelineArea> lifelines;
  private final List<String> coveredBefore;
  private final Integer leftReachBefore;
  private final Integer rightReachBefore;
  private final Set<String> violationsBefore;
  private final RuleViolations violations = new RuleViolations();
  private final double grabOffset;
  private final double lowest;
  private final double highest;
  private boolean hasMoved;

  /** @param layout the diagram before the drag
   * @param pressedX the x where the side was grabbed */
  FragmentEdgeDrag(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, FragmentModel_V001 fragment,
                   ResizeSide side, double pressedX) {
    this.model = model;
    this.fragment = fragment;
    this.isLeft = side == ResizeSide.LEFT;
    FragmentArea area = layout.areaOf(fragment);
    this.boxBefore = new Rectangle2D.Double(area.box.x, area.box.y, area.box.width, area.box.height);
    this.lifelines = layout.lifelineAreas.stream().sorted(Comparator.comparingDouble(LifelineArea::centerX)).toList();
    this.coveredBefore = new ArrayList<>(fragment.coveredLifelineIds);
    this.leftReachBefore = fragment.leftReach;
    this.rightReachBefore = fragment.rightReach;
    this.violationsBefore = violations.of(model);
    this.grabOffset = (isLeft ? boxBefore.x : boxBefore.getMaxX()) - pressedX;
    Rectangle2D.Double room = roomAround(layout, area);
    List<LifelineArea> covered = coveredBy(boxBefore.x, boxBefore.getMaxX());
    this.lowest = isLeft ? outwardLimit(covered, room, -1) : inwardLimit(covered, false);
    this.highest = isLeft ? inwardLimit(covered, true) : outwardLimit(covered, room, 1);
  }

  /** @return the box in which the sides of the fragment stay: the operand around it, less an inset, or none */
  private static Rectangle2D.Double roomAround(SequenceDiagramLayout layout, FragmentArea area) {
    return layout.fragmentAreas.stream()
      .filter(other -> other != area && other.box.contains(area.box))
      .max(Comparator.comparingInt(other -> other.depth))
      .map(other -> new Rectangle2D.Double(other.box.x + FragmentArea.INSET, other.box.y,
        other.box.width - 2 * FragmentArea.INSET, other.box.height))
      .orElse(new Rectangle2D.Double(-NO_LIMIT, 0, 2 * NO_LIMIT, 0));
  }

  /** @return how far in the side may go: the middle of the outermost lifeline which the events inside need on the
   * side, else of the lifeline at the far end, so that one stays */
  private double inwardLimit(List<LifelineArea> covered, boolean isLeftSide) {
    Set<String> needed = fragment.lifelineIdsInside();
    List<LifelineArea> neededCovered = covered.stream().filter(lifeline -> needed.contains(lifeline.lifeline.id)).toList();
    LifelineArea last = covered.get(covered.size() - 1);
    if (isLeftSide) {
      return neededCovered.isEmpty() ? last.centerX() : neededCovered.get(0).centerX();
    }
    return neededCovered.isEmpty() ? covered.get(0).centerX() : neededCovered.get(neededCovered.size() - 1).centerX();
  }

  /** @param direction -1 for the left side, 1 for the right one
   * @return how far out the side may go: not over the middle of a lifeline which is not there in the height of the box,
   * and not out of the room around the fragment */
  private double outwardLimit(List<LifelineArea> covered, Rectangle2D.Double room, int direction) {
    double limit = direction < 0 ? room.x : room.getMaxX();
    List<LifelineArea> outside = new ArrayList<>(lifelines);
    outside.removeAll(covered);
    if (direction < 0) {
      outside.removeIf(lifeline -> lifeline.centerX() > covered.get(0).centerX());
      outside.sort(Comparator.comparingDouble(LifelineArea::centerX).reversed());
    }
    else {
      outside.removeIf(lifeline -> lifeline.centerX() < covered.get(covered.size() - 1).centerX());
    }
    for (LifelineArea lifeline : outside) {
      if (!LifelineExistence.isThere(model, lifeline, boxBefore.y, boxBefore.getMaxY())) {
        return direction < 0 ? Math.max(limit, lifeline.centerX() + 1) : Math.min(limit, lifeline.centerX() - 1);
      }
    }
    return limit;
  }

  private List<LifelineArea> coveredBy(double left, double right) {
    return lifelines.stream().filter(lifeline -> lifeline.centerX() >= left && lifeline.centerX() <= right).toList();
  }

  @Override
  public boolean hasMoved() { return hasMoved; }

  @Override
  public void to(Point2D at) {
    hasMoved = true;
    double x = Math.max(lowest, Math.min(highest, at.getX() + grabOffset));
    List<LifelineArea> covered = coveredBy(isLeft ? x : boxBefore.x, isLeft ? boxBefore.getMaxX() : x);
    fragment.coveredLifelineIds.clear();
    covered.forEach(lifeline -> fragment.coveredLifelineIds.add(lifeline.lifeline.id));
    if (isLeft) {
      fragment.leftReach = FragmentReaches.of(covered.get(0).centerX() - x);
    }
    else {
      fragment.rightReach = FragmentReaches.of(x - covered.get(covered.size() - 1).centerX());
    }
  }

  @Override
  public void cancel() {
    if (!hasMoved) {
      return;
    }
    fragment.coveredLifelineIds.clear();
    fragment.coveredLifelineIds.addAll(coveredBefore);
    fragment.leftReach = leftReachBefore;
    fragment.rightReach = rightReachBefore;
    hasMoved = false;
  }

  @Override
  public boolean isAcceptable(SequenceDiagramLayout layout) {
    return violationsBefore.containsAll(violations.of(model));
  }
}
