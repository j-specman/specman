package classman.diagram.common.editor;

import classman.diagram.common.render.AttachTarget;
import classman.diagram.common.render.SceneConnectionLine;

import java.awt.geom.Rectangle2D;
import java.util.function.Supplier;

/** A thing the end of an anchor line may be hung onto while its handle is dragged: where the line ends at it, the
 * frame which shows that it would be caught, and its ID, which it may be given if it has none. */
public class AttachCandidate {
  private final Supplier<String> id;
  private final Runnable idGiver;
  private final Runnable idTaker;
  private final AttachTarget target;
  private final Rectangle2D frame;
  private final SceneConnectionLine thickLine;

  /** A candidate which has an ID for good.
   * @param frame what is framed while the end would hang onto it, null if there is nothing to frame */
  public AttachCandidate(String id, AttachTarget target, Rectangle2D frame) {
    this(() -> id, AttachCandidate::hasIdForGood, AttachCandidate::hasIdForGood, target, frame);
  }

  /** A candidate which has an ID for good and is drawn thick as a line.
   * @param frame what is framed while the end would hang onto it, null if there is nothing to frame
   * @param thickLine the line which is drawn thick, null if the candidate is no line */
  public AttachCandidate(String id, AttachTarget target, Rectangle2D frame, SceneConnectionLine thickLine) {
    this(() -> id, AttachCandidate::hasIdForGood, AttachCandidate::hasIdForGood, target, frame, thickLine);
  }

  /** @param id tells the ID the element has now, null if it has none
   * @param idGiver gives the element an ID which no other element has
   * @param idTaker takes the ID away again which the giver has given */
  public AttachCandidate(Supplier<String> id, Runnable idGiver, Runnable idTaker, AttachTarget target,
                         Rectangle2D frame) {
    this(id, idGiver, idTaker, target, frame, null);
  }

  /** @param thickLine the line which is drawn thick while the end would hang onto it, null if the candidate is no
   * line */
  public AttachCandidate(Supplier<String> id, Runnable idGiver, Runnable idTaker, AttachTarget target,
                         Rectangle2D frame, SceneConnectionLine thickLine) {
    this.id = id;
    this.idGiver = idGiver;
    this.idTaker = idTaker;
    this.target = target;
    this.frame = frame;
    this.thickLine = thickLine;
  }

  private static void hasIdForGood() {
    throw new IllegalStateException("The element has an ID which stays");
  }

  /** @return the ID of the element, null if it has none yet */
  public String id() { return id.get(); }

  public boolean hasId() { return id.get() != null; }

  public void giveId() { idGiver.run(); }

  public void takeIdBack() { idTaker.run(); }

  public AttachTarget target() { return target; }

  public Rectangle2D frame() { return frame; }

  public SceneConnectionLine thickLine() { return thickLine; }

  /** @return true if the other candidate is the same element, so hanging onto it changes nothing */
  public boolean isSameAs(AttachCandidate other) {
    return hasId() && id().equals(other.id());
  }
}
