package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A free box (the colored area below the parts of a sequence diagram) is selected by its border or its text only, and
 * can be selected together with other elements. */
class SeqBoxSelectionTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String BILLING = "box (b0000001) at(300, 150) size(400, 300) radius=12 \"Billing\"";
  private static final String SHIPPING = "box (b0000002) at(600, 400) size(400, 300) \"Shipping\"";
  private static final String SOURCE = "sequencediagram {\n  " + BILLING + "\n  " + SHIPPING
    + "\n  lifeline A (11111111) at(100)\n  lifeline B (22222222)\n  message 11111111 -> 22222222 \"go\"\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  /** A press on the border of a box selects it, and the frame of the box is what the selection marks. */
  @Test
  void borderSelects() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.selectAt(new Point2D.Double(300, 300), TOLERANCE);

    assertNotNull(editing.selectedFreeBox());
    assertEquals(new Rectangle2D.Double(300, 150, 400, 300), editing.selectionMarks().frames.get(0));
  }

  /** The inside of a box is empty ground: it selects nothing and takes the selection away. */
  @Test
  void insideSelectsNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(new Point2D.Double(300, 300), TOLERANCE);

    editing.selectAt(new Point2D.Double(400, 200), TOLERANCE);

    assertFalse(editing.hasSelection());
  }

  /** A press on the text of a box selects it, also far from the border. */
  @Test
  void textSelects() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    Rectangle2D text = editing.layout().freeBoxes.get(0).textBlock;

    editing.selectAt(new Point2D.Double(text.getCenterX(), text.getCenterY()), TOLERANCE);

    assertEquals("Billing", editing.selectedFreeBox().text);
  }

  /** A box without text is selected by its border only. */
  @Test
  void emptyTextIsNoTarget() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE.replace(" \"Billing\"", ""), host);
    Rectangle2D block = editing.layout().freeBoxes.get(0).textBlock;

    editing.selectAt(new Point2D.Double(block.getCenterX(), block.getCenterY()), TOLERANCE);

    assertFalse(editing.hasSelection());
  }

  /** Where the line of a lifeline crosses the border of a box, the lifeline is hit. */
  @Test
  void lifelineWinsOverBorder() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(
      SOURCE.replace("at(300, 150)", "at(-100, 10)"), host);

    editing.selectAt(new Point2D.Double(100, 10), TOLERANCE);

    assertNotNull(editing.selectedLifeline());
    assertNull(editing.selectedFreeBox());
  }

  /** Of two boxes whose borders cross, the one which is drawn on top is selected. */
  @Test
  void topmostBoxWins() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.selectAt(new Point2D.Double(700, 400), TOLERANCE);

    assertEquals("Shipping", editing.selectedFreeBox().text);
  }

  /** Ctrl+click on the borders of two boxes selects both together. */
  @Test
  void ctrlClickAddsBox() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(new Point2D.Double(300, 300), TOLERANCE);

    editing.pressWithCtrl(new Point2D.Double(1000, 550), TOLERANCE);

    assertEquals(2, editing.selectedElements().size());
    assertTrue(editing.selectedElements().stream().allMatch(element -> element instanceof BoxModel_V001));
  }

  /** Select all takes the boxes with the other elements. */
  @Test
  void selectAllTakesBoxes() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.selectAllElements();

    long boxes = editing.selectedElements().stream().filter(element -> element instanceof BoxModel_V001).count();
    assertEquals(2, boxes);
  }

  /** The rubber band takes a box which lies completely inside of it, and none which is only touched. */
  @Test
  void rubberBandTakesWholeBox() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.startRubberBand(new Point2D.Double(280, 130));

    editing.dragTo(new Point2D.Double(720, 470));
    editing.endDrag();

    assertEquals("Billing", editing.selectedFreeBox().text);
  }
}
