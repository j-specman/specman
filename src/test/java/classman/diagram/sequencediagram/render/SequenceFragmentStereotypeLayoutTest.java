package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.ScenePolygon;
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

import static classman.diagram.common.render.DiagramStyle.PADDING_X;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The stereotype of a fragment: it replaces the word of the operator in the pentagon, stands before the text, its icon
 * follows the text, and the colors of its configuration are those of the fragment. */
class SequenceFragmentStereotypeLayoutTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"10\" height=\"10\">"
    + "<rect width=\"10\" height=\"10\" fill=\"#0000ff\"/></svg>";
  private static final Map<String, StereotypeLook> LOOKS = Map.of(
    "with_icon", new StereotypeLook("Svc", VectorImage.of(SVG)),
    "icon_only", new StereotypeLook("", VectorImage.of(SVG)),
    "red", new StereotypeLook("Red", null).withColors("#ff0000", "#00ff00", "#0000ff"));
  private static final double LINE = 20;
  private static final double CHAR = 10;

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter =
    new SequenceDiagramLayouter(new FixedTextMeasurer(), ChangeColors.NONE, LOOKS::get);

  private SequenceDiagramLayout layout(String fragment) throws SequenceDiagramParseException {
    return layouter.laidOut(parser.parse("sequencediagram {\nlifeline A (11111111)\nlifeline B (22222222)\n"
      + fragment + "\n}"));
  }

  private static <T> List<T> all(SequenceDiagramLayout layout, Class<T> type) {
    return layout.scene.elements.stream().filter(type::isInstance).map(type::cast).toList();
  }

  private static SceneText textNamed(SequenceDiagramLayout layout, String text) {
    return all(layout, SceneText.class).stream().filter(t -> t.text.equals(text)).findFirst().orElseThrow();
  }

  private static boolean hasText(SequenceDiagramLayout layout, String text) {
    return all(layout, SceneText.class).stream().anyMatch(t -> t.text.equals(text));
  }

  /** The row of a configuration stands in the pentagon instead of the word of the operator, and the text follows it. */
  @Test
  void stereotypeReplacesTheOperator() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("fragment alt <<:red>> \"tenant\" { operand { } }");

    SceneText row = textNamed(layout, "<<Red>>");
    SceneText name = textNamed(layout, "tenant");
    assertFalse(hasText(layout, "alt tenant"));
    assertFalse(hasText(layout, "alt"));
    assertEquals(row.left() + row.width + CHAR, name.left(), 0.001);
    Rectangle2D.Double pentagon = layout.fragmentAreas.get(0).pentagon;
    assertEquals(pentagon.x + PADDING_X, row.left(), 0.001);
    assertEquals(pentagon.width, 2 * PADDING_X + 7 * CHAR + CHAR + 6 * CHAR, 0.001);
  }

  /** The text of the fragment is typed right of the stereotype row. */
  @Test
  void textIsTypedBehindTheRow() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("fragment alt <<:red>> \"tenant\" { operand { } }");

    FragmentArea area = layout.fragmentAreas.get(0);
    SceneText name = textNamed(layout, "tenant");
    assertEquals(name.left(), area.labelTextArea.x, 0.001);
    assertEquals(name.width, area.labelTextArea.width, 0.001);
  }

  /** The icon of the configuration follows the name, in the height of the text. */
  @Test
  void iconFollowsTheName() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("fragment alt <<:with_icon>> \"tenant\" { operand { } }");

    SceneVectorImage icon = all(layout, SceneVectorImage.class).get(0);
    SceneText name = textNamed(layout, "tenant");
    Rectangle2D.Double pentagon = layout.fragmentAreas.get(0).pentagon;
    assertEquals(name.left() + name.width + 4, icon.x, 0.001);
    assertEquals(LINE, icon.height);
    assertTrue(icon.x + icon.width + PADDING_X <= pentagon.getMaxX() + 0.001);
  }

  /** A configuration without a label and a fragment without a text: the pentagon shows only the icon. */
  @Test
  void iconAloneFillsThePentagon() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("fragment alt <<:icon_only>> { operand { } }");

    assertTrue(all(layout, SceneText.class).stream().noneMatch(t -> t.text.contains("alt") || t.text.contains("<<")));
    SceneVectorImage icon = all(layout, SceneVectorImage.class).get(0);
    Rectangle2D.Double pentagon = layout.fragmentAreas.get(0).pentagon;
    assertEquals(pentagon.x + PADDING_X, icon.x, 0.001);
    assertEquals(2 * PADDING_X + LINE, pentagon.width, 0.001);
  }

  /** The icon without a label stands right of the text of the fragment, without a gap in front of an empty text. */
  @Test
  void iconBehindTextWithoutLabel() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("fragment group <<:icon_only>> \"tenant\" { operand { } }");

    SceneText name = textNamed(layout, "tenant");
    SceneVectorImage icon = all(layout, SceneVectorImage.class).get(0);
    assertFalse(hasText(layout, "group"));
    assertEquals(layout.fragmentAreas.get(0).pentagon.x + PADDING_X, name.left(), 0.001);
    assertEquals(name.left() + name.width + 4, icon.x, 0.001);
  }

  /** A free text stereotype is shown as written, with no icon. A reference which the host doesn't know too, with the
   * icon which says so. */
  @Test
  void freeTextAndUnknownReference() throws SequenceDiagramParseException {
    SequenceDiagramLayout free = layout("fragment alt <<Database Configured>> { operand { } }");
    SequenceDiagramLayout unknown = layout("fragment alt <<:gone>> { operand { } }");

    assertTrue(hasText(free, "<<Database Configured>>"));
    assertTrue(all(free, SceneVectorImage.class).isEmpty());
    assertTrue(hasText(unknown, "<<:gone>>"));
    assertEquals(1, all(unknown, SceneVectorImage.class).size());
  }

  /** Without a stereotype the pentagon is what it was. */
  @Test
  void noStereotypeKeepsTheOperatorWord() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("fragment alt \"tenant\" { operand { } }");

    assertTrue(hasText(layout, "alt tenant"));
    assertTrue(all(layout, SceneVectorImage.class).isEmpty());
  }

  /** The operator word and the text of the fragment are bold, the stereotype row and the guards are not. */
  @Test
  void pentagonTextIsBoldButStereotypeAndGuardAreNot() throws SequenceDiagramParseException {
    SequenceDiagramLayout plain = layout("fragment alt \"tenant\" { operand \"g\" { } }");
    SequenceDiagramLayout stereotyped = layout("fragment alt <<:red>> \"tenant\" { operand { } }");

    assertTrue(textNamed(plain, "alt tenant").bold);
    assertFalse(textNamed(plain, "[g]").bold);
    assertTrue(textNamed(stereotyped, "tenant").bold);
    assertFalse(textNamed(stereotyped, "<<Red>>").bold);
  }

  /** The colors of the configuration are the fill, the lines and the texts of the fragment; its own style wins. */
  @Test
  void colorsOfTheConfiguration() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("fragment alt <<:red>> \"t\" { operand \"g\" { } }");
    SequenceDiagramLayout own = layout("fragment alt style(fill=\"#112233\") <<:red>> \"t\" { operand { } }");

    ScenePolygon pentagon = all(layout, ScenePolygon.class).get(0);
    assertEquals("#ff0000", pentagon.fill);
    assertEquals("#00ff00", pentagon.stroke);
    assertEquals("#0000ff", textNamed(layout, "t").fill);
    assertEquals("#0000ff", textNamed(layout, "[g]").fill);
    Rectangle2D.Double operand = layout.fragmentAreas.get(0).operands.get(0).box;
    assertTrue(all(layout, SceneRectangle.class).stream()
      .anyMatch(r -> r.x == operand.x && r.y == operand.y && "#ff0000".equals(r.fill)));
    ScenePolygon ownPentagon = all(own, ScenePolygon.class).get(0);
    assertEquals("#112233", ownPentagon.fill);
    assertEquals("#00ff00", ownPentagon.stroke);
  }

  /** A stereotype which a change set changed is marked like the one of a lifeline. */
  @Test
  void changedStereotypeIsMarked() throws SequenceDiagramParseException {
    int plain = all(layout("fragment alt <<Svc>> { operand { } }"), SceneRectangle.class).size();
    int marked = all(layout("fragment alt <<Svc>> was(yellow, Old) { operand { } }"), SceneRectangle.class).size();

    assertEquals(plain + 1, marked);
  }

  /** A fragment can be wider than its stereotype and text: the box is at least as wide as the pentagon. */
  @Test
  void boxIsAtLeastAsWideAsThePentagon() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout(
      "fragment alt <<Database Configured Somehow Very Long>> \"and a long text\" covers 11111111 { operand { } }");

    FragmentArea area = layout.fragmentAreas.get(0);
    assertTrue(area.box.width >= area.pentagon.width);
    assertNull(area.fragment.style.fill);
  }
}
