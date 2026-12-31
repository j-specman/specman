package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A free box (the colored area below the parts of a class diagram) is selected by its border or its text only, and
 * can be deleted. */
class ClassBoxSelectionTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String BILLING = "box (b0000001) at(0, 0) size(400, 300) radius=12 \"Billing\"";
  private static final String SHIPPING = "box (b0000002) at(200, 100) size(400, 300) \"Shipping\"";
  private static final String BOOK = "class Book (04de91aa) at(380, 150)";
  private static final String SOURCE = "classdiagram {\n  " + BILLING + "\n  " + BOOK + "\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();

  /** A press on the border of a box selects it and the frame of the box is the selected area. */
  @Test
  void borderSelects() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.selectAt(new Point2D.Double(0, 250), TOLERANCE);

    assertNotNull(editing.selectedFreeBox());
    assertEquals(new Rectangle2D.Double(0, 0, 400, 300), editing.selectedArea());
  }

  /** The inside of a box is empty ground: it selects nothing and takes the selection away. */
  @Test
  void insideSelectsNothing() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(new Point2D.Double(0, 250), TOLERANCE);

    editing.selectAt(new Point2D.Double(100, 250), TOLERANCE);

    assertFalse(editing.hasSelection());
  }

  /** A press on the text of a box selects it, also far from the border. */
  @Test
  void textSelects() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    Rectangle2D text = editing.scene().freeBoxes.get(0).textBlock;

    editing.selectAt(new Point2D.Double(text.getCenterX(), text.getCenterY()), TOLERANCE);

    assertNotNull(editing.selectedFreeBox());
  }

  /** A box without text is selected by its border only. */
  @Test
  void emptyTextIsNoTarget() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE.replace(" \"Billing\"", ""), host);
    Rectangle2D block = editing.scene().freeBoxes.get(0).textBlock;

    editing.selectAt(new Point2D.Double(block.getCenterX(), block.getCenterY()), TOLERANCE);

    assertFalse(editing.hasSelection());
  }

  /** Where a class lies over the border of a box, the class is hit. */
  @Test
  void classWinsOverBorder() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.selectAt(new Point2D.Double(400, 155), TOLERANCE);

    assertNotNull(editing.selectedClass());
    assertNull(editing.selectedFreeBox());
  }

  /** Of two boxes whose borders cross, the one which is drawn on top is selected. */
  @Test
  void topmostBoxWins() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(
      "classdiagram {\n  " + BILLING + "\n  " + SHIPPING + "\n}", host);

    editing.selectAt(new Point2D.Double(200, 250), TOLERANCE);
    assertEquals("Shipping", editing.selectedFreeBox().text);

    editing.selectAt(new Point2D.Double(400, 50), TOLERANCE);
    assertEquals("Billing", editing.selectedFreeBox().text);
  }

  /** The selected box is framed on the canvas. */
  @Test
  void selectionIsFramed() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.selectAt(new Point2D.Double(0, 250), TOLERANCE);

    assertEquals(java.util.List.of(new Rectangle2D.Double(0, 0, 400, 300)), editing.selectionMarks().frames);
  }

  /** Deleting takes the box out of the source, as one operation, and the class stays. */
  @Test
  void deleteRemovesBox() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(new Point2D.Double(0, 250), TOLERANCE);

    editing.deleteSelected();

    ClassDiagramModel_V001 model = new ClassDiagramParser_V001().parse(editing.source());
    assertTrue(model.freeBoxes().isEmpty());
    assertEquals(1, model.classes().size());
    assertEquals(1, host.reportedSources.size());
    assertFalse(editing.hasSelection());
  }

  /** While changes are tracked, a box which no change set added is marked as removed and stays in the picture. */
  @Test
  void trackedDeleteMarksRemoved() throws ClassDiagramParseException {
    host.trackedChangeSet = "yellow";
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(new Point2D.Double(0, 250), TOLERANCE);

    editing.deleteSelected();

    BoxModel_V001 box = new ClassDiagramParser_V001().parse(editing.source()).freeBoxes().get(0);
    assertEquals(ChangeType_V001.REMOVED, box.change.type);
    assertEquals("yellow", box.change.changeSet);
  }

  /** While changes are tracked, a box which the change set has added goes away at once. */
  @Test
  void trackedDeleteOfAddedBoxRemovesIt() throws ClassDiagramParseException {
    host.trackedChangeSet = "yellow";
    DiagramEditing editing = new DiagramEditing(
      SOURCE.replace("(b0000001)", "(b0000001) change(added, yellow)"), host);
    editing.selectAt(new Point2D.Double(0, 250), TOLERANCE);

    editing.deleteSelected();

    assertTrue(new ClassDiagramParser_V001().parse(editing.source()).freeBoxes().isEmpty());
  }
}
