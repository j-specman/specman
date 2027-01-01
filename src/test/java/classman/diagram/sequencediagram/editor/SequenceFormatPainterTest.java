package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceFormatPainterTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n"
    + "  note (aaaaaaa1) at(100, 100) width=100 style(fill=\"#ffee00\", fontsize=16) \"styled\"\n"
    + "  note (aaaaaaa2) at(300, 100) width=100 \"plain\"\n"
    + "  note (aaaaaaa3) change(removed, yellow) at(500, 100) width=100 \"removed\"\n}";
  private static final Point2D IN_STYLED = new Point2D.Double(110, 110);
  private static final Point2D IN_PLAIN = new Point2D.Double(310, 110);
  private static final Point2D IN_REMOVED = new Point2D.Double(510, 110);
  private static final double TOLERANCE = 4;

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private SequenceDiagramEditing editing;

  private void open() throws SequenceDiagramParseException {
    editing = new SequenceDiagramEditing(SOURCE, host);
  }

  private ElementStyleModel_V001 styleOf(String id) throws SequenceDiagramParseException {
    SequenceNoteModel_V001 note = new SequenceDiagramParser_V001().parse(editing.source()).notes().stream()
      .filter(candidate -> id.equals(candidate.id)).findFirst().orElseThrow();
    return note.style;
  }

  /** The painter picks up the style of the selected note, and without one nothing is picked up. */
  @Test
  void needsASelectedNote() throws SequenceDiagramParseException {
    open();

    assertFalse(editing.canPickUpFormat());
    editing.toggleFormatPainter();
    assertFalse(editing.isFormatPainterArmed());

    editing.selectAt(IN_STYLED, TOLERANCE);
    assertTrue(editing.canPickUpFormat());
    editing.toggleFormatPainter();
    assertTrue(editing.isFormatPainterArmed());
    assertTrue(editing.isToolArmed());

    editing.toggleFormatPainter();
    assertFalse(editing.isFormatPainterArmed());
  }

  /** A press on another note gives it the style: one operation, the tool is put away, the target is selected. */
  @Test
  void stylePainted() throws SequenceDiagramParseException {
    open();
    editing.selectAt(IN_STYLED, TOLERANCE);
    editing.toggleFormatPainter();

    editing.paintFormatAt(IN_PLAIN, TOLERANCE);

    assertEquals("#ffee00", styleOf("aaaaaaa2").fill);
    assertEquals(Integer.valueOf(16), styleOf("aaaaaaa2").fontSize);
    assertEquals(1, host.reportedCount());
    assertFalse(editing.isFormatPainterArmed());
    assertEquals("aaaaaaa2", editing.selectedNote().id);

    editing.undo();

    assertNull(styleOf("aaaaaaa2").fill);
  }

  /** A note with a style gets the standard look back from a plain note. */
  @Test
  void standardStyleTakenBack() throws SequenceDiagramParseException {
    open();
    editing.selectAt(IN_PLAIN, TOLERANCE);
    editing.toggleFormatPainter();

    editing.paintFormatAt(IN_STYLED, TOLERANCE);

    assertTrue(styleOf("aaaaaaa1").isStandard());
  }

  /** Nothing happens, and the tool stays armed, on empty space and on a note which a change set has removed. */
  @Test
  void nothingPaintedOnNoTarget() throws SequenceDiagramParseException {
    open();
    editing.selectAt(IN_STYLED, TOLERANCE);
    editing.toggleFormatPainter();

    editing.paintFormatAt(new Point2D.Double(900, 900), TOLERANCE);
    editing.paintFormatAt(IN_REMOVED, TOLERANCE);

    assertTrue(editing.isFormatPainterArmed());
    assertEquals(0, host.reportedCount());
    assertTrue(styleOf("aaaaaaa3").isStandard());
  }

  /** Arming another tool puts the painter away, and the other way round. */
  @Test
  void onlyOneToolAtATime() throws SequenceDiagramParseException {
    open();
    editing.selectAt(IN_STYLED, TOLERANCE);
    editing.toggleFormatPainter();

    editing.toggleAnchorTool();
    assertFalse(editing.isFormatPainterArmed());
    assertTrue(editing.isAnchorToolArmed());

    editing.selectAt(IN_STYLED, TOLERANCE);
    editing.toggleFormatPainter();
    assertTrue(editing.isFormatPainterArmed());
    assertFalse(editing.isAnchorToolArmed());

    editing.disarmTool();
    assertFalse(editing.isFormatPainterArmed());
    assertNull(editing.armedMessageKind());
  }

  /** The pointer: a hand while the painter is armed, and a press paints. */
  @Test
  void pointerPaints() throws SequenceDiagramParseException {
    open();
    SequencePointerControl control = new SequencePointerControl(editing, () -> { }, () -> { }, message -> { },
      note -> { }, name -> { }, type -> { }, lifeline -> { }, tag -> { }, target -> { }, freeBox -> { }, link -> { }, at -> { }, pixels -> pixels);
    control.pressed(IN_STYLED);
    editing.toggleFormatPainter();

    assertEquals(java.awt.Cursor.HAND_CURSOR, control.cursorAt(IN_PLAIN).getType());
    control.pressed(IN_PLAIN);

    assertEquals("#ffee00", styleOf("aaaaaaa2").fill);
  }
}
