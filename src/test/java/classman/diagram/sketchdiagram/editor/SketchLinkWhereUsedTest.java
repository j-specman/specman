package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The links which lead to a diagram are selected in a sketch diagram: one alone, several together, those in groups
 * too. */
class SketchLinkWhereUsedTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = """
      sketchdiagram (a1b2c3d4) {
        box (b0b0b0b1) at(0, 0) size(100, 60) "Box"
        link (c1c1c1c1) at(300, 100) <<classdiagram>> "classman://#bbbbbbbb,Kunden"
        link (c2c2c2c2) at(300, 400) <<classdiagram>> "classman://#bbbbbbbb,Kunden"
        link (c3c3c3c3) at(600, 100) <<sketchdiagram>> "classman://#cccccccc,Mask"
      }""";

  private final RecordingSketchEditorHost host = new RecordingSketchEditorHost(SOURCE);

  private SketchDiagramEditing open() throws SketchDiagramParseException {
    return new SketchDiagramEditing(SOURCE, host, new Random(1));
  }

  /** A single link to the diagram is selected alone. */
  @Test
  void oneLinkIsSelectedAlone() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open();

    assertTrue(editing.selectLinksToDiagram("cccccccc"));

    assertEquals("Mask", editing.selectedLink().displayName());
  }

  /** Several links to the diagram are selected together, and the area to show holds all of them. */
  @Test
  void severalLinksAreSelectedTogether() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open();

    assertTrue(editing.selectLinksToDiagram("bbbbbbbb"));

    assertEquals(2, editing.selectedElements().size());
    assertTrue(editing.selectedElements().stream().allMatch(LinkModel_V001.class::isInstance));
    Rectangle2D area = editing.selectionArea();
    assertTrue(area.getHeight() > 280, area.toString());
  }

  /** A diagram without a link to the one asked for keeps the selection as it was. */
  @Test
  void noLinkToTheDiagramChangesNothing() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open();
    editing.selectLinksToDiagram("cccccccc");

    assertFalse(editing.selectLinksToDiagram("dddddddd"));

    assertEquals("Mask", editing.selectedLink().displayName());
  }
}
