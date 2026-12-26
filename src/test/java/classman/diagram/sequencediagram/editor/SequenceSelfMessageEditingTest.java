package classman.diagram.sequencediagram.editor;

import classman.diagram.common.render.PathGeometry;
import classman.diagram.common.render.ScenePolyline;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.MessageArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static classman.diagram.common.render.DiagramStyle.SELECTED_LINE_WIDTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceSelfMessageEditingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222) at(400)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  message (aaaaaaa2) 22222222 -> 22222222 \"self\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
    + "  return (aaaaaaa3) 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa3\n"
    + "  activation (bbbbbbb2) 22222222 from aaaaaaa2 to aaaaaaa2\n}";
  private static final double TOLERANCE = 4;

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private SequenceDiagramModel_V001 parsed(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private MessageArea loop(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return host.renderer().laidOut(parsed(editing)).messageAreas.get(1);
  }

  /** @return the middle of the vertical piece of the loop, away from the bars and the text */
  private static Point2D onLoop(MessageArea loop) {
    Point2D corner = loop.path().get(1);
    return new Point2D.Double(corner.getX(), (loop.arrowY + loop.arrivalY) / 2);
  }

  /** A press on the vertical piece of the loop selects the message, and its whole line is drawn thicker. */
  @Test
  void loopSelectsMessage() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.selectAt(onLoop(loop(editing)), TOLERANCE);

    assertEquals("self", editing.selectedMessage().text);
    assertTrue(editing.scene().elements.stream().anyMatch(element -> element instanceof ScenePolyline polyline
      && polyline.strokeWidth == SELECTED_LINE_WIDTH && polyline.xs.length == 4));
  }

  /** The text of a self message is moved along its loop: the percent counts along the whole loop. */
  @Test
  void textMovedAlongLoop() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    MessageArea loop = loop(editing);
    Point2D middleOfText = new Point2D.Double(loop.textArea.getCenterX(), loop.textArea.getCenterY());
    Point2D onTopPiece = new Point2D.Double((loop.fromX + loop.path().get(1).getX()) / 2, loop.arrowY);

    editing.selectAt(middleOfText, TOLERANCE);
    editing.startDrag(middleOfText, TOLERANCE);
    editing.dragTo(new Point2D.Double(onTopPiece.getX(), onTopPiece.getY() - 10));
    editing.endDrag();

    long expected = Math.round(PathGeometry.percentNear(loop.path(), onTopPiece));
    assertNotNull(parsed(editing).messages().get(1).textPlace);
    assertEquals(expected, parsed(editing).messages().get(1).textPlace.along, 1);
  }

  /** Deleting a self message takes the bar with it which it starts. */
  @Test
  void loopDeletedWithItsBar() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(onLoop(loop(editing)), TOLERANCE);

    editing.deleteSelected();

    assertEquals(2, parsed(editing).messages().size());
    assertEquals(1, parsed(editing).activations().size());
  }
}
