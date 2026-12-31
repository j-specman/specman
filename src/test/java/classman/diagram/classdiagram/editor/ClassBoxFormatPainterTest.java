package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.shape.LinePattern_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The format painter picks up the look of a free box and gives it to another one, and exchanges the style with the
 * other elements of the diagram. */
class ClassBoxFormatPainterTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "classdiagram {\n"
    + "  box (b0000001) at(0, 0) size(200, 100) align(left, top) bold style(fill=\"#e8f0ff\") line(dashed) \"Source\"\n"
    + "  box (b0000002) at(400, 0) size(200, 100) \"Target\"\n"
    + "  class Book (04de91aa) at(0, 300) style(fill=\"#ffcc00\")\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();

  /** The target gets the style, the text look and the outline of the box which was picked up, but keeps size and text. */
  @Test
  void boxGetsWholeLookOfBox() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(new Point2D.Double(0, 50), TOLERANCE);
    editing.toggleFormatPainter();
    assertTrue(editing.isFormatPainterArmed());

    editing.paintFormatAt(new Point2D.Double(400, 50), TOLERANCE);

    BoxModel_V001 target = parse(editing).freeBoxes().get(1);
    assertEquals("#e8f0ff", target.style.fill);
    assertTrue(target.bold);
    assertEquals(LinePattern_V001.DASHED, target.outline.pattern);
    assertEquals("Target", target.text);
    assertEquals(400, target.x);
    assertFalse(editing.isFormatPainterArmed());
    assertEquals("Target", editing.selectedFreeBox().text);
    assertEquals(1, host.reportedSources.size());
  }

  /** The style of a class goes to a box as far as both have the same parts, bold and outline stay as they are. */
  @Test
  void boxGetsStyleOfClass() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(new Point2D.Double(10, 305), TOLERANCE);
    editing.toggleFormatPainter();

    editing.paintFormatAt(new Point2D.Double(400, 50), TOLERANCE);

    BoxModel_V001 target = parse(editing).freeBoxes().get(1);
    assertEquals("#ffcc00", target.style.fill);
    assertFalse(target.bold);
    assertNull(target.align);
  }

  /** The style of a box goes to a class, which gets the fill only: it has no text look or outline of its own. */
  @Test
  void classGetsStyleOfBox() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(new Point2D.Double(0, 50), TOLERANCE);
    editing.toggleFormatPainter();

    editing.paintFormatAt(new Point2D.Double(10, 305), TOLERANCE);

    ClassDiagramModel_V001 model = parse(editing);
    assertEquals("#e8f0ff", model.classes().get(0).style.fill);
    assertFalse(model.freeBoxes().get(0).italic);
  }

  /** The button of the painter works while a free box is selected. */
  @Test
  void selectedBoxCanBePickedUp() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    assertFalse(editing.canPickUpFormat());

    editing.selectAt(new Point2D.Double(0, 50), TOLERANCE);

    assertTrue(editing.canPickUpFormat());
  }

  private static ClassDiagramModel_V001 parse(DiagramEditing editing) throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source());
  }
}
