package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.ScenePolyline;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.SceneVectorImage;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.VectorImage;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The icon and the colors of a configuration which a stereotype refers to. An icon stands right of the name of a
 * lifeline, and takes the place of the figure of an actor. */
class SequenceStereotypeLookTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"10\" height=\"10\">"
    + "<rect width=\"10\" height=\"10\" fill=\"#0000ff\"/></svg>";
  private static final Map<String, StereotypeLook> LOOKS = Map.of(
    "with_icon", new StereotypeLook("Svc", VectorImage.of(SVG)),
    "icon_only", new StereotypeLook("", VectorImage.of(SVG)),
    "no_icon", new StereotypeLook("Plain", null),
    "red", new StereotypeLook("Red", null).withColors("#ff0000", "#00ff00", "#0000ff"));
  private static final FixedTextMeasurer MEASURER = new FixedTextMeasurer();
  private static final double LINE = 20;

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter =
    new SequenceDiagramLayouter(MEASURER, ChangeColors.NONE, LOOKS::get);

  private SequenceDiagramLayout layout(String lifeline) throws SequenceDiagramParseException {
    return layouter.laidOut(parser.parse("sequencediagram {\n" + lifeline + "\n}"));
  }

  private static <T> List<T> all(SequenceDiagramLayout layout, Class<T> type) {
    return layout.scene.elements.stream().filter(type::isInstance).map(type::cast).toList();
  }

  private static SceneText textNamed(SequenceDiagramLayout layout, String text) {
    return all(layout, SceneText.class).stream().filter(t -> t.text.equals(text)).findFirst().orElseThrow();
  }

  /** The icon stands right of the name of a lifeline, in the height of its first line, and the name and the icon
   * together are centered in the head, which is wider by the icon and the gap. */
  @Test
  void iconRightOfName() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("lifeline Portal at(200) <<:with_icon>>");
    SceneVectorImage icon = all(layout, SceneVectorImage.class).get(0);
    SceneText name = textNamed(layout, "Portal");
    Rectangle2D head = layout.lifelineAreas.get(0).head;
    double reserve = LINE + 4;

    assertEquals(6 * 10 + reserve + 2 * SequenceDiagramStyle.HEAD_PADDING_X, head.getWidth());
    assertTrue(icon.x >= name.left() + name.width);
    assertEquals(LINE, icon.height);
    assertEquals(head.getCenterX() - reserve / 2, name.x, 0.001);
    assertTrue(icon.y <= name.y && name.y <= icon.y + icon.height);
  }

  /** A configuration without a label shows no row, only its icon. */
  @Test
  void iconWithoutLabel() throws SequenceDiagramParseException {
    double plain = layout("lifeline Portal at(200)").lifelineAreas.get(0).head.getHeight();

    assertEquals(plain, layout("lifeline Portal at(200) <<:icon_only>>").lifelineAreas.get(0).head.getHeight());
    assertEquals(1, all(layout("lifeline Portal <<:icon_only>>"), SceneVectorImage.class).size());
  }

  /** The icon of a stereotype takes the place of the stick figure of an actor, in the size of the figure and centered
   * over the name. The name stays below it. */
  @Test
  void iconReplacesFigure() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("actor Clerk at(200) <<:with_icon>>");
    SceneVectorImage icon = all(layout, SceneVectorImage.class).get(0);
    Rectangle2D head = layout.lifelineAreas.get(0).head;

    assertTrue(all(layout, ScenePolygon.class).isEmpty());
    assertTrue(all(layout, ScenePolyline.class).isEmpty());
    assertEquals(SequenceDiagramStyle.ACTOR_FIGURE_HEIGHT, icon.height);
    assertEquals(icon.height, icon.width);
    assertEquals(head.getCenterX(), icon.x + icon.width / 2, 0.001);
    assertEquals(head.getMinY(), icon.y, 0.001);
    assertTrue(textNamed(layout, "Clerk").y > icon.y + icon.height);
  }

  /** The head of an actor is not wider by the icon: it isn't beside the name. */
  @Test
  void actorIconNeedsNoRoom() throws SequenceDiagramParseException {
    assertEquals(layout("actor Clerk at(200)").lifelineAreas.get(0).head.getWidth(),
      layout("actor Clerk at(200) <<:icon_only>>").lifelineAreas.get(0).head.getWidth());
  }

  /** A configuration without an icon leaves the figure where it is. */
  @Test
  void figureStaysWithoutIcon() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("actor Clerk at(200) <<:no_icon>>");

    assertFalse(all(layout, ScenePolygon.class).isEmpty());
    assertTrue(all(layout, SceneVectorImage.class).isEmpty());
  }

  /** A reference to a configuration which the host doesn't know gets the icon which says so, also in place of the
   * figure. */
  @Test
  void unknownReferenceHasProblemIcon() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("actor Clerk at(200) <<:unknown>>");

    assertEquals(1, all(layout, SceneVectorImage.class).size());
    assertTrue(all(layout, ScenePolygon.class).isEmpty());
  }

  /** The colors of the configuration are those of the box and of the texts. */
  @Test
  void colorsOfBoxAndTexts() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("lifeline Portal at(200) <<:red>>");
    SceneRectangle box = all(layout, SceneRectangle.class).get(0);

    assertEquals("#ff0000", box.fill);
    assertEquals("#00ff00", box.stroke);
    assertEquals("#0000ff", textNamed(layout, "Portal").fill);
    assertEquals("#0000ff", textNamed(layout, "<<Red>>").fill);
  }

  /** The colors of the configuration are those of the figure of an actor too: the fill of its head, the color of its
   * lines. */
  @Test
  void colorsOfFigure() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("actor Clerk at(200) <<:red>>");
    ScenePolygon head = all(layout, ScenePolygon.class).get(0);

    assertEquals("#ff0000", head.fill);
    assertEquals("#00ff00", head.stroke);
    assertEquals("#00ff00", all(layout, ScenePolyline.class).get(0).stroke);
  }

  /** An added stereotype marks its icon with a background, like its text. */
  @Test
  void addedStereotypeMarksIcon() throws SequenceDiagramParseException {
    long plain = all(layout("lifeline Portal <<:with_icon>>"), SceneRectangle.class).size();
    long added = all(layout("lifeline Portal <<:with_icon>> change(added, yellow)"), SceneRectangle.class).size();

    assertTrue(added >= plain + 2, "plain " + plain + ", added " + added);
  }
}
