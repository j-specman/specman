package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Dragging a bar sideways onto another lifeline: the bar jumps there while the mouse is over a lifeline where it fits. */
class SequenceBarHangingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String LIFELINES = "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n"
    + "  lifeline C (33333333) at(700)\n  lifeline D (44444444) at(1000)\n";
  private static final String CALL = "sequencediagram {\n" + LIFELINES
    + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"call\"\n"
    + "  return (aaaaaaa2) y=300 22222222 -> 11111111\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n}";
  private static final String CALL_AND_BUSY_C = "sequencediagram {\n" + LIFELINES
    + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"call\"\n"
    + "  message (aaaaaaa3) y=150 44444444 -> 33333333 \"busy\"\n"
    + "  return (aaaaaaa4) y=250 33333333 -> 44444444\n"
    + "  return (aaaaaaa2) y=300 22222222 -> 11111111\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n"
    + "  activation (bbbbbbb2) 33333333 from aaaaaaa3 to aaaaaaa4\n}";
  private static final String SELF_CALL = "sequencediagram {\n" + LIFELINES
    + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"call\"\n"
    + "  message (aaaaaaa3) y=180 22222222 -> 22222222 \"again\"\n"
    + "  return (aaaaaaa2) y=320 22222222 -> 11111111\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n"
    + "  activation (bbbbbbb2) 22222222 from aaaaaaa3 to aaaaaaa3\n}";
  private static final String NO_ID_ON_C = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n  lifeline C at(700)\n"
    + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"call\"\n"
    + "  return (aaaaaaa2) y=300 22222222 -> 11111111\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n}";
  private static final String IN_ALT = "sequencediagram {\n" + LIFELINES
    + "  fragment (fffffff1) alt covers 11111111 22222222 33333333 {\n    operand (0f000001) height=300 \"x\" {\n"
    + "      message (aaaaaaa1) y=100 11111111 -> 22222222 \"call\"\n"
    + "      return (aaaaaaa2) y=200 22222222 -> 11111111\n    }\n  }\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n}";

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editingOf(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    return new SequenceDiagramEditing(source, host);
  }

  private SequenceDiagramLayout layoutOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return host.renderer().laidOut(new SequenceDiagramParser_V001().parse(editing.source()));
  }

  private static ActivationArea barArea(SequenceDiagramLayout layout, String id) {
    return layout.activationAreas.stream().filter(area -> id.equals(area.activation.id)).findFirst().orElseThrow();
  }

  /** Selects the bar and presses the middle of its body. */
  private Point2D press(SequenceDiagramEditing editing, String barId) throws SequenceDiagramParseException {
    ActivationArea area = barArea(layoutOf(editing), barId);
    Point2D pressed = new Point2D.Double(area.bar.getCenterX(), area.bar.getCenterY());
    editing.selectAt(pressed);
    editing.startDrag(pressed, TOLERANCE);
    return pressed;
  }

  private static Point2D overLifeline(SequenceDiagramEditing editing, String lifelineId, double y) {
    LifelineArea area = editing.layout().lifelineAreaWithId(lifelineId);
    return new Point2D.Double(area.centerX(), y);
  }

  private static String lifelineOfBar(SequenceDiagramEditing editing, String barId) {
    return editing.model().activations().stream().filter(bar -> barId.equals(bar.id)).findFirst().orElseThrow()
      .lifelineId;
  }

  /** While the mouse is over the head column of a lifeline where the bar fits, the bar and its arrows stand there; only
   * letting go reports the change, as one operation. */
  @Test
  void barJumpsWhereTheMouseIs() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(CALL);
    Point2D pressed = press(editing, "bbbbbbb1");

    editing.dragTo(overLifeline(editing, "33333333", pressed.getY()));

    assertEquals("33333333", lifelineOfBar(editing, "bbbbbbb1"));
    assertFalse(editing.isDropForbidden());
    assertEquals(0, host.reportedCount());
    editing.endDrag();
    assertEquals(1, host.reportedCount());
    assertTrue(editing.source().contains("11111111 -> 33333333"), editing.source());
    assertTrue(editing.source().contains("y=100"), editing.source());
  }

  /** Going back over the lifeline the bar came from gives the diagram back, and letting go reports nothing. */
  @Test
  void wayBackRestoresTheStart() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(CALL);
    Point2D pressed = press(editing, "bbbbbbb1");

    editing.dragTo(overLifeline(editing, "33333333", pressed.getY()));
    editing.dragTo(overLifeline(editing, "22222222", pressed.getY()));

    assertEquals("22222222", lifelineOfBar(editing, "bbbbbbb1"));
    editing.endDrag();
    assertEquals(0, host.reportedCount());
  }

  /** Beside all lifelines the bar stays where it is. */
  @Test
  void betweenTheLifelinesNothingHappens() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(CALL);
    Point2D pressed = press(editing, "bbbbbbb1");
    LifelineArea b = editing.layout().lifelineAreaWithId("22222222");
    LifelineArea c = editing.layout().lifelineAreaWithId("33333333");

    editing.dragTo(new Point2D.Double((b.head.getMaxX() + c.head.getX()) / 2, pressed.getY()));

    assertEquals("22222222", lifelineOfBar(editing, "bbbbbbb1"));
    assertFalse(editing.isDropForbidden());
  }

  /** A mostly vertical movement is the old move of the bar, also when the mouse wanders a little sideways. */
  @Test
  void mostlyVerticalMovesTheBar() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(CALL);
    SequenceDiagramLayout before = layoutOf(editing);
    Point2D pressed = press(editing, "bbbbbbb1");

    editing.dragTo(new Point2D.Double(pressed.getX() + 3, pressed.getY() + 40));
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    assertEquals(barArea(before, "bbbbbbb1").bar.getY() + 40, barArea(after, "bbbbbbb1").bar.getY(), 1);
    assertEquals("22222222", barArea(after, "bbbbbbb1").activation.lifelineId);
  }

  /** The direction which the mouse took first stays: once the bar is moved up and down, a sideways move hangs nothing. */
  @Test
  void firstDirectionStays() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(CALL);
    Point2D pressed = press(editing, "bbbbbbb1");

    editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + 20));
    editing.dragTo(overLifeline(editing, "33333333", pressed.getY() + 20));

    assertEquals("22222222", lifelineOfBar(editing, "bbbbbbb1"));
  }

  /** Over a lifeline which has a bar in the span the bar doesn't jump, and the user is told. */
  @Test
  void lifelineWithoutRoomRefuses() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(CALL_AND_BUSY_C);
    Point2D pressed = press(editing, "bbbbbbb1");

    editing.dragTo(overLifeline(editing, "33333333", pressed.getY()));

    assertEquals("22222222", lifelineOfBar(editing, "bbbbbbb1"));
    assertTrue(editing.isDropForbidden());
    editing.endDrag();
    assertEquals(0, host.reportedCount());
  }

  /** The bar which the mouse has taken to a lifeline stays there when the mouse goes on to a lifeline where it doesn't
   * fit, or between lifelines; it does not fall back to where it came from. */
  @Test
  void staysAtTheLastLifelineItReached() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(CALL_AND_BUSY_C);
    Point2D pressed = press(editing, "bbbbbbb1");
    editing.dragTo(overLifeline(editing, "44444444", pressed.getY()));
    assertEquals("44444444", lifelineOfBar(editing, "bbbbbbb1"));

    editing.dragTo(overLifeline(editing, "33333333", pressed.getY()));

    assertEquals("44444444", lifelineOfBar(editing, "bbbbbbb1"));
    assertTrue(editing.isDropForbidden());
    LifelineArea c = editing.layout().lifelineAreaWithId("33333333");
    LifelineArea d = editing.layout().lifelineAreaWithId("44444444");
    editing.dragTo(new Point2D.Double((c.head.getMaxX() + d.head.getX()) / 2, pressed.getY()));
    assertEquals("44444444", lifelineOfBar(editing, "bbbbbbb1"));
    assertFalse(editing.isDropForbidden());
    editing.endDrag();
    assertEquals(1, host.reportedCount());
    assertTrue(editing.source().contains("11111111 -> 44444444"), editing.source());
  }

  /** The bar which a self message started stays with its outer bar. */
  @Test
  void barOfSelfMessageStays() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SELF_CALL);
    Point2D pressed = press(editing, "bbbbbbb2");
    assertEquals("bbbbbbb2", editing.selectedActivation().id);

    editing.dragTo(overLifeline(editing, "33333333", pressed.getY()));

    assertEquals("22222222", lifelineOfBar(editing, "bbbbbbb2"));
    assertTrue(editing.isDropForbidden());
  }

  /** The outer bar takes the nested bar of the self message along. */
  @Test
  void outerBarTakesTheSelfMessageAlong() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SELF_CALL);
    ActivationArea outer = barArea(layoutOf(editing), "bbbbbbb1");
    Point2D pressed = new Point2D.Double(outer.bar.getCenterX(), outer.bar.getY() + 8);
    editing.selectAt(pressed);
    editing.startDrag(pressed, TOLERANCE);
    assertEquals("bbbbbbb1", editing.selectedActivation().id);

    editing.dragTo(overLifeline(editing, "33333333", pressed.getY()));
    editing.endDrag();

    assertEquals("33333333", lifelineOfBar(editing, "bbbbbbb1"));
    assertEquals("33333333", lifelineOfBar(editing, "bbbbbbb2"));
  }

  /** A lifeline without an ID gets one for the jump, and loses it again when the bar goes back. */
  @Test
  void lifelineWithoutIdGetsOneOnlyWhileTheBarIsThere() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(NO_ID_ON_C);
    Point2D pressed = press(editing, "bbbbbbb1");
    LifelineArea c = editing.layout().lifelineAreas.get(2);
    assertNull(c.lifeline.id);

    editing.dragTo(new Point2D.Double(c.centerX(), pressed.getY()));
    assertNotNull(c.lifeline.id);
    assertEquals(c.lifeline.id, lifelineOfBar(editing, "bbbbbbb1"));

    editing.dragTo(overLifeline(editing, "22222222", pressed.getY()));
    assertNull(c.lifeline.id);
  }

  /** Inside the lifelines which a fragment covers the bar can be hung. */
  @Test
  void insideTheFragmentItWorks() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(IN_ALT);
    Point2D pressed = press(editing, "bbbbbbb1");

    editing.dragTo(overLifeline(editing, "33333333", pressed.getY()));

    assertEquals("33333333", lifelineOfBar(editing, "bbbbbbb1"));
    assertFalse(editing.isDropForbidden());
  }

  /** A lifeline which the fragment doesn't cover is no target: the messages would leave the box. */
  @Test
  void outOfTheFragmentIsForbidden() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(IN_ALT);
    Point2D pressed = press(editing, "bbbbbbb1");

    editing.dragTo(overLifeline(editing, "44444444", pressed.getY()));

    assertEquals("22222222", lifelineOfBar(editing, "bbbbbbb1"));
    assertTrue(editing.isDropForbidden());
    assertNotEquals("44444444", lifelineOfBar(editing, "bbbbbbb1"));
  }
}
