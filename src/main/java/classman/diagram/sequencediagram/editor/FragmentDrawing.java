package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Set;

/** The drawing of a new fragment with the tool for it (rule 17 of the editor specification): the mouse is pressed in the
 * free room of the diagram, and the box is pulled open from there. It stops at what is in its way, see
 * {@link NewFragmentSpace}. A box which covers no lifeline, or has no height at all, makes no
 * fragment. */
class FragmentDrawing implements ConnectionDrawing {
  private final NewFragmentSpace space;
  private final FragmentOperator_V001 operator;
  private final Point2D pressedAt;
  private Rectangle2D.Double box;
  private boolean hasMoved;

  FragmentDrawing(NewFragmentSpace space, FragmentOperator_V001 operator, Point2D pressedAt) {
    this.space = space;
    this.operator = operator;
    this.pressedAt = pressedAt;
    this.box = new Rectangle2D.Double(pressedAt.getX(), pressedAt.getY(), 0, 0);
  }

  @Override
  public void to(Point2D point, SequenceDiagramLayout layout) {
    hasMoved = true;
    box = space.boxBetween(pressedAt, point);
  }

  @Override
  public Line2D line() {
    return null;
  }

  @Override
  public Rectangle2D area() {
    return hasMoved ? box : null;
  }

  /** @return the heads of the lifelines which the box covers */
  @Override
  public List<Rectangle2D> frames() {
    return space.coveredBy(box).stream().<Rectangle2D>map(lifeline -> lifeline.head).toList();
  }

  @Override
  public boolean isForbidden() {
    return hasMoved && !isAccepted();
  }

  /** @return the box as it is drawn now, as the layout will make it */
  Rectangle2D.Double box() {
    return box;
  }

  /** @return the fragments around the place where the box was started */
  Set<FragmentModel_V001> enclosing() {
    return space.enclosing();
  }

  /** @return true if a fragment is made when the mouse is let go now */
  boolean isAccepted() {
    return space.isEnough(box);
  }

  /** @return the messages and fragments which the box holds completely: they go into the first operand of the fragment */
  Set<EventModel_V001> takenIn() {
    return space.takenIn(box);
  }

  /** @return the fragment which the box makes, without an ID and change mark, to be put at the place of its y: it covers
   * the lifelines whose middle is in the box, a side which stands further out than the layout makes it by itself is
   * written, and the operands share the height of the box, the first one takes what is in the box if it needs the room.
   * A box which is too low for the least heights of the operands gives them no height: the layout makes them as high as
   * they need, and what stands below is moved down
   * @throws IllegalStateException if no fragment is made of the box, see {@link #isAccepted()} */
  FragmentModel_V001 fragment() {
    if (!isAccepted()) {
      throw new IllegalStateException("The box makes no fragment");
    }
    List<LifelineArea> covered = space.coveredBy(box);
    FragmentModel_V001 fragment = new FragmentModel_V001(operator);
    covered.forEach(lifeline -> fragment.coveredLifelineIds.add(lifeline.lifeline.id));
    fragment.y = (int) Math.ceil(box.y);
    fragment.leftReach = FragmentReaches.of(covered.get(0).centerX() - box.x);
    fragment.rightReach = FragmentReaches.of(box.getMaxX() - covered.get(covered.size() - 1).centerX());
    int count = operator.initialOperandCount();
    if (isBand()) {
      fragment.operands.add(new OperandModel_V001());
      return fragment;
    }
    int total = (int) Math.floor(box.getMaxY() - fragment.y);
    if (total < count * (int) Math.ceil(space.minOperandHeight())) {
      for (int i = 0; i < count; i++) {
        fragment.operands.add(new OperandModel_V001());
      }
      return fragment;
    }
    int first = firstOperandHeight(fragment.y, total, count);
    int other = first == total / count ? first : (total - first) / Math.max(1, count - 1);
    int used = 0;
    for (int i = 0; i < count; i++) {
      OperandModel_V001 operand = new OperandModel_V001();
      operand.height = i == 0 && count > 1 ? first : i < count - 1 ? other : total - used;
      used += operand.height;
      fragment.operands.add(operand);
    }
    return fragment;
  }

  /** @return true if the box makes a band: the operator may be flat and the box took nothing in. The fragment gets no
   * height of the box then, only its least height, so it is as flat as its header row at once. */
  private boolean isBand() {
    return operator.mayBeFlat() && takenIn().isEmpty();
  }

  /** @return the height of the first operand: its equal share of the box, or more if the messages which it takes in need
   * the room, as far as the other operands keep their least height */
  private int firstOperandHeight(int top, int total, int count) {
    int share = total / count;
    double lowest = space.lowestTakenInBottom(box, top);
    int needed = (int) Math.ceil(lowest + FragmentArea.BOTTOM_CLEARANCE - top);
    int most = total - (count - 1) * (int) Math.ceil(space.minOperandHeight());
    return Math.max(share, Math.min(most, needed));
  }
}
