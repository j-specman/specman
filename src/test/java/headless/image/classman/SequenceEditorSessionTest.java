package headless.image.classman;

import classman.diagram.sequencediagram.editor.SequenceDiagramEditing;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import org.junit.jupiter.api.Test;
import specman.editarea.image.classman.ClassmanImageEditArea;
import specman.editarea.image.classman.ClassmanAreaHost;
import specman.editarea.image.classman.ClassmanKinds;

import java.awt.geom.Point2D;

import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The sequence diagram editor reports each operation to the edit area, so Specman's undo history holds them. */
class SequenceEditorSessionTest extends AbstractClassmanTest {
  private static final String SEQUENCE = "sequencediagram {\n    lifeline A (11111111) at(100)\n"
    + "    lifeline B (22222222)\n    message 11111111 -> 22222222 \"go\"\n}\n";

  private SequenceDiagramEditing movedB(ClassmanImageEditArea diagram) throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(diagram.getSource(),
      ClassmanKinds.kinds().sequenceDiagram.editorHost(new ClassmanAreaHost(diagram)));
    Point2D grab = new Point2D.Double(240, 5);
    editing.selectAt(grab);
    editing.startDrag(grab);
    editing.dragTo(new Point2D.Double(340, 5));
    editing.endDrag();
    return editing;
  }

  /** Scenario: Moving a lifeline is one step of Specman's history, which works after the editor has closed. */
  @Test
  void moveIsOneUndoStep() throws SequenceDiagramParseException {
    ClassmanImageEditArea diagram = diagramWithSource(containerOfNewStep(), SEQUENCE);

    movedB(diagram);

    assertTrue(diagram.getSource().contains("at(340)"), diagram.getSource());
    specman.undo();
    assertEquals(SEQUENCE, diagram.getSource());
  }

  /** Scenario: Undo and redo of the editor take the move back and forth in the area, and the editor shows what the
   * area has. */
  @Test
  void undoAndRedoInTheEditor() throws SequenceDiagramParseException {
    ClassmanImageEditArea diagram = diagramWithSource(containerOfNewStep(), SEQUENCE);
    SequenceDiagramEditing editing = movedB(diagram);
    String moved = diagram.getSource();

    editing.undo();

    assertEquals(SEQUENCE, diagram.getSource());
    assertEquals(SEQUENCE, editing.source());

    editing.redo();

    assertEquals(moved, diagram.getSource());
    assertEquals(moved, editing.source());
  }
}
