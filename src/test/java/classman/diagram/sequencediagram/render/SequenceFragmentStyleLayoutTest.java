package classman.diagram.sequencediagram.render;

import classman.model.v001.shared.FontFamily_V001;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.TextFont;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The style of a fragment: the background of the pentagon and of the operands which a change set does not mark, the
 * color of its lines and texts, the font. */
class SequenceFragmentStyleLayoutTest {
  private static final String LIFELINES = "lifeline A (11111111)\nlifeline B (22222222)\nlifeline C (33333333)\n";
  private static final String STYLE = "style(fill=\"#336699\", textcolor=\"#102030\", linecolor=\"#cc0000\", "
    + "font=CourierPrime, fontsize=16)";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());

  private SequenceDiagramLayout laidOut(String elements) throws SequenceDiagramParseException {
    return layouter.laidOut(parser.parse("sequencediagram {\n" + LIFELINES + elements + "\n}"));
  }

  private static <T> List<T> all(SequenceDiagramLayout layout, Class<T> type) {
    return layout.scene.elements.stream().filter(type::isInstance).map(type::cast).toList();
  }

  private static SceneText textNamed(SequenceDiagramLayout layout, String text) {
    return all(layout, SceneText.class).stream().filter(t -> t.text.equals(text)).findFirst().orElseThrow();
  }

  private static SceneRectangle rectangleAt(SequenceDiagramLayout layout, Rectangle2D.Double box) {
    return all(layout, SceneRectangle.class).stream()
      .filter(r -> r.x == box.x && r.y == box.y && r.width == box.width && r.height == box.height)
      .findFirst().orElseThrow();
  }

  /** The line color reaches the frame, the dividers and the pentagon, the text color and the font the texts. */
  @Test
  void colorsAndFontReachTheScene() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = laidOut("fragment alt " + STYLE + " \"ok\" { operand \"a\" { } operand \"b\" { } }");

    FragmentArea area = layout.fragmentAreas.get(0);
    SceneRectangle frame = all(layout, SceneRectangle.class).stream()
      .filter(r -> r.x == area.box.x && r.y == area.box.y && r.height == area.box.height).findFirst().orElseThrow();
    assertEquals("#cc0000", frame.stroke);
    assertNull(frame.fill);
    SceneLine divider = all(layout, SceneLine.class).stream()
      .filter(line -> line.dashed && line.y1 == area.operands.get(1).box.y).findFirst().orElseThrow();
    assertEquals("#cc0000", divider.stroke);
    ScenePolygon pentagon = all(layout, ScenePolygon.class).get(0);
    assertEquals("#cc0000", pentagon.stroke);
    SceneText label = textNamed(layout, "alt ok");
    assertEquals("#102030", label.fill);
    assertEquals(new TextFont(FontFamily_V001.COURIER, 16), label.font);
    assertEquals("#102030", textNamed(layout, "[a]").fill);
    assertEquals(new TextFont(FontFamily_V001.COURIER, 16), textNamed(layout, "[b]").font);
  }

  /** The fill is the background of the pentagon and of the operands, which stand below everything else. */
  @Test
  void fillReachesPentagonAndOperands() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = laidOut("fragment alt " + STYLE + " { operand { } operand { } }");

    FragmentArea area = layout.fragmentAreas.get(0);
    assertEquals("#336699", all(layout, ScenePolygon.class).get(0).fill);
    for (OperandArea operand : area.operands) {
      SceneRectangle background = rectangleAt(layout, operand.box);
      assertEquals("#336699", background.fill);
      assertNull(background.stroke);
    }
  }

  /** An operand which a change set marks keeps the pale color of the change set: of a new fragment only the pentagon has
   * the fill of the style. */
  @Test
  void markedOperandKeepsTheColorOfTheChangeSet() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = laidOut("fragment change(added, yellow) alt style(fill=\"#336699\") {\n"
      + "operand change(added, yellow) { } operand { } }");

    FragmentArea area = layout.fragmentAreas.get(0);
    assertEquals("#336699", all(layout, ScenePolygon.class).get(0).fill);
    SceneRectangle marked = rectangleAt(layout, area.operands.get(0).box);
    assertNotEquals("#336699", marked.fill);
    assertTrue(marked.fill != null);
    assertEquals("#336699", rectangleAt(layout, area.operands.get(1).box).fill);
  }

  /** A fragment without a style has no background but the white pentagon, and the standard lines, as before. */
  @Test
  void standardFragmentHasNoBackground() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand { } }");

    FragmentArea area = layout.fragmentAreas.get(0);
    long backgrounds = all(layout, SceneRectangle.class).stream()
      .filter(r -> r.fill != null && r.y >= area.box.y).count();
    assertEquals(0, backgrounds);
    assertEquals("#ffffff", all(layout, ScenePolygon.class).get(0).fill.toLowerCase());
  }

  /** A larger font makes the header row higher, so that the pentagon holds the text: each fragment has its own. */
  @Test
  void fontSizeChangesTheHeaderRow() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = laidOut("fragment alt style(fontsize=20) { operand { } }\n"
      + "fragment alt { operand { } }");

    double large = layout.fragmentAreas.get(0).pentagon.height;
    double standard = layout.fragmentAreas.get(1).pentagon.height;
    assertTrue(large > standard, "The pentagon of the larger font is higher");
    assertEquals(large, layout.fragmentAreas.get(0).operands.get(0).contentTop - layout.fragmentAreas.get(0).box.y, 0.001);
  }

  /** A removed fragment keeps its veiled look, whatever its style says. */
  @Test
  void removedFragmentStaysVeiled() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = laidOut("fragment change(removed, yellow) alt " + STYLE + " \"ok\" { operand { } }");

    assertNotEquals("#cc0000", all(layout, ScenePolygon.class).get(0).stroke);
    assertNotEquals("#102030", textNamed(layout, "alt ok").fill);
  }
}
