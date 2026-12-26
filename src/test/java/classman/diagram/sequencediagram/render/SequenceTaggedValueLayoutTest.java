package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceTaggedValueLayoutTest {
  /** Every character is 10 wide and a line is 20 high, see FixedTextMeasurer. */
  private static final double LINE = 20;

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();

  private SequenceDiagramLayout layout(String lifeline) throws SequenceDiagramParseException {
    return new SequenceDiagramLayouter(new FixedTextMeasurer(), ChangeColors.NONE)
      .laidOut(parser.parse("sequencediagram {\n" + lifeline + "\n}"));
  }

  private static Rectangle2D headOf(SequenceDiagramLayout layout) {
    return layout.lifelineAreas.get(0).head;
  }

  private static List<SceneText> textsOf(SequenceDiagramLayout layout) {
    return layout.scene.elements.stream().filter(SceneText.class::isInstance).map(SceneText.class::cast).toList();
  }

  private static List<String> stringsOf(SequenceDiagramLayout layout) {
    return textsOf(layout).stream().map(text -> text.text).toList();
  }

  private static long rectangles(SequenceDiagramLayout layout) {
    return layout.scene.elements.stream().filter(SceneRectangle.class::isInstance).count();
  }

  /** Each tagged value is a row {key=value} below the type, and makes the head one line higher. */
  @Test
  void rowsBelowType() throws SequenceDiagramParseException {
    SequenceDiagramLayout without = layout("lifeline A at(200) : T");
    SequenceDiagramLayout with = layout("lifeline A at(200) : T {K=v, L=2, flag=}");

    assertEquals(headOf(without).getHeight() + 3 * LINE, headOf(with).getHeight());
    assertEquals(List.of("A", ": ", "T", "{K=v}", "{L=2}", "{flag}"), stringsOf(with));
    List<SceneText> texts = textsOf(with);
    assertTrue(texts.get(3).y > texts.get(2).y);
    assertTrue(texts.get(4).y > texts.get(3).y);
  }

  /** A head without a width of its own is as wide as its widest row. */
  @Test
  void rowMakesHeadWide() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("lifeline A at(200) {LONGKEY=averylongvalue}");

    assertEquals("{LONGKEY=averylongvalue}".length() * 10 + 2 * SequenceDiagramStyle.HEAD_PADDING_X,
      headOf(layout).getWidth());
  }

  /** A head with a width of its own cuts a row off which is too wide, the head keeps its width. */
  @Test
  void rowCutOffAtFixedWidth() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("lifeline A at(200) width=140 {LONGKEY=averylongvalue}");

    String row = stringsOf(layout).get(1);
    assertEquals(140, headOf(layout).getWidth());
    assertTrue(row.length() < "{LONGKEY=averylongvalue}".length(), row);
    assertTrue(row.startsWith("{LONGKEY"), row);
  }

  /** The rows which can be changed are known in the order shown, inside the head, a removed one has none. */
  @Test
  void areasOfRows() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("lifeline A at(200) {A=1, B=2 change(removed, yellow), C=3}");

    List<Rectangle2D.Double> rows = List.copyOf(layout.lifelineAreas.get(0).taggedValueRows.values());
    assertEquals(2, rows.size());
    assertTrue(rows.get(1).y > rows.get(0).y);
    assertTrue(headOf(layout).contains(rows.get(0)));
    assertTrue(headOf(layout).contains(rows.get(1)));
  }

  /** An added tagged value gets a background, a removed one keeps its text and has a line through it. */
  @Test
  void marks() throws SequenceDiagramParseException {
    long plain = rectangles(layout("lifeline A {K=v}"));
    long added = rectangles(layout("lifeline A {K=v change(added, yellow)}"));
    SequenceDiagramLayout removed = layout("lifeline A {K=v change(removed, yellow)}");

    assertTrue(added > plain);
    assertTrue(stringsOf(removed).contains("{K=v}"));
    assertTrue(removed.scene.elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
      .anyMatch(line -> line.y1 == line.y2));
  }

  /** A changed value is marked in its own part of the row. */
  @Test
  void changedValueMarked() throws SequenceDiagramParseException {
    long plain = rectangles(layout("lifeline A {K=v}"));
    long changed = rectangles(layout("lifeline A {K=v was(yellow, old)}"));

    assertTrue(changed > plain);
  }
}
