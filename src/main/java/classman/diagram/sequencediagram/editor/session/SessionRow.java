package classman.diagram.sequencediagram.editor.session;

import classman.diagram.sequencediagram.model.v001.EventModel_V001;

import java.awt.geom.Rectangle2D;

/** A row of the diagram as it stands in a session: the event, the y of its row, and what the row takes up. */
public final class SessionRow {
  public final EventModel_V001 event;
  public final double y;
  public final Rectangle2D frame;

  SessionRow(EventModel_V001 event, double y, Rectangle2D frame) {
    this.event = event;
    this.y = y;
    this.frame = frame;
  }
}
