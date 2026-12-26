package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.DestroyArea;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.FragmentSizes;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.NoteArea;
import classman.diagram.sequencediagram.render.OperandArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoublePredicate;

/** The room in which a new fragment is drawn (rule 17 of the editor specification): the box stays inside of the operand
 * in which the press was, or anywhere if it was outside of all fragments, and keeps a distance from the heads of the
 * lifelines and the notes. A message or a fragment is an obstacle which the box may not cut: it holds it completely, so
 * that it is taken in, or it keeps its distance (the layout puts what follows a fragment below it, so nothing stands
 * beside one). A fragment is held with its box, and the layout then makes the outer box wider than it by an inset on
 * each side. The
 * lifelines whose middle is in the box are covered, and a box which would stand closer than an inset to the middle of
 * the outermost one, or be narrower than the pentagon, is made as wide as the layout will make it. A lifeline which
 * doesn't exist in the height of the box, because its head stands lower or it has ended, can't be covered. */
final class NewFragmentSpace {
  private static final double NO_LIMIT = 1e6;
  /** The least height of a drawn box: it has to be pulled open a little, a mere click makes no fragment. */
  private static final double MIN_DRAWN_HEIGHT = 1;
  /** The thin air which a box keeps from what is not taken in below it, so that the user sees
   * that it is left out. The usual air is not kept there, since what stands below is moved down when the fragment is made. */
  private static final double HAIRLINE_GAP = FragmentArea.TOP_GAP / 4;

  private final SequenceDiagramModel_V001 model;
  private final SequenceDiagramLayout layout;
  private final FragmentSizes sizes;
  private final FragmentOperator_V001 operator;
  private final Rectangle2D.Double container;
  private final List<Rectangle2D.Double> obstacles = new ArrayList<>();
  private final List<Rectangle2D.Double> destroyCrosses = new ArrayList<>();
  private final Map<MessageArea, Rectangle2D.Double> messageFrames = new LinkedHashMap<>();
  private final Map<FragmentArea, Rectangle2D.Double> fragmentBands = new LinkedHashMap<>();
  private final Map<FragmentArea, Rectangle2D.Double> fragmentFrames = new LinkedHashMap<>();
  private final Set<AbstractElementModel_V001> insideOtherFragments = Collections.newSetFromMap(new IdentityHashMap<>());
  private final List<LifelineArea> lifelinesLeftToRight;
  private final Set<FragmentModel_V001> enclosing = Collections.newSetFromMap(new IdentityHashMap<>());

  private NewFragmentSpace(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, FragmentSizes sizes,
                           FragmentOperator_V001 operator, Rectangle2D.Double container, Point2D pressedAt) {
    this.model = model;
    this.layout = layout;
    this.sizes = sizes;
    this.operator = operator;
    this.container = container;
    this.lifelinesLeftToRight = layout.lifelineAreas.stream()
      .sorted(Comparator.comparingDouble(LifelineArea::centerX)).toList();
    collectObstacles(pressedAt);
  }

  /** @return the fragments which surround the place of the press, the outer ones too */
  Set<FragmentModel_V001> enclosing() {
    return enclosing;
  }

  /** @return the room around the point, null if a fragment can't be started there: in the header row of an operand,
   * too close to its sides or bottom, or on something which the box must keep clear of */
  static NewFragmentSpace at(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, FragmentSizes sizes,
                             FragmentOperator_V001 operator, Point2D pressedAt) {
    Rectangle2D.Double container = containerAt(layout, pressedAt);
    if (container == null || !holds(container, pressedAt.getX(), pressedAt.getY(), 0, 0)) {
      return null;
    }
    NewFragmentSpace space = new NewFragmentSpace(model, layout, sizes, operator, container, pressedAt);
    Rectangle2D.Double start = new Rectangle2D.Double(pressedAt.getX(), pressedAt.getY(), 0, 0);
    return space.isClear(start) ? space : null;
  }

  /** @return the box which the drag from the press to the mouse makes, as it would be: where the mouse is if nothing is
   * cut there (what the box holds completely is taken in, so it jumps over obstacles which it can take in), else stopped
   * at the first thing in its way, first sideways and then down or up, and then widened as the layout will make it */
  Rectangle2D.Double boxBetween(Point2D pressedAt, Point2D mouse) {
    Rectangle2D.Double atMouse = between(pressedAt, mouse.getX(), mouse.getY());
    if (isClear(atMouse)) {
      return layoutBox(atMouse);
    }
    double x = slide(pressedAt.getX(), mouse.getX(),
      candidate -> isClear(between(pressedAt, candidate, pressedAt.getY())));
    double y = slide(pressedAt.getY(), mouse.getY(), candidate -> isClear(between(pressedAt, x, candidate)));
    return layoutBox(between(pressedAt, x, y));
  }

  /** @return the messages and fragments which the box holds completely, which then go into its first operand: only what
   * stands in the same list as the box, not what is inside of another fragment, which goes along with it */
  Set<EventModel_V001> takenIn(Rectangle2D.Double box) {
    Rectangle2D.Double content = contentOf(box);
    Set<EventModel_V001> held = Collections.newSetFromMap(new IdentityHashMap<>());
    messageFrames.forEach((area, frame) -> {
      if (content.contains(frame) && !insideOtherFragments.contains(area.message)) {
        held.add(area.message);
      }
    });
    fragmentFrames.forEach((area, frame) -> {
      if (content.contains(frame)) {
        held.add(area.fragment);
      }
    });
    return held;
  }

  /** @return the lowest bottom of what the box takes in, the given y if it takes in nothing */
  double lowestTakenInBottom(Rectangle2D.Double box, double none) {
    Rectangle2D.Double content = contentOf(box);
    double lowest = none;
    for (Map.Entry<MessageArea, Rectangle2D.Double> entry : messageFrames.entrySet()) {
      if (content.contains(entry.getValue()) && !insideOtherFragments.contains(entry.getKey().message)) {
        lowest = Math.max(lowest, entry.getValue().getMaxY());
      }
    }
    for (Rectangle2D.Double frame : fragmentFrames.values()) {
      if (content.contains(frame)) {
        lowest = Math.max(lowest, frame.getMaxY());
      }
    }
    return lowest;
  }

  /** @return the least height of an operand */
  double minOperandHeight() {
    return sizes.minOperandHeight(operator);
  }

  /** @return true if a fragment is made of the box: it covers a lifeline and has some height. It needs no more than that:
   * what the operands need beyond the box is made by moving down what stands below it, see {@link #isInTheWay}. */
  boolean isEnough(Rectangle2D.Double box) {
    return !coveredBy(box.getMinX(), box.getMaxX()).isEmpty() && box.height >= MIN_DRAWN_HEIGHT;
  }

  /** @return the lifelines which the box covers, from left to right */
  List<LifelineArea> coveredBy(Rectangle2D.Double box) {
    return coveredBy(box.getMinX(), box.getMaxX());
  }

  private static Rectangle2D.Double containerAt(SequenceDiagramLayout layout, Point2D point) {
    FragmentArea innermost = layout.fragmentAreas.stream()
      .filter(area -> area.box.contains(point))
      .max(Comparator.comparingInt(area -> area.depth))
      .orElse(null);
    if (innermost == null) {
      return new Rectangle2D.Double(-NO_LIMIT, -NO_LIMIT, 2 * NO_LIMIT, 2 * NO_LIMIT);
    }
    OperandArea operand = innermost.operands.stream()
      .filter(area -> area.box.contains(point)).findFirst().orElse(null);
    if (operand == null || point.getY() < operand.contentTop) {
      return null;
    }
    double top = operand.contentTop + FragmentArea.TOP_GAP;
    double bottom = operand.box.getMaxY() - FragmentArea.BOTTOM_CLEARANCE;
    return new Rectangle2D.Double(operand.box.x + FragmentArea.INSET, top,
      operand.box.width - 2 * FragmentArea.INSET, bottom - top);
  }

  private void collectObstacles(Point2D pressedAt) {
    for (LifelineArea lifeline : layout.lifelineAreas) {
      obstacles.add(inflated(lifeline.head));
    }
    for (MessageArea message : layout.messageAreas) {
      Rectangle2D frame = message.frame();
      messageFrames.put(message, new Rectangle2D.Double(frame.getX(), frame.getY(), frame.getWidth(), frame.getHeight()));
    }
    for (DestroyArea destroy : layout.destroyAreas) {
      Rectangle2D.Double cross = new Rectangle2D.Double(destroy.x, destroy.y, 0, 0);
      destroy.cross.forEach(line -> cross.add(new Rectangle2D.Double(line.x1, line.y1, 0, 0)));
      destroy.cross.forEach(line -> cross.add(new Rectangle2D.Double(line.x2, line.y2, 0, 0)));
      destroyCrosses.add(cross);
    }
    for (NoteArea note : layout.noteAreas) {
      obstacles.add(inflated(note.frame));
    }
    List<FragmentArea> others = new ArrayList<>();
    for (FragmentArea fragment : layout.fragmentAreas) {
      if (fragment.box.contains(pressedAt)) {
        enclosing.add(fragment.fragment);
      }
      else {
        others.add(fragment);
        insideOtherFragments.addAll(fragment.fragment.contents());
      }
    }
    for (FragmentArea fragment : others) {
      if (!insideOtherFragments.contains(fragment.fragment)) {
        fragmentBands.put(fragment, inflated(new Rectangle2D.Double(-NO_LIMIT, fragment.box.y, 2 * NO_LIMIT,
          fragment.box.height)));
        fragmentFrames.put(fragment, new Rectangle2D.Double(fragment.box.x, fragment.box.y, fragment.box.width,
          fragment.box.height));
      }
    }
  }

  /** @return the rectangle with the usual air around it. What is only a bar of a lifeline is no obstacle: bars run through
   * the box of a fragment as they like, so the air under an arrow is no room which is kept for its short bar. */
  private static Rectangle2D.Double inflated(Rectangle2D rectangle) {
    double gap = FragmentArea.TOP_GAP;
    return new Rectangle2D.Double(rectangle.getX() - gap, rectangle.getY() - gap,
      rectangle.getWidth() + 2 * gap, rectangle.getHeight() + 2 * gap);
  }

  /** @return true if nothing is in the way of the box, laid out as the layout makes it: it stays in the container, touches
   * no obstacle, cuts no message (what it touches of a message it holds completely), and every lifeline it covers exists
   * in its whole height */
  private boolean isClear(Rectangle2D.Double drawn) {
    Rectangle2D.Double box = layoutBox(drawn);
    if (!holds(container, box.x, box.y, box.width, box.height)) {
      return false;
    }
    for (Rectangle2D.Double obstacle : obstacles) {
      if (touches(obstacle, box)) {
        return false;
      }
    }
    Rectangle2D.Double content = contentOf(box);
    for (Rectangle2D.Double cross : destroyCrosses) {
      if (touches(inflated(cross), box) && !isPushedDown(cross, box)) {
        return false;
      }
    }
    for (Rectangle2D.Double frame : messageFrames.values()) {
      if (isInTheWay(frame, inflated(frame), box, content)) {
        return false;
      }
    }
    for (Map.Entry<FragmentArea, Rectangle2D.Double> band : fragmentBands.entrySet()) {
      if (isInTheWay(fragmentFrames.get(band.getKey()), band.getValue(), box, content)) {
        return false;
      }
    }
    return coveredBy(box.getMinX(), box.getMaxX()).stream().allMatch(lifeline ->
      LifelineExistence.isThere(model, lifeline, box.y, box.getMaxY()));
  }

  /** @param frame what a message or fragment takes up
   * @param air the frame with the air which the box keeps from it
   * @return true if the item is cut by the box or too close to it. An item which the box holds is no obstacle, and neither
   * is one which begins below the bottom of the box: it is moved down when the fragment is made, with all that follows
   * it, since the fragment needs the height of its operands and the operand which takes something in needs air below its
   * content. So a box can be drawn as low as the user likes, and the room between two messages needs no height. */
  private static boolean isInTheWay(Rectangle2D.Double frame, Rectangle2D.Double air, Rectangle2D.Double box,
                                    Rectangle2D.Double content) {
    if (content.contains(frame) || !touches(air, box)) {
      return false;
    }
    return !isPushedDown(frame, box);
  }

  /** @return true if the item begins below the bottom of the box, by a hairline of air: the fragment which is made moves
   * it down if it needs the room */
  private static boolean isPushedDown(Rectangle2D.Double frame, Rectangle2D.Double box) {
    return frame.y >= box.getMaxY() + HAIRLINE_GAP;
  }

  /** @return the room of the box in which a message is taken in: everything of the box below the top edge and the air
   * under it. What it holds completely goes into the first operand, which grows when the fragment is made if it needs more
   * room than the box gives it (the air below its content, the least height of the operands behind it), and what follows
   * is moved down. The header row is no limit either: a message in it is pushed down below it. */
  private Rectangle2D.Double contentOf(Rectangle2D.Double box) {
    double top = box.y + FragmentArea.TOP_GAP;
    return new Rectangle2D.Double(box.x, top, box.width, box.getMaxY() - top);
  }

  /** @return the box as the layout makes it: from an inset left of the leftmost covered lifeline to an inset right of the
   * rightmost one, if the drawn box is narrower than that, and as wide as the pentagon. Taking in a lifeline this way
   * can take in the next one, which is why it is repeated. */
  private Rectangle2D.Double layoutBox(Rectangle2D.Double drawn) {
    double left = drawn.getMinX();
    double right = drawn.getMaxX();
    int coveredCount = -1;
    List<LifelineArea> covered = coveredBy(left, right);
    while (covered.size() != coveredCount && !covered.isEmpty()) {
      coveredCount = covered.size();
      left = Math.min(left, covered.get(0).centerX() - FragmentArea.INSET);
      right = Math.max(right, covered.get(covered.size() - 1).centerX() + FragmentArea.INSET);
      right = Math.max(right, left + sizes.pentagonWidth(operator));
      covered = coveredBy(left, right);
    }
    if (!covered.isEmpty()) {
      LifelineArea first = covered.get(0);
      LifelineArea last = covered.get(covered.size() - 1);
      left = Math.min(first.centerX() - FragmentArea.INSET, Math.max(left, previousCenter(first) + FragmentArea.INSET));
      right = Math.max(last.centerX() + FragmentArea.INSET, Math.min(right, nextCenter(last) - FragmentArea.INSET));
    }
    return new Rectangle2D.Double(left, drawn.y, right - left, drawn.height);
  }

  /** @return the middle of the lifeline left of the given one, minus infinity if there is none */
  private double previousCenter(LifelineArea lifeline) {
    int index = lifelinesLeftToRight.indexOf(lifeline);
    return index > 0 ? lifelinesLeftToRight.get(index - 1).centerX() : Double.NEGATIVE_INFINITY;
  }

  /** @return the middle of the lifeline right of the given one, infinity if there is none */
  private double nextCenter(LifelineArea lifeline) {
    int index = lifelinesLeftToRight.indexOf(lifeline);
    return index < lifelinesLeftToRight.size() - 1 ? lifelinesLeftToRight.get(index + 1).centerX()
      : Double.POSITIVE_INFINITY;
  }

  private List<LifelineArea> coveredBy(double left, double right) {
    return lifelinesLeftToRight.stream().filter(lifeline -> lifeline.centerX() >= left && lifeline.centerX() <= right)
      .toList();
  }

  private static Rectangle2D.Double between(Point2D pressedAt, double x, double y) {
    return new Rectangle2D.Double(Math.min(pressedAt.getX(), x), Math.min(pressedAt.getY(), y),
      Math.abs(x - pressedAt.getX()), Math.abs(y - pressedAt.getY()));
  }

  /** @return how far the value can go from the start towards the target in steps of one, which is the last value which is
   * clear: it goes on past values which aren't, because a box which cuts a message on the way may hold it further on */
  private static double slide(double from, double to, DoublePredicate isClear) {
    double direction = Math.signum(to - from);
    double distance = Math.abs(to - from);
    double last = from;
    for (double step = 1; step <= distance; step++) {
      double candidate = from + direction * step;
      if (isClear.test(candidate)) {
        last = candidate;
      }
    }
    return isClear.test(to) ? to : last;
  }

  private static boolean holds(Rectangle2D.Double outer, double x, double y, double width, double height) {
    return x >= outer.x && y >= outer.y && x + width <= outer.getMaxX() && y + height <= outer.getMaxY();
  }

  private static boolean touches(Rectangle2D.Double obstacle, Rectangle2D.Double box) {
    return box.getMaxX() >= obstacle.x && box.x <= obstacle.getMaxX()
      && box.getMaxY() >= obstacle.y && box.y <= obstacle.getMaxY();
  }
}
