package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceStereotypeLayoutTest {
  /** Every character is 10 wide and a line is 20 high, see FixedTextMeasurer. */
  private static final double LINE = 20;

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();

  private SequenceDiagramLayout layout(String lifeline, StereotypeResolver stereotypes)
      throws SequenceDiagramParseException {
    SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer(), ChangeColors.NONE,
      stereotypes);
    return layouter.laidOut(parser.parse("sequencediagram {\n" + lifeline + "\n}"));
  }

  private SequenceDiagramLayout layout(String lifeline) throws SequenceDiagramParseException {
    return layout(lifeline, StereotypeResolver.NONE);
  }

  private static Rectangle2D headOf(SequenceDiagramLayout layout) {
    return layout.lifelineAreas.get(0).head;
  }

  private static List<String> textsOf(SequenceDiagramLayout layout) {
    return layout.scene.elements.stream().filter(SceneText.class::isInstance).map(SceneText.class::cast)
      .map(text -> text.text).toList();
  }

  /** The stereotype is a row of its own with the angle brackets, above the name: the head is one line higher. */
  @Test
  void stereotypeRow() throws SequenceDiagramParseException {
    SequenceDiagramLayout without = layout("lifeline A at(200)");
    SequenceDiagramLayout with = layout("lifeline A at(200) <<Service>>");

    assertEquals(headOf(without).getHeight() + LINE, headOf(with).getHeight());
    assertEquals(List.of("<<Service>>", "A"), textsOf(with));
  }

  /** The stereotype is never cut off: it makes the head as wide as it needs, also if the width is smaller. */
  @Test
  void stereotypeKeepsHeadWide() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("lifeline A at(200) width=50 <<VeryLongStereotype>>");

    assertEquals((2 + 18 + 2) * 10 + 2 * SequenceDiagramStyle.HEAD_PADDING_X, headOf(layout).getWidth());
  }

  /** A reference shows the label of the configuration, a reference without a label shows no row, and one which the
   * host doesn't know is shown as written. */
  @Test
  void reference() throws SequenceDiagramParseException {
    StereotypeResolver resolver = name -> switch (name) {
      case "svc" -> new StereotypeLook("Svc", null);
      case "quiet" -> new StereotypeLook("", null);
      default -> null;
    };

    assertTrue(textsOf(layout("lifeline A <<:svc>>", resolver)).contains("<<Svc>>"));
    assertEquals(List.of("A"), textsOf(layout("lifeline A <<:quiet>>", resolver)));
    assertTrue(textsOf(layout("lifeline A <<:other>>", resolver)).contains("<<:other>>"));
  }

  /** An added stereotype gets a background, like the stereotype of a class. */
  @Test
  void addedStereotypeMarked() throws SequenceDiagramParseException {
    long plain = rectangles(layout("lifeline A <<Service>>"));
    long added = rectangles(layout("lifeline A <<Service>> change(added, yellow)"));

    assertTrue(added > plain);
  }

  /** A removed stereotype keeps its text and has a line through it. */
  @Test
  void removedStereotypeStruck() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("lifeline A <<Service>> change(removed, yellow)");

    assertTrue(textsOf(layout).contains("<<Service>>"));
    assertTrue(layout.scene.elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
      .anyMatch(line -> line.y1 == line.y2));
  }

  private static long rectangles(SequenceDiagramLayout layout) {
    return layout.scene.elements.stream().filter(SceneRectangle.class::isInstance).count();
  }
}
