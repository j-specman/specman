package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.SceneVectorImage;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Links in a sequence diagram: icon and name at the place of the source, above the free boxes, a start of anchor lines.
 * With 10 pixels a character, the link "Bestellung" is 108 x 62 pixels. */
class SeqLinkLayoutTest {
  private static final String LIFELINES =
    "lifeline Alpha (aaaaaaaa) at(60)\nlifeline Beta (bbbbbbbb) at(260)\nmessage (eeeeeee1) aaaaaaaa -> bbbbbbbb \"call\"\n";
  private static final String LINK =
    "link (c1c1c1c1) at(400, 40) <<sequencediagram>> \"classman://#dddddddd,Bestellung\"\n";
  private static final double DELTA = 0.001;

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();

  private SequenceDiagramLayout layout(String elements) throws SequenceDiagramParseException {
    return new SequenceDiagramLayouter(new FixedTextMeasurer(), ChangeColors.NONE)
      .laidOut(parser.parse("sequencediagram {\n" + elements + "\n}"));
  }

  private static int indexOfText(SequenceDiagramLayout layout, String text) {
    for (int index = 0; index < layout.scene.elements.size(); index++) {
      if (layout.scene.elements.get(index) instanceof SceneText drawn && drawn.text.equals(text)) {
        return index;
      }
    }
    throw new AssertionError("No text " + text + " in the scene");
  }

  private static boolean isOnBorder(Rectangle2D.Double frame, double x, double y) {
    boolean onVerticalSide = (Math.abs(x - frame.x) < DELTA || Math.abs(x - frame.getMaxX()) < DELTA)
      && y >= frame.y - DELTA && y <= frame.getMaxY() + DELTA;
    boolean onHorizontalSide = (Math.abs(y - frame.y) < DELTA || Math.abs(y - frame.getMaxY()) < DELTA)
      && x >= frame.x - DELTA && x <= frame.getMaxX() + DELTA;
    return onVerticalSide || onHorizontalSide;
  }

  /** The link stands where its place says, with the size which icon and name make. */
  @Test
  void standsAtItsPlace() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout(LIFELINES + LINK);

    LinkArea area = layout.linkAreas.get(0);
    assertEquals(400, area.frame.x, DELTA);
    assertEquals(40, area.frame.y, DELTA);
    assertEquals(108, area.frame.width, DELTA);
    assertEquals(62, area.frame.height, DELTA);
    assertEquals(1, layout.scene.elements.stream().filter(SceneVectorImage.class::isInstance).count());
  }

  /** The scene tells where the links are, so that whoever shows only the picture can make them clickable. */
  @Test
  void sceneKnowsTheLinks() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout(LIFELINES + LINK);

    assertEquals(layout.linkAreas, layout.scene.linkAreas);
    assertEquals("dddddddd", layout.scene.linkAreas.get(0).link.targetDiagramId());
  }

  /** The area of the scene covers a link which lies away from everything else. */
  @Test
  void sceneCoversLink() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout(LIFELINES + "link at(700, 500) \"http://example.org\" \"Example\"");

    assertEquals(700 + 78, layout.scene.x + layout.scene.width, DELTA);
    assertEquals(500 + 62, layout.scene.y + layout.scene.height, DELTA);
  }

  /** A link is drawn above the free boxes, whatever the order in the source is. */
  @Test
  void aboveFreeBoxes() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout(LIFELINES + LINK + "box at(0, 0) size(600, 300) \"Billing\"");

    assertTrue(indexOfText(layout, "Billing") < indexOfText(layout, "Bestellung"));
  }

  /** A note without a place stands right of the links, not below them. */
  @Test
  void notesKeepClearOfLinks() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout(LIFELINES + LINK + "note \"x\"");

    assertTrue(layout.noteAreas.get(0).frame.x >= layout.linkAreas.get(0).frame.getMaxX());
  }

  /** An anchor line from a link starts at the shape of what the link shows, and leads to its lifeline. */
  @Test
  void anchorLineStartsAtLinkShape() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout(LIFELINES + LINK + "anchor c1c1c1c1 -- bbbbbbbb");

    AnchorLineArea line = layout.anchorLineAreas.get(0);
    LinkArea link = layout.linkAreas.get(0);
    assertTrue(link.hull.stream().anyMatch(part -> isOnBorder(part, line.line.xs[0], line.line.ys[0])),
      "start " + line.line.xs[0] + ", " + line.line.ys[0] + " is not on the shape " + link.hull);
  }

  /** An anchor line from a link can lead to a message too. */
  @Test
  void anchorLineToMessage() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout(LIFELINES + LINK + "anchor c1c1c1c1 -- eeeeeee1");

    assertEquals(1, layout.anchorLineAreas.size());
  }

  /** An anchor line which starts at an ID which neither a note nor a link has, is an error. */
  @Test
  void unknownAnchorStartIsAnError() {
    assertThrows(IllegalArgumentException.class, () -> layout(LIFELINES + LINK + "anchor d1d1d1d1 -- bbbbbbbb"));
  }
}
