package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The format painter between lifelines, and between lifelines and notes. */
class SequenceLifelineFormatPainterTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100) style(fill=\"#ffee00\", linecolor=\"#cc0000\", fontsize=16)\n"
    + "  lifeline B (22222222) at(400)\n"
    + "  lifeline C (33333333) change(removed, yellow) at(900)\n"
    + "  note (aaaaaaa1) at(600, 100) width=100 \"plain\"\n"
    + "  note (aaaaaaa2) at(600, 300) width=100 style(textcolor=\"#112233\") \"styled\"\n}";
  private static final Point2D HEAD_OF_A = new Point2D.Double(100, 5);
  private static final Point2D HEAD_OF_B = new Point2D.Double(400, 5);
  private static final Point2D HEAD_OF_C = new Point2D.Double(900, 5);
  private static final Point2D IN_PLAIN_NOTE = new Point2D.Double(610, 110);
  private static final Point2D IN_STYLED_NOTE = new Point2D.Double(610, 310);
  private static final double TOLERANCE = 4;

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private SequenceDiagramEditing editing;

  private void open() throws SequenceDiagramParseException {
    editing = new SequenceDiagramEditing(SOURCE, host);
  }

  private SequenceDiagramModel_V001 reparsed() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private ElementStyleModel_V001 lifelineStyle(int index) throws SequenceDiagramParseException {
    return reparsed().lifelines().get(index).style;
  }

  private ElementStyleModel_V001 noteStyle(int index) throws SequenceDiagramParseException {
    return reparsed().notes().get(index).style;
  }

  private void pickUpAt(Point2D point) {
    editing.selectAt(point, TOLERANCE);
    editing.toggleFormatPainter();
  }

  /** The painter picks up the style of a selected lifeline, and gives it to another one, which is selected then. */
  @Test
  void lifelineToLifeline() throws SequenceDiagramParseException {
    open();
    assertFalse(editing.canPickUpFormat());
    pickUpAt(HEAD_OF_A);
    assertTrue(editing.isFormatPainterArmed());

    editing.paintFormatAt(HEAD_OF_B, TOLERANCE);

    assertEquals("#ffee00", lifelineStyle(1).fill);
    assertEquals("#cc0000", lifelineStyle(1).lineColor);
    assertEquals(Integer.valueOf(16), lifelineStyle(1).fontSize);
    assertEquals(1, host.reportedCount());
    assertFalse(editing.isFormatPainterArmed());
    assertEquals("22222222", editing.selectedLifeline().id);

    editing.undo();

    assertTrue(lifelineStyle(1).isStandard());
  }

  /** Lifeline and note share all parts of a style, so the painter works between them in both directions. */
  @Test
  void lifelineToNoteAndBack() throws SequenceDiagramParseException {
    open();
    pickUpAt(HEAD_OF_A);

    editing.paintFormatAt(IN_PLAIN_NOTE, TOLERANCE);

    assertEquals("#ffee00", noteStyle(0).fill);
    assertEquals("#cc0000", noteStyle(0).lineColor);
    assertEquals("aaaaaaa1", editing.selectedNote().id);

    pickUpAt(IN_STYLED_NOTE);
    editing.paintFormatAt(HEAD_OF_B, TOLERANCE);

    assertEquals("#112233", lifelineStyle(1).textColor);
    assertNull(lifelineStyle(1).fill, "the note has no fill, so the lifeline gets it back to standard");
  }

  /** Nothing happens, and the tool stays armed, on a lifeline which a change set has removed. */
  @Test
  void removedLifelineIsNoTarget() throws SequenceDiagramParseException {
    open();
    pickUpAt(HEAD_OF_A);

    editing.paintFormatAt(HEAD_OF_C, TOLERANCE);

    assertTrue(editing.isFormatPainterArmed());
    assertEquals(0, host.reportedCount());
    assertTrue(lifelineStyle(2).isStandard());
  }
}
