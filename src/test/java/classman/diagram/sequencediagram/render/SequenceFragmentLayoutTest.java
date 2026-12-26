package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.DiagramStyle;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The boxes of fragments: what they enclose, how their operands stack, where the guards stand. */
class SequenceFragmentLayoutTest {
  private static final String LIFELINES = "lifeline A (11111111)\nlifeline B (22222222)\nlifeline C (33333333)\n";
  private static final double DELTA = 0.001;

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final FixedTextMeasurer measurer = new FixedTextMeasurer();
  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(measurer);

  private SequenceDiagramLayout laidOut(String elements) throws SequenceDiagramParseException {
    return layouter.laidOut(parser.parse("sequencediagram {\n" + LIFELINES + elements + "\n}"));
  }

  private static double centerOf(SequenceDiagramLayout layout, int lifelineIndex) {
    return layout.lifelineAreas.get(lifelineIndex).head.getCenterX();
  }

  private static List<SceneText> texts(SequenceDiagramLayout layout) {
    return layout.scene.elements.stream().filter(SceneText.class::isInstance).map(SceneText.class::cast).toList();
  }

  private static boolean hasText(SequenceDiagramLayout layout, String text) {
    return texts(layout).stream().anyMatch(each -> each.text.equals(text));
  }

  /** An operand ends a little below the short bar of its last message, so the bar doesn't touch the edge. */
  @Test
  void operandEndsBelowTheLastBar() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand { message (aaaaaaa1) 11111111 -> 22222222 \"one\" } }\n"
        + "activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa1\n");

    ActivationArea bar = layout.activationAreas.get(0);
    assertTrue(layout.fragmentAreas.get(0).box.getMaxY() - bar.bar.getMaxY()
        >= SequenceDiagramStyle.OPERAND_BOTTOM_GAP - DELTA);
  }

  /** A fragment stands a little below the short bar of the message before it, so the bar doesn't touch the edge. */
  @Test
  void fragmentStartsBelowTheBarOfTheMessageBefore() throws Exception {
    SequenceDiagramLayout layout = laidOut("message (aaaaaaa1) 11111111 -> 22222222 \"one\"\n"
        + "fragment alt { operand { message (aaaaaaa2) 11111111 -> 22222222 \"two\" } }\n"
        + "activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa1\n");

    ActivationArea bar = layout.activationAreas.get(0);
    assertTrue(layout.fragmentAreas.get(0).box.y - bar.bar.getMaxY()
        >= SequenceDiagramStyle.FRAGMENT_TOP_GAP - DELTA);
  }

  /** A message inside of an operand is laid out in the time of the source, like one outside of a fragment. */
  @Test
  void eventsInsideOfFragmentsTakeTheirRows() throws Exception {
    SequenceDiagramLayout layout = laidOut("message 11111111 -> 22222222 \"one\"\n"
        + "fragment alt { operand \"g\" { message 22222222 -> 11111111 \"two\" }\n"
        + "  operand { message 11111111 -> 22222222 \"three\" fragment opt { operand { destroy 22222222 } } } }\n");

    assertEquals(3, layout.messageAreas.size());
    assertTrue(layout.messageAreas.get(0).arrowY < layout.messageAreas.get(1).arrowY);
    assertTrue(layout.messageAreas.get(1).arrowY < layout.messageAreas.get(2).arrowY);
    assertEquals(1, layout.destroyAreas.size());
    assertTrue(layout.messageAreas.get(2).arrowY < layout.destroyAreas.get(0).y);
  }

  /** The box encloses the arrows of its operands to the left, to the right, above and below. */
  @Test
  void boxEnclosesItsArrows() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand { message 11111111 -> 22222222 \"one\" }\n"
        + " operand { message 22222222 -> 11111111 \"two\" } }");

    Rectangle2D.Double box = layout.fragmentAreas.get(0).box;
    for (MessageArea message : layout.messageAreas) {
      assertTrue(box.x < Math.min(message.fromX, message.toX));
      assertTrue(box.getMaxX() > Math.max(message.fromX, message.toX));
      assertTrue(box.y < message.arrowY);
      assertTrue(box.getMaxY() > message.arrivalY);
    }
  }

  /** The box spans the lifelines which covers names, also one which no event touches. */
  @Test
  void boxSpansNamedLifelines() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt covers 11111111 33333333 { operand { message 11111111 -> 22222222 } }");

    Rectangle2D.Double box = layout.fragmentAreas.get(0).box;
    assertTrue(box.x < centerOf(layout, 0));
    assertTrue(box.getMaxX() > centerOf(layout, 2));
  }

  /** A lifeline between the named ones is inside of the box. */
  @Test
  void boxIncludesLifelineBetween() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt covers 11111111 33333333 { operand { } }");

    Rectangle2D.Double box = layout.fragmentAreas.get(0).box;
    assertTrue(box.x < centerOf(layout, 1) && centerOf(layout, 1) < box.getMaxX());
  }

  /** Without covers the box spans the lifelines which its messages touch and no others. */
  @Test
  void boxSpansLifelinesOfItsMessages() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand { message 22222222 -> 33333333 } }");

    Rectangle2D.Double box = layout.fragmentAreas.get(0).box;
    assertTrue(box.x > centerOf(layout, 0));
    assertTrue(box.x < centerOf(layout, 1));
    assertTrue(box.getMaxX() > centerOf(layout, 2));
  }

  /** A fragment which covers nothing and holds nothing spans all lifelines. */
  @Test
  void emptyFragmentSpansAllLifelines() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand { } }");

    Rectangle2D.Double box = layout.fragmentAreas.get(0).box;
    assertTrue(box.x < centerOf(layout, 0));
    assertTrue(box.getMaxX() > centerOf(layout, 2));
  }

  /** A lifeline which covers names but the diagram doesn't have is reported. */
  @Test
  void unknownCoveredLifeline() {
    IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
        () -> laidOut("fragment alt covers 99999999 { operand { } }"));
    assertTrue(error.getMessage().contains("99999999"), error.getMessage());
  }

  /** The box of an inner fragment stands inside of the one of the outer fragment, with a margin on both sides. */
  @Test
  void nestedBoxIsInset() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand { fragment opt { operand {\n"
        + "message 11111111 -> 22222222 \"one\" } } } }");

    Rectangle2D.Double outer = layout.fragmentAreas.get(0).box;
    Rectangle2D.Double inner = layout.fragmentAreas.get(1).box;
    assertEquals(0, layout.fragmentAreas.get(0).depth);
    assertEquals(1, layout.fragmentAreas.get(1).depth);
    assertTrue(inner.x - outer.x >= SequenceDiagramStyle.FRAGMENT_INSET - DELTA);
    assertTrue(outer.getMaxX() - inner.getMaxX() >= SequenceDiagramStyle.FRAGMENT_INSET - DELTA);
    assertTrue(inner.y > outer.y);
    assertTrue(inner.getMaxY() < outer.getMaxY());
  }

  /** The second operand starts where the first ends, with a dashed line at that y across the box. */
  @Test
  void operandsStackWithSeparator() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand { message 11111111 -> 22222222 \"one\" }\n"
        + " operand { message 22222222 -> 11111111 \"two\" } }");

    FragmentArea area = layout.fragmentAreas.get(0);
    OperandArea first = area.operands.get(0);
    OperandArea second = area.operands.get(1);
    assertEquals(first.box.getMaxY(), second.box.y, DELTA);
    assertEquals(area.box.getMaxY(), second.box.getMaxY(), DELTA);
    assertTrue(layout.scene.elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
        .anyMatch(line -> line.dashed && Math.abs(line.y1 - second.box.y) < DELTA && line.y1 == line.y2
            && Math.abs(line.x1 - area.box.x) < DELTA && Math.abs(line.x2 - area.box.getMaxX()) < DELTA));
    assertTrue(layout.messageAreas.get(0).arrowY < second.box.y);
    assertTrue(layout.messageAreas.get(1).arrowY > second.box.y);
  }

  /** The guard is drawn in square brackets, an operand without one has no text. */
  @Test
  void guardInBrackets() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand \"ok\" { } operand { } }");

    assertTrue(hasText(layout, "[ok]"));
    assertEquals(1, texts(layout).stream().filter(each -> each.text.startsWith("[")).count());
    assertNotNull(layout.fragmentAreas.get(0).operands.get(0).guardArea);
    assertEquals(null, layout.fragmentAreas.get(0).operands.get(1).guardArea);
  }

  /** The pentagon shows the operator and its text. */
  @Test
  void pentagonShowsOperator() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment loop \"1, *\" { operand { } }\nfragment opt { operand { } }");

    assertTrue(hasText(layout, "loop 1, *"));
    assertTrue(hasText(layout, "opt"));
    FragmentArea area = layout.fragmentAreas.get(0);
    assertEquals(area.box.x, area.pentagon.x, DELTA);
    assertEquals(area.box.y, area.pentagon.y, DELTA);
    assertEquals(measurer.width("loop 1, *", false) + 2 * DiagramStyle.PADDING_X, area.pentagon.width, DELTA);
  }

  /** A group shows only its text in the pentagon, and its word as long as it has none. */
  @Test
  void groupShowsOnlyItsText() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment group \"Effect\" { operand { } }\n"
        + "fragment group { operand { } }");

    assertTrue(hasText(layout, "Effect"));
    assertTrue(!hasText(layout, "group Effect"));
    assertTrue(hasText(layout, "group"));
    FragmentArea named = layout.fragmentAreas.get(0);
    assertEquals(measurer.width("Effect", false) + 2 * DiagramStyle.PADDING_X, named.pentagon.width, DELTA);
    assertEquals(named.pentagon.x + DiagramStyle.PADDING_X, named.labelTextArea.x, DELTA);
  }

  /** An empty group is as flat as its header row: the bottom of the box is the bottom of the pentagon, a thin band. An
   * empty opt is higher, it keeps the room for a bar. */
  @Test
  void emptyGroupIsAsFlatAsItsHeader() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment group \"Effect\" { operand { } }\n"
        + "fragment opt { operand { } }");

    FragmentArea group = layout.fragmentAreas.get(0);
    assertEquals(group.pentagon.getMaxY(), group.box.getMaxY(), DELTA);
    assertEquals(group.operands.get(0).contentTop, group.box.getMaxY(), DELTA);
    FragmentArea opt = layout.fragmentAreas.get(1);
    assertTrue(opt.box.getMaxY() > opt.pentagon.getMaxY() + 1);
  }

  /** A group which holds a message keeps the air below the content like any fragment: the flatness is for an empty one. */
  @Test
  void groupWithContentIsNotFlat() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment group \"Effect\" { operand {\n"
        + "message (aaaaaaa1) 11111111 -> 22222222 \"m\"\n } }");

    FragmentArea group = layout.fragmentAreas.get(0);
    MessageArea message = layout.messageAreas.get(0);
    assertTrue(group.box.getMaxY() > message.arrowY + 1);
  }

  /** The guard of the first operand stands right of the pentagon, the one of the second at the left margin. */
  @Test
  void guardsStandInTheCorner() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand \"a\" { } operand \"b\" { } }");

    FragmentArea area = layout.fragmentAreas.get(0);
    assertEquals(area.pentagon.getMaxX() + DiagramStyle.PADDING_X, area.operands.get(0).guardArea.x, DELTA);
    assertEquals(area.box.x + DiagramStyle.PADDING_X, area.operands.get(1).guardArea.x, DELTA);
    assertEquals(area.operands.get(1).box.y + DiagramStyle.PADDING_Y, area.operands.get(1).guardArea.y, DELTA);
  }

  /** A guard which the user has moved stands at the percent of the operand box. */
  @Test
  void movedGuard() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand \"a\" at(50%, 50%) { } }");

    OperandArea operand = layout.fragmentAreas.get(0).operands.get(0);
    assertEquals(operand.box.x + operand.box.width / 2, operand.guardArea.x, DELTA);
    assertEquals(operand.box.y + operand.box.height / 2, operand.guardArea.y, DELTA);
  }

  /** A guard which would stick out at the right is moved left into the box, but not left of the pentagon in the
   * first operand. */
  @Test
  void guardStaysInTheBox() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand \"a long guard text\" at(100%, 0%) { } }\n"
        + "fragment alt covers 11111111 { operand \"x\" at(0%, 0%) { } }");

    OperandArea moved = layout.fragmentAreas.get(0).operands.get(0);
    assertTrue(moved.guardArea.getMaxX() <= layout.fragmentAreas.get(0).box.getMaxX() - DiagramStyle.PADDING_X + DELTA);
    FragmentArea other = layout.fragmentAreas.get(1);
    assertEquals(other.pentagon.getMaxX() + DiagramStyle.PADDING_X, other.operands.get(0).guardArea.x, DELTA);
  }

  /** An empty operand is as high as its header and the least height of a bar. */
  @Test
  void emptyOperandHasLeastHeight() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand { } }");

    double header = measurer.lineHeight() + 2 * DiagramStyle.PADDING_Y;
    assertEquals(header + SequenceDiagramStyle.ACTIVATION_MIN_HEIGHT, layout.fragmentAreas.get(0).box.height, DELTA);
  }

  /** The y of a fragment is honored below the least place and raised to it above: the usual air below the arrow of the
   * message before it. No room is kept for the short bar of that message, bars run through the box of a fragment. */
  @Test
  void fragmentAtItsY() throws Exception {
    String message = "message 11111111 -> 22222222 \"one\"\n";
    double natural = laidOut(message + "fragment alt { operand { } }").fragmentAreas.get(0).box.y;
    double arrowY = laidOut(message).messageAreas.get(0).arrowY;

    assertEquals(natural + 100, laidOut(message + "fragment y=" + (int) (natural + 100) + " alt { operand { } }")
        .fragmentAreas.get(0).box.y, DELTA);
    assertEquals(arrowY + SequenceDiagramStyle.FRAGMENT_TOP_GAP,
      laidOut(message + "fragment y=0 alt { operand { } }").fragmentAreas.get(0).box.y, DELTA);
  }

  /** The height of an operand is honored if it is larger than its content needs, else the content decides. */
  @Test
  void operandHeight() throws Exception {
    String content = "message 11111111 -> 22222222 \"one\"";
    double needed = laidOut("fragment alt { operand { " + content + " } }").fragmentAreas.get(0).operands.get(0).box.height;

    assertEquals(needed + 100, laidOut("fragment alt { operand height=" + (int) (needed + 100) + " { " + content + " } }")
        .fragmentAreas.get(0).operands.get(0).box.height, DELTA);
    assertEquals(needed, laidOut("fragment alt { operand height=1 { " + content + " } }")
        .fragmentAreas.get(0).operands.get(0).box.height, DELTA);
  }

  /** What follows a fragment is below its box, and the lifelines go on below it. */
  @Test
  void followersAndLifelinesBelowTheBox() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand { message 11111111 -> 22222222 \"one\" } }\n"
        + "message 22222222 -> 33333333 \"after\"");

    Rectangle2D.Double box = layout.fragmentAreas.get(0).box;
    assertTrue(layout.messageAreas.get(1).arrowY > box.getMaxY());
    assertTrue(layout.lifelineAreas.get(0).lineBottom > box.getMaxY());
    assertTrue(layout.scene.height >= box.getMaxY());
  }

  /** A fragment at the end of the diagram still has its lifeline lines below it. */
  @Test
  void lifelinesEndBelowLastFragment() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand { } }");

    assertTrue(layout.lifelineAreas.get(1).lineBottom > layout.fragmentAreas.get(0).box.getMaxY());
  }

  /** A note without a place stands in the column right of the box. */
  @Test
  void noteDoesNotOverlapBox() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt covers 11111111 33333333 { operand { } }\nnote \"free\"");

    assertFalse(layout.noteAreas.get(0).frame.intersects(layout.fragmentAreas.get(0).box));
  }

  /** An added fragment gets the thick frame of its change set completely outside of the box. */
  @Test
  void addedFragmentHasFrame() throws Exception {
    long plain = frames(laidOut("fragment alt { operand { } }"));
    SequenceDiagramLayout marked = laidOut("fragment change(added, yellow) alt { operand { } }");

    assertEquals(plain + 1, frames(marked));
    Rectangle2D.Double box = marked.fragmentAreas.get(0).box;
    SceneRectangle frame = marked.scene.elements.stream().filter(SceneRectangle.class::isInstance)
        .map(SceneRectangle.class::cast).filter(rectangle -> rectangle.strokeWidth == DiagramStyle.FRAME_REACH)
        .findFirst().orElseThrow();
    assertEquals(box.x - DiagramStyle.FRAME_REACH / 2, frame.x, DELTA);
    assertEquals(box.width + DiagramStyle.FRAME_REACH, frame.width, DELTA);
  }

  /** An added operand is filled with the pale color of its change set, below the bars, and has no frame. */
  @Test
  void markedOperandIsFilledBelowTheBars() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand change(added, yellow) {\n"
        + "message (aaaaaaa1) 11111111 -> 22222222 \"call\"\nreturn (aaaaaaa2) 22222222 -> 11111111 \"back\" } }\n"
        + "activation 22222222 from aaaaaaa1 to aaaaaaa2");

    Rectangle2D.Double operandBox = layout.fragmentAreas.get(0).operands.get(0).box;
    List<AbstractSceneElement> elements = layout.scene.elements;
    int fillIndex = indexOfRectangle(elements, operandBox);
    SceneRectangle fill = (SceneRectangle) elements.get(fillIndex);
    assertNotNull(fill.fill);
    assertNull(fill.stroke);
    assertTrue(fillIndex < indexOfRectangle(elements, layout.activationAreas.get(0).bar));
    assertEquals(0, frames(layout));
  }

  /** The guard of an added operand is highlighted like the text of a new step, on top of the pale operand. */
  @Test
  void markedOperandGuardIsHighlighted() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand change(added, yellow) \"g\" { } }");

    OperandArea operand = layout.fragmentAreas.get(0).operands.get(0);
    assertTrue(layout.scene.elements.stream().filter(SceneRectangle.class::isInstance).map(SceneRectangle.class::cast)
        .anyMatch(rectangle -> rectangle.fill != null && rectangle.width < operand.box.width
            && new Rectangle2D.Double(rectangle.x, rectangle.y, rectangle.width, rectangle.height)
                .intersects(operand.guardArea)));
  }

  /** A removed fragment has a glass over its whole box, above the bars and arrows and the fragments inside. */
  @Test
  void removedFragmentHasGlass() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment change(removed, yellow) alt { operand {\n"
        + "message (aaaaaaa1) 11111111 -> 22222222 \"call\"\nreturn (aaaaaaa2) 22222222 -> 11111111 \"back\"\n"
        + "fragment opt { operand { } } } }\n"
        + "activation 22222222 from aaaaaaa1 to aaaaaaa2");

    List<AbstractSceneElement> elements = layout.scene.elements;
    List<SceneRectangle> glasses = glassesOf(layout);
    assertEquals(1, glasses.size());
    Rectangle2D.Double box = layout.fragmentAreas.get(0).box;
    assertEquals(box.height, glasses.get(0).height, DELTA);
    int glassIndex = elements.indexOf(glasses.get(0));
    assertTrue(glassIndex > indexOfRectangle(elements, layout.activationAreas.get(0).bar));
    assertTrue(glassIndex > indexOfRectangle(elements, layout.fragmentAreas.get(1).box));
  }

  /** A removed operand has the glass over itself only. */
  @Test
  void removedOperandHasGlassOverItself() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt {\n"
        + "operand { message (aaaaaaa1) 11111111 -> 22222222 \"stays\" }\n"
        + "operand change(removed, yellow) { message (aaaaaaa2) 11111111 -> 22222222 \"goes\" } }");

    List<SceneRectangle> glasses = glassesOf(layout);
    assertEquals(1, glasses.size());
    Rectangle2D.Double operandBox = layout.fragmentAreas.get(0).operands.get(1).box;
    assertEquals(operandBox.y, glasses.get(0).y, DELTA);
    assertEquals(operandBox.height, glasses.get(0).height, DELTA);
  }

  private static List<SceneRectangle> glassesOf(SequenceDiagramLayout layout) {
    return layout.scene.elements.stream().filter(SceneRectangle.class::isInstance).map(SceneRectangle.class::cast)
        .filter(rectangle -> SequenceDiagramStyle.REMOVED_GLASS.equals(rectangle.fill)).toList();
  }

  private static long frames(SequenceDiagramLayout layout) {
    return layout.scene.elements.stream().filter(SceneRectangle.class::isInstance).map(SceneRectangle.class::cast)
        .filter(rectangle -> rectangle.strokeWidth == DiagramStyle.FRAME_STROKE_WIDTH
            || rectangle.strokeWidth == DiagramStyle.FRAME_REACH).count();
  }

  /** A removed fragment is veiled and its texts are struck through. */
  @Test
  void removedFragmentIsVeiled() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment change(removed, yellow) alt { operand \"g\" { } }");

    List<AbstractSceneElement> elements = layout.scene.elements;
    assertTrue(elements.stream().filter(SceneRectangle.class::isInstance).map(SceneRectangle.class::cast)
        .anyMatch(rectangle -> DiagramStyle.VEILED_STROKE.equals(rectangle.stroke)));
    assertTrue(texts(layout).stream().anyMatch(each -> each.text.equals("[g]")
        && DiagramStyle.VEILED_TEXT.equals(each.fill)));
  }

  /** The box is drawn after the bars and the arrows, so that nothing covers its lines. */
  @Test
  void boxIsDrawnOnTop() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand {\n"
        + "message (aaaaaaa1) 11111111 -> 22222222 \"call\"\nreturn (aaaaaaa2) 22222222 -> 11111111 \"back\" } }\n"
        + "activation 22222222 from aaaaaaa1 to aaaaaaa2");

    Rectangle2D.Double box = layout.fragmentAreas.get(0).box;
    Rectangle2D.Double bar = layout.activationAreas.get(0).bar;
    List<AbstractSceneElement> elements = layout.scene.elements;
    int boxIndex = indexOfRectangle(elements, box);
    assertTrue(boxIndex > indexOfRectangle(elements, bar));
    assertTrue(boxIndex > elements.indexOf(texts(layout).stream().filter(each -> each.text.equals("call")).findFirst()
        .orElseThrow()));
  }

  private static final String SPANNING = "fragment alt covers 11111111 33333333";

  /** A larger left distance puts the left side exactly that far left of the middle of the leftmost lifeline. */
  @Test
  void leftSideFurtherOut() throws Exception {
    SequenceDiagramLayout plain = laidOut(SPANNING + " { operand { message 11111111 -> 22222222 } }");
    SequenceDiagramLayout pushed = laidOut(SPANNING + " left=100 { operand { message 11111111 -> 22222222 } }");

    assertTrue(plain.fragmentAreas.get(0).box.x > centerOf(plain, 0) - 100);
    assertEquals(centerOf(pushed, 0) - 100, pushed.fragmentAreas.get(0).box.x, DELTA);
    assertEquals(plain.fragmentAreas.get(0).box.getMaxX(), pushed.fragmentAreas.get(0).box.getMaxX(), DELTA);
  }

  /** A larger right distance puts the right side exactly that far right of the middle of the rightmost lifeline. */
  @Test
  void rightSideFurtherOut() throws Exception {
    SequenceDiagramLayout plain = laidOut(SPANNING + " { operand { message 11111111 -> 22222222 } }");
    SequenceDiagramLayout pushed = laidOut(SPANNING + " right=100 { operand { message 11111111 -> 22222222 } }");

    assertTrue(plain.fragmentAreas.get(0).box.getMaxX() < centerOf(plain, 2) + 100);
    assertEquals(centerOf(pushed, 2) + 100, pushed.fragmentAreas.get(0).box.getMaxX(), DELTA);
    assertEquals(plain.fragmentAreas.get(0).box.x, pushed.fragmentAreas.get(0).box.x, DELTA);
  }

  /** A distance which is smaller than what the box needs anyway changes nothing. */
  @Test
  void smallDistanceChangesNothing() throws Exception {
    SequenceDiagramLayout plain = laidOut(SPANNING + " { operand { message 11111111 -> 33333333 } }");
    SequenceDiagramLayout small = laidOut(SPANNING + " left=1 right=1 { operand { message 11111111 -> 33333333 } }");

    assertEquals(plain.fragmentAreas.get(0).box, small.fragmentAreas.get(0).box);
  }

  /** A side stops an inset before the next lifeline which the fragment doesn't cover. */
  @Test
  void sidesStopAtTheNeighbors() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt covers 22222222 left=5000 right=5000 { operand { } }");

    Rectangle2D.Double box = layout.fragmentAreas.get(0).box;
    assertEquals(centerOf(layout, 0) + SequenceDiagramStyle.FRAGMENT_INSET, box.x, DELTA);
    assertEquals(centerOf(layout, 2) - SequenceDiagramStyle.FRAGMENT_INSET, box.getMaxX(), DELTA);
  }

  /** A side never stands inside of the events, also when the neighbor is closer than they are. */
  @Test
  void sidesNeverCutTheContent() throws Exception {
    SequenceDiagramLayout plain = laidOut("fragment alt covers 22222222 { operand { message 22222222 -> 22222222 \"loop\" } }");
    SequenceDiagramLayout pushed = laidOut(
        "fragment alt covers 22222222 left=0 right=0 { operand { message 22222222 -> 22222222 \"loop\" } }");

    assertEquals(plain.fragmentAreas.get(0).box, pushed.fragmentAreas.get(0).box);
  }

  /** The distances are relative to the lifelines, so the box follows them when they move. */
  @Test
  void sidesFollowTheLifelines() throws Exception {
    SequenceDiagramLayout near = spanningTwo(300);
    SequenceDiagramLayout far = spanningTwo(400);

    assertEquals(near.fragmentAreas.get(0).box.x, far.fragmentAreas.get(0).box.x, DELTA);
    assertEquals(near.fragmentAreas.get(0).box.getMaxX() + 100, far.fragmentAreas.get(0).box.getMaxX(), DELTA);
  }

  private SequenceDiagramLayout spanningTwo(int secondX) throws SequenceDiagramParseException {
    return layouter.laidOut(parser.parse("sequencediagram { lifeline A (11111111) at(40)\n"
        + "lifeline B (22222222) at(" + secondX + ")\n"
        + "fragment alt covers 11111111 22222222 left=50 right=50 { operand { } } }"));
  }

  /** Pushed far enough left, the box leaves the pentagon beside the leftmost lifeline instead of on it. */
  @Test
  void pentagonBesideTheLifeline() throws Exception {
    SequenceDiagramLayout plain = laidOut(SPANNING + " { operand { message 11111111 -> 22222222 } }");
    assertTrue(plain.fragmentAreas.get(0).pentagon.getMaxX() > centerOf(plain, 0));
    int reach = (int) Math.ceil(plain.fragmentAreas.get(0).pentagon.width + SequenceDiagramStyle.FRAGMENT_INSET);

    SequenceDiagramLayout pushed = laidOut(SPANNING + " left=" + reach + " { operand { message 11111111 -> 22222222 } }");

    assertTrue(pushed.fragmentAreas.get(0).pentagon.getMaxX() < centerOf(pushed, 0));
  }

  /** The outer box still encloses an inner one which was pushed out, with the inset. */
  @Test
  void outerBoxFollowsPushedInnerBox() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment alt { operand { fragment opt covers 11111111 33333333"
        + " left=80 right=80 { operand { message 11111111 -> 22222222 } } } }");

    Rectangle2D.Double outer = layout.fragmentAreas.get(0).box;
    Rectangle2D.Double inner = layout.fragmentAreas.get(1).box;
    assertEquals(centerOf(layout, 0) - 80, inner.x, DELTA);
    assertTrue(inner.x - outer.x >= SequenceDiagramStyle.FRAGMENT_INSET - DELTA);
    assertTrue(outer.getMaxX() - inner.getMaxX() >= SequenceDiagramStyle.FRAGMENT_INSET - DELTA);
  }

  /** Fragments which share no lifeline may stand at the same height: the one after in the source stays where its y puts it
   * beside the box before, and its operands end below their own rows, not below the lower rows of the box beside. */
  @Test
  void fragmentsWithoutCommonLifelineStandSideBySide() throws Exception {
    SequenceDiagramLayout layout = laidOut("fragment (f0000001) y=100 group covers 33333333 {\n"
        + "  operand (00000001) height=300 {\n  }\n}\n"
        + "fragment (f0000002) y=120 alt covers 11111111 22222222 {\n"
        + "  operand (00000002) \"x\" {\n    message (aaaaaaa1) y=150 11111111 -> 22222222 \"one\"\n  }\n"
        + "  operand (00000003) \"y\" {\n    message (aaaaaaa2) y=260 11111111 -> 22222222 \"two\"\n  }\n}");

    FragmentArea left = layout.fragmentAreas.stream().filter(area -> "f0000002".equals(area.fragment.id)).findFirst()
        .orElseThrow();
    FragmentArea right = layout.fragmentAreas.stream().filter(area -> "f0000001".equals(area.fragment.id)).findFirst()
        .orElseThrow();
    assertEquals(100, right.box.y, DELTA);
    assertEquals(120, left.box.y, DELTA);
    assertTrue(left.operands.get(0).box.getMaxY() < right.box.getMaxY() - 100, "the first operand is not stretched");
    assertEquals(260, layout.messageAreas.get(1).arrowY, DELTA);
  }

  private static int indexOfRectangle(List<AbstractSceneElement> elements, Rectangle2D.Double area) {
    for (int i = 0; i < elements.size(); i++) {
      if (elements.get(i) instanceof SceneRectangle rectangle && rectangle.x == area.x && rectangle.y == area.y
          && rectangle.width == area.width && rectangle.height == area.height) {
        return i;
      }
    }
    throw new AssertionError("no rectangle at " + area);
  }
}
