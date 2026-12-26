package classman.diagram.sequencediagram.render;

import classman.model.v001.shared.FontFamily_V001;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.ScenePolyline;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.TextFont;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The style of a lifeline: colors and font of its head, the color of its dashed line. */
class SequenceLifelineStyleLayoutTest {
  private static final Map<String, StereotypeLook> LOOKS = Map.of(
    "red", new StereotypeLook("Red", null).withColors("#ff0000", "#00ff00", "#0000ff"));

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter =
    new SequenceDiagramLayouter(new FixedTextMeasurer(), ChangeColors.NONE, LOOKS::get);

  private SequenceDiagramLayout layout(String lifelines) throws SequenceDiagramParseException {
    return layouter.laidOut(parser.parse("sequencediagram {\n" + lifelines + "\n}"));
  }

  private static <T> List<T> all(SequenceDiagramLayout layout, Class<T> type) {
    return layout.scene.elements.stream().filter(type::isInstance).map(type::cast).toList();
  }

  private static SceneText textNamed(SequenceDiagramLayout layout, String text) {
    return all(layout, SceneText.class).stream().filter(t -> t.text.equals(text)).findFirst().orElseThrow();
  }

  private static SceneLine dashedLine(SequenceDiagramLayout layout) {
    return all(layout, SceneLine.class).stream().filter(line -> line.dashed).findFirst().orElseThrow();
  }

  /** The style reaches the box, the texts, the font and the dashed line below the head. */
  @Test
  void styleReachesTheScene() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("lifeline Portal at(100) style(fill=\"#336699\", textcolor=\"#102030\", "
      + "linecolor=\"#cc0000\", font=CourierPrime, fontsize=16) : Store");

    SceneRectangle box = all(layout, SceneRectangle.class).get(0);
    assertEquals("#336699", box.fill);
    assertEquals("#cc0000", box.stroke);
    SceneText name = textNamed(layout, "Portal");
    assertEquals("#102030", name.fill);
    assertEquals(new TextFont(FontFamily_V001.COURIER, 16), name.font);
    assertEquals("#102030", textNamed(layout, "Store").fill);
    assertEquals("#cc0000", dashedLine(layout).stroke);
  }

  /** The style colors the figure of an actor: the fill its head, the line color all its lines. */
  @Test
  void styleReachesTheFigure() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("actor Clerk at(100) style(fill=\"#336699\", linecolor=\"#cc0000\")");

    ScenePolygon head = all(layout, ScenePolygon.class).get(0);
    assertEquals("#336699", head.fill);
    assertEquals("#cc0000", head.stroke);
    assertEquals("#cc0000", all(layout, ScenePolyline.class).get(0).stroke);
  }

  /** What the style says wins over the configuration of the stereotype, the configuration fills in the rest. */
  @Test
  void styleWinsOverConfiguration() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("lifeline Portal at(100) style(fill=\"#336699\") <<:red>>");

    SceneRectangle box = all(layout, SceneRectangle.class).get(0);
    assertEquals("#336699", box.fill);
    assertEquals("#00ff00", box.stroke, "border of the configuration");
    assertEquals("#0000ff", textNamed(layout, "Portal").fill, "text color of the configuration");
  }

  /** Without a style the dashed line keeps its color, also if the configuration has a border color. */
  @Test
  void configurationDoesNotColorTheDashedLine() throws SequenceDiagramParseException {
    assertEquals(dashedLine(layout("lifeline A")).stroke, dashedLine(layout("lifeline A <<:red>>")).stroke);
  }

  /** A removed lifeline shows its colors veiled. */
  @Test
  void removedLifelineIsVeiled() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("lifeline Portal (11111111) change(removed, yellow) "
      + "style(fill=\"#336699\", linecolor=\"#cc0000\")");

    SceneRectangle box = all(layout, SceneRectangle.class).stream().filter(r -> r.fill != null).findFirst().orElseThrow();
    assertNotEquals("#336699", box.fill);
    assertNotEquals("#cc0000", box.stroke);
    assertNotEquals("#cc0000", dashedLine(layout).stroke);
  }

  private static SceneRectangle barOf(SequenceDiagramLayout layout, String lifelineId) {
    ActivationArea area = layout.activationAreas.stream()
      .filter(bar -> lifelineId.equals(bar.activation.lifelineId)).findFirst().orElseThrow();
    return all(layout, SceneRectangle.class).stream()
      .filter(r -> r.x == area.bar.x && r.y == area.bar.y).findFirst().orElseThrow();
  }

  private static final String CALL = "\nlifeline Client (aaaaaaaa) at(100)\n"
    + "message (11111111) aaaaaaaa -> bbbbbbbb \"call\" arrives(a0000001)\n"
    + "return (22222222) bbbbbbbb -> aaaaaaaa leaves(a0000001)\n"
    + "activation (a0000001) bbbbbbbb from 11111111 to 22222222\n";

  /** The bars of a lifeline have the colors of its head: the fill and the line color of its style, and what its
   * stereotype configuration gives for the rest. A lifeline without a style keeps the standard bar. */
  @Test
  void barsHaveTheColorsOfTheHead() throws SequenceDiagramParseException {
    SequenceDiagramLayout styled = layout("lifeline Portal (bbbbbbbb) at(400) style(fill=\"#336699\", "
      + "linecolor=\"#cc0000\")" + CALL);
    SequenceDiagramLayout configured = layout("lifeline Portal (bbbbbbbb) at(400) style(fill=\"#336699\") <<:red>>"
      + CALL);
    SequenceDiagramLayout plain = layout("lifeline Portal (bbbbbbbb) at(400)" + CALL);

    SceneRectangle bar = barOf(styled, "bbbbbbbb");
    assertEquals("#336699", bar.fill);
    assertEquals("#cc0000", bar.stroke);
    assertEquals("#336699", barOf(configured, "bbbbbbbb").fill);
    assertEquals("#00ff00", barOf(configured, "bbbbbbbb").stroke, "border of the configuration");
    SceneRectangle standard = barOf(plain, "bbbbbbbb");
    assertEquals(all(plain, SceneRectangle.class).get(0).fill, standard.fill);
    assertEquals(all(plain, SceneRectangle.class).get(0).stroke, standard.stroke);
  }

  /** A larger font makes the head larger and each head is measured in its own font. */
  @Test
  void fontSizeChangesTheHead() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("lifeline A at(100)\nlifeline B at(400) style(fontsize=20)");

    assertTrue(layout.lifelineAreas.get(1).head.getHeight() > layout.lifelineAreas.get(0).head.getHeight());
    assertTrue(layout.lifelineAreas.get(1).head.getWidth() >= layout.lifelineAreas.get(0).head.getWidth());
  }
}
