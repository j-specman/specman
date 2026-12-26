package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.DiagramStyle;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.ScenePolyline;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.TextAnchor;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceDiagramLayouterTest {
  private static final String TWO_LIFELINES =
      "lifeline A (11111111)\nlifeline B (22222222)\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());

  private Scene layout(String elements) throws SequenceDiagramParseException {
    return layouter.layout(parser.parse("sequencediagram {\n" + elements + "\n}"));
  }

  private static List<SceneLine> lifelineLines(Scene scene) {
    return scene.elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
        .filter(line -> line.x1 == line.x2).toList();
  }

  private static List<SceneLine> arrowLines(Scene scene) {
    return scene.elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
        .filter(line -> line.y1 == line.y2).toList();
  }

  /** A lifeline with a position stands with the middle of its head there. */
  @Test
  void placedLifeline() throws Exception {
    Scene scene = layout("lifeline A (11111111) at(200)");

    assertEquals(200, lifelineLines(scene).get(0).x1);
  }

  /** Lifelines without position stand side by side, with the gap between the heads. */
  @Test
  void unplacedLifelines() throws Exception {
    Scene scene = layout(TWO_LIFELINES);

    assertEquals(40, lifelineLines(scene).get(0).x1);
    assertEquals(180, lifelineLines(scene).get(1).x1);
  }

  private Rectangle2D headOf(String lifeline) throws SequenceDiagramParseException {
    return layouter.laidOut(parser.parse("sequencediagram {\n" + lifeline + "\n}")).lifelineAreas.get(0).head;
  }

  /** A head with a width of its own has that width, also if it is wider or narrower than the texts would make it. */
  @Test
  void widthOfItsOwn() throws Exception {
    assertEquals(200, headOf("lifeline A at(200) width=200").getWidth());
    assertEquals(40, headOf("lifeline A at(200) width=40").getWidth());
  }

  /** A head isn't made narrower than the widest word of its name (Employee, 8 characters of 10) and the padding. */
  @Test
  void widthNotBelowLongestWord() throws Exception {
    assertEquals(8 * 10 + 2 * SequenceDiagramStyle.HEAD_PADDING_X,
      headOf("lifeline \"Employee Portal\" width=20").getWidth());
  }

  /** The name is wrapped at spaces where the width doesn't allow it in one line: the head is one line higher. */
  @Test
  void nameWrapped() throws Exception {
    double oneLine = headOf("lifeline \"Employee Portal\"").getHeight();

    assertEquals(oneLine + 20, headOf("lifeline \"Employee Portal\" width=130").getHeight());
  }

  /** The type is never cut off: it makes the head as wide as it needs, also if the width is smaller. The colon and the
   * blank are two characters of 10, the type 16. */
  @Test
  void typeAlwaysComplete() throws Exception {
    String lifeline = "lifeline A width=100 : VeryLongTypeName";
    Scene scene = layout(lifeline);

    assertEquals((2 + 16) * 10 + 2 * SequenceDiagramStyle.HEAD_PADDING_X, headOf(lifeline).getWidth());
    assertEquals(headOf("lifeline A : Person").getHeight(), headOf(lifeline).getHeight());
    assertTrue(scene.elements.stream().filter(SceneText.class::isInstance).map(SceneText.class::cast)
      .anyMatch(text -> text.text.equals("VeryLongTypeName")));
  }

  /** A width which is wider than the type needs is kept. */
  @Test
  void widthWiderThanType() throws Exception {
    assertEquals(300, headOf("lifeline A width=300 : Person").getWidth());
  }

  /** An actor is a figure with the texts below it, and no box: the head is as high as the figure and the texts. */
  @Test
  void actorHead() throws Exception {
    String actor = "actor A (11111111) at(200) : Person";
    Scene scene = layout(actor);

    double expectedHeight = SequenceDiagramStyle.ACTOR_FIGURE_HEIGHT + SequenceDiagramStyle.ACTOR_TEXT_GAP
      + 2 * 20 + DiagramStyle.PADDING_Y;
    assertEquals(expectedHeight, headOf(actor).getHeight());
    assertEquals(headOf("lifeline A at(200) : Person").getWidth(), headOf(actor).getWidth());
    assertTrue(scene.elements.stream().noneMatch(SceneRectangle.class::isInstance));
    assertTrue(scene.elements.stream().anyMatch(ScenePolygon.class::isInstance));
  }

  /** The line of an actor and the arrows of its messages are at the middle of the figure, like with a lifeline. */
  @Test
  void actorMessage() throws Exception {
    Scene scene = layout("actor A (11111111) at(200)\nlifeline B (22222222) at(400)\nmessage 11111111 -> 22222222");

    assertEquals(200, lifelineLines(scene).get(0).x1);
    assertEquals(200, arrowLines(scene).get(0).x1);
  }

  /** The width of an actor only wraps the texts, the figure keeps its size. */
  @Test
  void actorWidthWrapsName() throws Exception {
    double oneLine = headOf("actor \"Employee Portal\" at(200)").getHeight();

    assertEquals(oneLine + 20, headOf("actor \"Employee Portal\" at(200) width=130").getHeight());
  }

  /** The frame of an added actor lies outside the head, so it doesn't reach into the figure: nothing covers its inner
   * half like the box of a lifeline does. It is as thick as the part of the frame of a lifeline which shows. */
  @Test
  void actorFrameOutside() throws Exception {
    String actor = "actor A (11111111) change(added, yellow) at(200) : Person";
    Scene scene = layout(actor);
    Rectangle2D head = headOf(actor);

    SceneRectangle frame = scene.elements.stream().filter(SceneRectangle.class::isInstance)
      .map(SceneRectangle.class::cast).findFirst().orElseThrow();
    assertEquals(DiagramStyle.FRAME_REACH, frame.strokeWidth);
    assertEquals(head.getMinX(), frame.x + frame.strokeWidth / 2, 0.001);
    assertEquals(head.getMinY(), frame.y + frame.strokeWidth / 2, 0.001);
    assertEquals(head.getMaxX(), frame.x + frame.width - frame.strokeWidth / 2, 0.001);
    assertEquals(head.getMaxY(), frame.y + frame.height - frame.strokeWidth / 2, 0.001);
  }

  /** The arrow of a message leads from the middle of one lifeline to the middle of the other, with the head at the end. */
  @Test
  void messageArrow() throws Exception {
    Scene scene = layout(TWO_LIFELINES + "message 11111111 -> 22222222 \"go\"");

    SceneLine line = arrowLines(scene).get(0);
    assertEquals(40, line.x1);
    assertEquals(180, line.x2);
    ScenePolygon head = scene.elements.stream().filter(ScenePolygon.class::isInstance)
        .map(ScenePolygon.class::cast).filter(polygon -> polygon.fill != null && polygon.fill.equals(polygon.stroke))
        .findFirst().orElseThrow();
    assertEquals(180, head.xs[0]);
  }

  /** A synchronous message ends in a filled arrowhead, an asynchronous message and a return in an open one. */
  @Test
  void arrowheadsOfTheKinds() throws Exception {
    String messages = TWO_LIFELINES + "message 11111111 -> 22222222\nasync 11111111 -> 22222222\n"
        + "return 22222222 -> 11111111";
    Scene scene = layout(messages);

    List<ScenePolygon> filled = scene.elements.stream().filter(ScenePolygon.class::isInstance)
        .map(ScenePolygon.class::cast).filter(polygon -> polygon.fill != null && polygon.fill.equals(polygon.stroke))
        .toList();
    List<ScenePolyline> open = scene.elements.stream().filter(ScenePolyline.class::isInstance)
        .map(ScenePolyline.class::cast).toList();
    assertEquals(1, filled.size());
    assertEquals(2, open.size());
    assertEquals(180, filled.get(0).xs[0]);
    assertEquals(180, open.get(0).xs[1]);
    assertEquals(40, open.get(1).xs[1]);
  }

  /** The messages stand below each other in source order, and a return is dashed. */
  @Test
  void messagesInOrder() throws Exception {
    Scene scene = layout(TWO_LIFELINES + "message 11111111 -> 22222222\nreturn 22222222 -> 11111111");

    List<SceneLine> arrows = arrowLines(scene);
    assertTrue(arrows.get(0).y1 < arrows.get(1).y1);
    assertEquals(false, arrows.get(0).dashed);
    assertEquals(true, arrows.get(1).dashed);
  }

  /** A lost message ends in a dot right of its lifeline, a gap of half the lifeline gap away; the arrow stops at the dot. */
  @Test
  void lostMessage() throws Exception {
    Scene scene = layout(TWO_LIFELINES + "message 11111111 -> lost");

    SceneLine arrow = arrowLines(scene).get(0);
    double dotX = 40 + SequenceDiagramStyle.OPEN_END_DISTANCE;
    assertEquals(40, arrow.x1);
    assertEquals(dotX - SequenceDiagramStyle.OPEN_END_RADIUS, arrow.x2);
    ScenePolygon dot = dots(scene).get(0);
    assertEquals(dotX, (dot.xs[0] + dot.xs[8]) / 2, 0.001);
  }

  /** A found message starts in a dot, the arrow points to the lifeline and ends there; the dot has the place it says. */
  @Test
  void foundMessageWithPlace() throws Exception {
    Scene scene = layout(TWO_LIFELINES + "async found at(100) -> 22222222");

    SceneLine arrow = arrowLines(scene).get(0);
    assertEquals(100 + SequenceDiagramStyle.OPEN_END_RADIUS, arrow.x1);
    assertEquals(180, arrow.x2);
    ScenePolygon dot = dots(scene).get(0);
    assertEquals(100, (dot.xs[0] + dot.xs[8]) / 2, 0.001);
  }

  /** A message between two lifelines has no dot. */
  @Test
  void noDotWithoutOpenEnd() throws Exception {
    assertEquals(0, dots(layout(TWO_LIFELINES + "message 11111111 -> 22222222")).size());
  }

  /** The filled polygons which are no arrowhead: three corners make an arrowhead, the dot has more. */
  private static List<ScenePolygon> dots(Scene scene) {
    return scene.elements.stream().filter(ScenePolygon.class::isInstance).map(ScenePolygon.class::cast)
        .filter(polygon -> polygon.fill != null && polygon.fill.equals(polygon.stroke) && polygon.xs.length > 3)
        .toList();
  }

  private static SceneText textOf(Scene scene, String text) {
    return scene.elements.stream().filter(SceneText.class::isInstance).map(SceneText.class::cast)
        .filter(candidate -> candidate.text.equals(text)).findFirst().orElseThrow();
  }

  /** A text of several lines is flush left: the lines start at the same x, and the block stands with its middle where the
   * single line would be centered. A text of one line stays centered. */
  @Test
  void textOfSeveralLinesIsFlushLeft() throws Exception {
    Scene scene = layout(TWO_LIFELINES + "message 11111111 -> 22222222 \"short\\na much longer line\"");
    SceneText first = textOf(scene, "short");
    SceneText second = textOf(scene, "a much longer line");
    SceneText single = textOf(layout(TWO_LIFELINES + "message 11111111 -> 22222222 \"go\""), "go");

    assertEquals(TextAnchor.START, first.anchor);
    assertEquals(TextAnchor.START, second.anchor);
    assertEquals(first.x, second.x, 0.001);
    assertEquals(40 + 140 / 2.0, second.x + second.width / 2, 0.001);
    assertEquals(TextAnchor.MIDDLE, single.anchor);
  }

  /** The block of a text with a place of its own is flush left around that place too. */
  @Test
  void movedTextOfSeveralLinesIsFlushLeft() throws Exception {
    Scene scene = layout(TWO_LIFELINES + "message 11111111 -> 22222222 \"short\\na much longer line\" at(25%, 20)");
    SceneText first = textOf(scene, "short");
    SceneText second = textOf(scene, "a much longer line");

    assertEquals(first.x, second.x, 0.001);
    assertEquals(40 + 0.25 * 140, second.x + second.width / 2, 0.001);
  }

  /** A text with a place stands at that percent of the arrow, the distance from it to the left, seen from the start of
   * the arrow: above it for an arrow which points to the right. */
  @Test
  void textPlace() throws Exception {
    SceneText onLine = textOf(layout(TWO_LIFELINES + "message 11111111 -> 22222222 \"go\" at(25%, 0)"), "go");
    SceneText above = textOf(layout(TWO_LIFELINES + "message 11111111 -> 22222222 \"go\" at(25%, 20)"), "go");
    SceneText returned = textOf(layout(TWO_LIFELINES + "return 22222222 -> 11111111 \"go\" at(25%, 20)"), "go");

    assertEquals(40 + 0.25 * 140, onLine.x, 0.001);
    assertEquals(20, onLine.y - above.y, 0.001);
    assertEquals(180 - 0.25 * 140, returned.x, 0.001);
    assertEquals(20, returned.y - onLine.y, 0.001);
  }

  /** A moved text doesn't change the row of its message: the arrows are where they were. */
  @Test
  void textPlaceKeepsRows() throws Exception {
    String twoMessages = TWO_LIFELINES + "message 11111111 -> 22222222 \"go\"%s\nreturn 22222222 -> 11111111 \"back\"";
    List<SceneLine> plain = arrowLines(layout(String.format(twoMessages, "")));
    List<SceneLine> moved = arrowLines(layout(String.format(twoMessages, " at(60%, 80)")));

    assertEquals(plain.get(0).y1, moved.get(0).y1);
    assertEquals(plain.get(1).y1, moved.get(1).y1);
  }

  /** A message which refers to an ID that no lifeline has can't be laid out. */
  @Test
  void unknownLifeline() {
    assertThrows(IllegalArgumentException.class,
        () -> layout(TWO_LIFELINES + "message 11111111 -> 33333333"));
  }
}
