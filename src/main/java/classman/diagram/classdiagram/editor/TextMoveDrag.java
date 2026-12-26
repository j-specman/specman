package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.classdiagram.render.TextKind;
import classman.diagram.common.editor.TextMover;
import classman.diagram.common.model.v001.TextPlaceModel_V001;
import classman.diagram.common.render.PathSpot;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * The dragging of the label or a multiplicity of a relation, see {@link TextMover} for how the place is worked out.
 * Cancelling takes the place back.
 */
class TextMoveDrag extends Drag {
  private final AbstractRelationModel_V001 relation;
  private final TextKind kind;
  private final TextMover mover;
  private final TextPlaceModel_V001 placeBefore;
  private boolean moved;

  /** @param path the points of the line of the relation
   * @param textArea where the text is now */
  TextMoveDrag(AbstractRelationModel_V001 relation, TextKind kind, List<Point2D> path, Point2D pressedAt,
               Rectangle2D textArea) {
    this.relation = relation;
    this.kind = kind;
    this.mover = new TextMover(path, pressedAt, textArea);
    this.placeBefore = TextPlaces.of(relation, kind);
  }

  @Override
  boolean hasMoved() { return moved; }

  /** @param snapTolerance how close to the middle of the line a label has to come to snap to it */
  @Override
  void to(Point2D at, double snapTolerance) {
    moved = true;
    TextPlaceModel_V001 place;
    if (kind == TextKind.RELATION_LABEL) {
      place = mover.labelPlaceAt(at, snapTolerance);
    }
    else {
      PathSpot spot = mover.spotAt(at);
      int across = (int) Math.round(spot.across);
      place = kind == TextKind.FROM_MULTIPLICITY
        ? new TextPlaceModel_V001((int) Math.round(spot.along), across, false)
        : new TextPlaceModel_V001((int) Math.round(mover.length() - spot.along), across, false);
    }
    TextPlaces.set(relation, kind, place);
  }

  @Override
  void cancel() {
    if (moved) {
      TextPlaces.set(relation, kind, placeBefore);
      moved = false;
    }
  }
}
