package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Selecting one element by its ID, for the host which shows where an element of the model is used. */
class SelectElementWithIdTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String DIAGRAM = """
      classdiagram {
        class Book (04de91aa) at(10, 20) {
          -title (0a0a0a01) : String
          -isbn (0a0a0a02) : String (hidden)
        }
        class Page (11111111) at(300, 20)
        association (33333333) 04de91aa -- 11111111
      }""";

  private final RecordingEditorHost host = new RecordingEditorHost();

  /** A class is selected like any class, and its place is the area to show. */
  @Test
  void classWithItsArea() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);

    assertTrue(editing.selectElementWithId("11111111"));

    assertEquals("Page", editing.selectedClass().name);
    assertEquals(editing.selectedArea(), editing.selectionArea());
  }

  /** A relation is selected, and the area to show reaches from one end of its line to the other. */
  @Test
  void relationWithItsLine() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);

    assertTrue(editing.selectElementWithId("33333333"));

    assertNotNull(editing.selectedRelation());
    Rectangle2D area = editing.selectionArea();
    assertTrue(area.getWidth() > 0, area.toString());
  }

  /** A row of a class is selected within its class, and the area to show is the row. */
  @Test
  void rowOfAClass() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);

    assertTrue(editing.selectMemberWithId("04de91aa", "0a0a0a01"));

    assertEquals("Book", editing.selectedClass().name);
    assertEquals("title", editing.selectedMember().name);
    assertTrue(editing.selectionArea().getHeight() < editing.selectedArea().getHeight());
  }

  /** A member which the class doesn't show leaves the class selected alone. */
  @Test
  void hiddenRowSelectsTheClassOnly() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);

    assertTrue(editing.selectMemberWithId("04de91aa", "0a0a0a02"));

    assertEquals("Book", editing.selectedClass().name);
    assertNull(editing.selectedMember());
  }

  /** A host without a model can't show anything in it, so the editor doesn't offer it. */
  @Test
  void nothingToShowInModelWithoutHostSupport() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);
    editing.selectElementWithId("04de91aa");

    assertFalse(editing.canShowInModel());
  }

  /** The selected class, row or relation is shown in the model of the host by its ID, the row before the class. */
  @Test
  void selectionIsShownInModelById() throws ClassDiagramParseException {
    host.canShowInModel = true;
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);

    editing.selectElementWithId("04de91aa");
    editing.showSelectionInModel();
    editing.selectMemberWithId("04de91aa", "0a0a0a01");
    editing.showSelectionInModel();
    editing.selectElementWithId("33333333");
    editing.showSelectionInModel();

    assertEquals(List.of("04de91aa", "0a0a0a01", "33333333"), host.shownInModel);
  }

  /** With nothing selected, or several boxes together, there is nothing to show. */
  @Test
  void noSelectionOrGroupIsNotShownInModel() throws ClassDiagramParseException {
    host.canShowInModel = true;
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);
    assertFalse(editing.canShowInModel());

    editing.selectBoxesWithIds(List.of("04de91aa", "11111111"));

    assertFalse(editing.canShowInModel());
    editing.showSelectionInModel();
    assertEquals(List.of(), host.shownInModel);
  }

  /** Boxes which are selected together are shown together: the area to show holds all of them. */
  @Test
  void groupAreaHoldsAllBoxes() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);
    editing.selectElementWithId("04de91aa");
    Rectangle2D book = editing.selectedArea();
    editing.selectElementWithId("11111111");
    Rectangle2D page = editing.selectedArea();

    editing.selectBoxesWithIds(List.of("04de91aa", "11111111"));

    Rectangle2D area = editing.selectionArea();
    assertTrue(area.contains(book) && area.contains(page), area.toString());
  }

  /** The links to a diagram are selected, one alone, several together, and the area to show holds them. */
  @Test
  void linksToADiagram() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing("""
        classdiagram {
          class Book (04de91aa) at(10, 20)
          link (c1c1c1c1) at(300, 20) <<sequencediagram>> "classman://#bbbbbbbb,Flow"
          link (c2c2c2c2) at(300, 200) <<sequencediagram>> "classman://#bbbbbbbb,Flow"
          link (c3c3c3c3) at(300, 400) <<sketchdiagram>> "classman://#cccccccc,Mask"
        }""", host);

    assertTrue(editing.selectLinksToDiagram("cccccccc"));
    assertEquals("Mask", editing.selectedLink().displayName());

    assertTrue(editing.selectLinksToDiagram("bbbbbbbb"));
    assertEquals(2, editing.selectedElements().size());
    Rectangle2D area = editing.selectionArea();
    assertTrue(area.getHeight() > 180, area.toString());
  }

  /** A diagram without links to the one asked for leaves the selection as it was. */
  @Test
  void noLinkToADiagramSelectsNothing() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);
    editing.selectElementWithId("04de91aa");

    assertFalse(editing.selectLinksToDiagram("bbbbbbbb"));

    assertEquals("Book", editing.selectedClass().name);
  }

  /** What the diagram doesn't have is not selected, and the selection stays as it was. */
  @Test
  void unknownIdSelectsNothing() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);
    editing.selectElementWithId("04de91aa");

    assertFalse(editing.selectElementWithId("99999999"));
    assertFalse(editing.selectMemberWithId("99999999", "0a0a0a01"));

    assertEquals("Book", editing.selectedClass().name);
  }
}
