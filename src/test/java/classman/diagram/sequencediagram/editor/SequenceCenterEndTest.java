package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.model.v001.shared.RelationEnd_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Taking a fixed end of an anchor line back, so that the layout works it out again. */
class SequenceCenterEndTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String PREFIX = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222) at(240)\n  message (eeeeeee1) 11111111 -> 22222222 \"go\"\n"
    + "  note (aaaaaaa1) at(400, 200) width=100 \"placed\"\n";
  private static final String FIXED = PREFIX
    + "  anchor (cccccc01) aaaaaaa1 -- 22222222 route aaaaaaa1.top@50 (300, 150) 22222222.bottom@5\n}";
  private static final String LOOSE = PREFIX + "  anchor (cccccc01) aaaaaaa1 -- 22222222 route (300, 150)\n}";
  private static final double TOLERANCE = 4;

  private RecordingSequenceEditorHost host;
  private SequenceDiagramEditing editing;

  private void openAndSelect(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    editing = new SequenceDiagramEditing(source, host);
    List<Point2D> points = host.renderer().laidOut(new SequenceDiagramParser_V001().parse(source))
      .anchorLineAreas.get(0).points();
    editing.selectAt(new Point2D.Double((points.get(0).getX() + points.get(1).getX()) / 2,
      (points.get(0).getY() + points.get(1).getY()) / 2), TOLERANCE);
    assertNotNull(editing.selectedAnchorLine(), "the anchor line is selected");
  }

  private AnchorLineModel_V001 line() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source()).anchorLines().get(0);
  }

  /** The handles at the ends of the line are its ends, the one at a waypoint is none. */
  @Test
  void endHandles() throws SequenceDiagramParseException {
    openAndSelect(FIXED);
    List<Point2D> handles = editing.selectedHandles();

    assertEquals(RelationEnd_V001.FROM, editing.endHandleAt(handles.get(0), TOLERANCE));
    assertNull(editing.endHandleAt(handles.get(1), TOLERANCE));
    assertEquals(RelationEnd_V001.TO, editing.endHandleAt(handles.get(2), TOLERANCE));
  }

  /** A fixed end is linked again, the other end and the waypoint stay, and it is one operation which can be undone. */
  @Test
  void endLinkedAgain() throws SequenceDiagramParseException {
    openAndSelect(FIXED);
    assertTrue(editing.canCenterEnd(RelationEnd_V001.FROM).can());

    editing.centerEnd(RelationEnd_V001.FROM);

    assertNull(line().start);
    assertNotNull(line().end);
    assertEquals(1, line().waypoints.size());
    assertFalse(editing.canCenterEnd(RelationEnd_V001.FROM).can());
    assertTrue(editing.canCenterEnd(RelationEnd_V001.TO).can());
    assertEquals(1, host.reportedCount());

    editing.undo();

    assertEquals(FIXED, editing.source());
  }

  /** Linking is no change which a change set tracks: it works while changes are tracked and marks nothing. */
  @Test
  void trackedNotMarked() throws SequenceDiagramParseException {
    openAndSelect(FIXED);
    host.trackedChangeSet = "yellow";

    editing.centerEnd(RelationEnd_V001.TO);

    assertNull(line().end);
    assertNull(line().change);
  }

  /** A line whose ends are worked out by the layout has nothing to link, and nothing is reported. */
  @Test
  void nothingToLink() throws SequenceDiagramParseException {
    openAndSelect(LOOSE);

    assertFalse(editing.canCenterEnd(RelationEnd_V001.FROM).can());
    assertFalse(editing.canCenterEnd(RelationEnd_V001.TO).can());
    editing.centerEnd(RelationEnd_V001.FROM);

    assertEquals(0, host.reportedCount());
  }
}
