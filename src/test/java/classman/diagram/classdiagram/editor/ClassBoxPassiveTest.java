package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Until the editor knows the boxes of a diagram, it leaves them as they are while the user works on the rest. */
class ClassBoxPassiveTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String BOX = "box (b0000001) at(0, 0) size(400, 300) radius=12 style(fill=\"#e8f0ff\") \"Billing\"";
  private static final String SOURCE = "classdiagram {\n  " + BOX + "\n  class Book (04de91aa) at(10, 20)\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();

  /** Moving and deleting a class changes nothing about the box. */
  @Test
  void boxSurvivesWorkOnClasses() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(new Point2D.Double(15, 25));
    editing.startDrag(new Point2D.Double(15, 25));
    editing.dragTo(new Point2D.Double(115, 75));
    editing.endDrag();

    assertEquals(1, new ClassDiagramParser_V001().parse(editing.source()).freeBoxes().size());

    editing.deleteSelected();

    var model = new ClassDiagramParser_V001().parse(editing.source());
    assertEquals(0, model.classes().size());
    assertEquals("Billing", model.freeBoxes().get(0).text);
  }
}
