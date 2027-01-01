package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The dragging of several notes and links together over the diagram. Each moves by the distance which the mouse has
 * moved, but everything stops as a whole at the left side of the diagram, and, if there are links, at its top, so the
 * parts keep their distances. Notes alone may stand above the top, as a single note may. The other notes keep their
 * places, see {@link NotePositionFreezer}, which is only used if there are notes in the group.
 */
class AnnotationGroupDrag implements DiagramGesture {
  private final Map<SequenceNoteModel_V001, Point2D> noteStarts = new LinkedHashMap<>();
  private final Map<LinkModel_V001, Point2D> linkStarts = new LinkedHashMap<>();
  private final Point2D pressedAt;
  private final double mostLeft;
  private final double mostTopOfLinks;
  private final NotePositionFreezer freezer;
  private boolean hasMoved;

  /** @param startLayout the diagram before the drag */
  AnnotationGroupDrag(List<SequenceNoteModel_V001> notes, List<LinkModel_V001> links, Point2D pressedAt,
                      SequenceDiagramLayout startLayout, NotePositionFreezer freezer) {
    this.pressedAt = pressedAt;
    this.freezer = freezer;
    double left = Double.POSITIVE_INFINITY;
    double top = Double.POSITIVE_INFINITY;
    for (SequenceNoteModel_V001 note : notes) {
      Point2D place = new Point2D.Double(Math.round(startLayout.areaOf(note).frame.getX()),
        Math.round(startLayout.areaOf(note).frame.getY()));
      noteStarts.put(note, place);
      left = Math.min(left, place.getX());
    }
    for (LinkModel_V001 link : links) {
      linkStarts.put(link, new Point2D.Double(link.x, link.y));
      left = Math.min(left, link.x);
      top = Math.min(top, link.y);
    }
    this.mostLeft = left;
    this.mostTopOfLinks = top;
  }

  @Override
  public boolean hasMoved() { return hasMoved; }

  /** Moves all parts by the distance between the point where the mouse was pressed and the given one, rounded to whole
   * units and limited so that nothing gets left of the left side of the diagram, which is at x=0, and no link above its
   * top. */
  @Override
  public void to(Point2D at) {
    hasMoved = true;
    if (!noteStarts.isEmpty()) {
      freezer.freeze();
    }
    int dx = Math.max((int) -mostLeft, (int) Math.round(at.getX() - pressedAt.getX()));
    int dy = (int) Math.round(at.getY() - pressedAt.getY());
    if (!linkStarts.isEmpty()) {
      dy = Math.max((int) -mostTopOfLinks, dy);
    }
    int moveX = dx;
    int moveY = dy;
    noteStarts.forEach((note, place) ->
      note.position = new PositionModel_V001((int) place.getX() + moveX, (int) place.getY() + moveY));
    linkStarts.forEach((link, place) -> {
      link.x = (int) place.getX() + moveX;
      link.y = (int) place.getY() + moveY;
    });
  }

  /** Puts everything back where it was before the first move. */
  @Override
  public void cancel() {
    freezer.restore();
    linkStarts.forEach((link, place) -> {
      link.x = (int) place.getX();
      link.y = (int) place.getY();
    });
    hasMoved = false;
  }
}
