package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Selecting classes by their IDs, for the host which has put them into the diagram. */
class SelectBoxesWithIdsTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String DIAGRAM = "classdiagram {\n  class Book (04de91aa) at(10, 20)\n"
    + "  class Page (11111111) at(300, 20)\n  class Cover (22222222) at(10, 400)\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();

  /** One class is selected like any class: it has its menu and its keys. */
  @Test
  void oneClassIsSelected() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);

    editing.selectBoxesWithIds(List.of("11111111"));

    assertEquals("Page", editing.selectedClass().name);
  }

  /** Several classes are selected together, as if they had been picked with a rubber band. */
  @Test
  void severalClassesAreSelectedTogether() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);

    editing.selectBoxesWithIds(List.of("04de91aa", "22222222", "99999999"));

    assertEquals(2, editing.selectedBoxes().size());
    assertNull(editing.selectedClass());
  }

  /** IDs which the diagram doesn't have select nothing. */
  @Test
  void unknownIdsSelectNothing() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);
    editing.selectBoxesWithIds(List.of("04de91aa"));

    editing.selectBoxesWithIds(List.of("99999999"));

    assertFalse(editing.hasSelection());
  }
}
