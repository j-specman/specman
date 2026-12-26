package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The dragging of several notes together over the diagram. Each note moves by the distance which the mouse has moved,
 * but everything stops as a whole at the left side of the diagram, so the notes keep their distances. Above the top they
 * may stand, as a single note may. The other notes keep their places, see {@link NotePositionFreezer}.
 */
class NoteGroupDrag implements DiagramGesture {
  private final Map<SequenceNoteModel_V001, Point2D> startPlaces = new LinkedHashMap<>();
  private final Point2D pressedAt;
  private final double mostLeft;
  private final NotePositionFreezer freezer;

  /** @param startLayout the diagram before the drag */
  NoteGroupDrag(List<SequenceNoteModel_V001> notes, Point2D pressedAt, SequenceDiagramLayout startLayout,
                NotePositionFreezer freezer) {
    this.pressedAt = pressedAt;
    this.freezer = freezer;
    double left = Double.POSITIVE_INFINITY;
    for (SequenceNoteModel_V001 note : notes) {
      Point2D place = new Point2D.Double(Math.round(startLayout.areaOf(note).frame.getX()),
        Math.round(startLayout.areaOf(note).frame.getY()));
      startPlaces.put(note, place);
      left = Math.min(left, place.getX());
    }
    this.mostLeft = left;
  }

  @Override
  public boolean hasMoved() { return freezer.isFrozen(); }

  /** Moves all notes by the distance between the point where the mouse was pressed and the given one, rounded to whole
   * units and limited so that no note gets left of the left side of the diagram, which is at x=0. */
  @Override
  public void to(Point2D at) {
    freezer.freeze();
    int dx = Math.max((int) -mostLeft, (int) Math.round(at.getX() - pressedAt.getX()));
    int dy = (int) Math.round(at.getY() - pressedAt.getY());
    startPlaces.forEach((note, place) ->
      note.position = new PositionModel_V001((int) place.getX() + dx, (int) place.getY() + dy));
  }

  /** Puts everything back where it was before the first move. */
  @Override
  public void cancel() {
    freezer.restore();
  }
}
