package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The links which lead to a diagram are selected in a sequence diagram: one alone, several together. */
class SeqLinkWhereUsedTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = """
      sequencediagram {
        lifeline A (11111111) at(100)
        lifeline B (22222222)
        link (c1c1c1c1) at(400, 100) <<classdiagram>> "classman://#bbbbbbbb,Kunden"
        link (c2c2c2c2) at(400, 300) <<classdiagram>> "classman://#bbbbbbbb,Kunden"
        link (c3c3c3c3) at(400, 500) <<sketchdiagram>> "classman://#cccccccc,Mask"
      }""";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  /** A single link to the diagram is selected alone. */
  @Test
  void oneLinkIsSelectedAlone() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    assertTrue(editing.selectLinksToDiagram("cccccccc"));

    assertEquals("Mask", editing.selectedLink().displayName());
  }

  /** Several links to the diagram are selected together, and the area to show holds all of them. */
  @Test
  void severalLinksAreSelectedTogether() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    assertTrue(editing.selectLinksToDiagram("bbbbbbbb"));

    assertEquals(2, editing.selectedElements().size());
    assertTrue(editing.selectedElements().stream().allMatch(LinkModel_V001.class::isInstance));
    Rectangle2D area = editing.selectionArea();
    assertTrue(area.getHeight() > 180, area.toString());
  }

  /** A diagram without a link to the one asked for keeps the selection as it was. */
  @Test
  void noLinkToTheDiagramChangesNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectLinksToDiagram("cccccccc");

    assertFalse(editing.selectLinksToDiagram("dddddddd"));

    assertEquals("Mask", editing.selectedLink().displayName());
  }
}
