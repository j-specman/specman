package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.ShapeResizeDrag;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tool of the text field: with the tool on, a click on the diagram starts a new text field there, and pulling the
 * mouse open gives it its width. The text is typed into it at once. */
class SketchTextFieldToolTest {
  private static final String EMPTY = "sketchdiagram (a1b2c3d4) {\n\n}";

  private RecordingSketchEditorHost host;
  private SketchDiagramEditing editing;
  private SketchPointerControl control;
  private final List<AbstractShapeModel_V001> started = new ArrayList<>();

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private void open() throws Exception {
    host = new RecordingSketchEditorHost(EMPTY);
    editing = new SketchDiagramEditing(EMPTY, host, new Random(1));
    control = new SketchPointerControl(editing, () -> { }, shape -> { }, link -> { }, started::add, point -> { }, length -> length);
  }

  private String lastSource() {
    return host.history.get(host.reportedCount());
  }

  /** A click gives a text field of the usual width, which is not an operation until it has its text. */
  @Test
  void clickPutsTextFieldOfUsualWidth() throws Exception {
    open();
    editing.toggleTool(SketchTool.TEXT_FIELD);

    editing.press(at(52, 48), 4, 6);
    editing.endDrag();

    AbstractShapeModel_V001 field = editing.pendingTextField();
    assertNotNull(field);
    assertEquals(56, field.x);
    assertEquals(48, field.y);
    assertEquals(160, field.width);
    assertEquals(0, host.reportedCount());
    assertFalse(editing.isToolArmed());
  }

  /** Pulling the mouse open gives the width, on the grid; a pull which stays near the height of the text gives no height,
   * the field is as high as its text. */
  @Test
  void dragPullsOpenWidth() throws Exception {
    open();
    editing.toggleTool(SketchTool.TEXT_FIELD);

    editing.press(at(52, 48), 4, 6);
    editing.dragTo(at(252, 58));
    editing.endDrag();

    AbstractShapeModel_V001 field = editing.pendingTextField();
    assertEquals(200, field.width);
    assertNull(field.height);
  }

  /** Pulling it open to a height which the text doesn't need gives the field that height, as the bottom edge does later. */
  @Test
  void dragPullsOpenHeightToo() throws Exception {
    open();
    editing.toggleTool(SketchTool.TEXT_FIELD);

    editing.press(at(52, 48), 4, 6);
    editing.dragTo(at(252, 120));
    editing.endDrag();

    AbstractShapeModel_V001 field = editing.pendingTextField();
    assertEquals(200, field.width);
    assertEquals(72, field.height);
    editing.completeTextField("Hi");
    assertTrue(lastSource().contains("at(56, 48) size(200, 72) \"Hi\""), lastSource());
  }

  /** It doesn't get narrower than the least width. */
  @Test
  void pulledFieldStopsAtLeastWidth() throws Exception {
    open();
    editing.toggleTool(SketchTool.TEXT_FIELD);

    editing.press(at(100, 100), 4, 6);
    editing.dragTo(at(20, 100));
    editing.endDrag();

    assertEquals(ShapeResizeDrag.minimumWidthOf(editing.pendingTextField()), editing.pendingTextField().width);
    assertTrue(editing.pendingTextField().width < ShapeResizeDrag.MINIMUM_WIDTH);
  }

  /** The text which is typed makes the field an operation, with the width which was pulled open. */
  @Test
  void textMakesItAnOperation() throws Exception {
    open();
    editing.toggleTool(SketchTool.TEXT_FIELD);
    editing.press(at(52, 48), 4, 6);
    editing.dragTo(at(252, 60));
    editing.endDrag();

    editing.completeTextField("Hello");

    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().contains("at(56, 48) width=200 \"Hello\""), lastSource());
  }

  /** A field which was not pulled open gets the width its short text needs instead of the usual width. */
  @Test
  void shortTextShrinksUnpulledField() throws Exception {
    open();
    editing.toggleTool(SketchTool.TEXT_FIELD);
    editing.press(at(52, 48), 4, 6);
    editing.endDrag();

    editing.completeTextField("Hi");

    int width = widthInSource();
    assertTrue(width > 4 && width < 60, "width " + width);
  }

  /** A very short text gives a field narrower than the least width of a box, so it fits into a narrow bar. */
  @Test
  void veryShortTextGivesNarrowField() throws Exception {
    open();
    editing.toggleTool(SketchTool.TEXT_FIELD);
    editing.press(at(52, 48), 4, 6);
    editing.endDrag();

    editing.completeTextField("b1");

    int width = widthInSource();
    assertTrue(width < ShapeResizeDrag.MINIMUM_WIDTH, "width " + width);
  }

  /** The widest line of a text with line breaks decides the width. */
  @Test
  void widestLineDecidesWidth() throws Exception {
    open();
    editing.toggleTool(SketchTool.TEXT_FIELD);
    editing.press(at(52, 48), 4, 6);
    editing.endDrag();

    editing.completeTextField("Hi\nHi there, wide line");

    int width = widthInSource();
    assertTrue(width > 80 && width < 160, "width " + width);
  }

  /** A text which needs the usual width, or more, keeps it: its wrapping doesn't change. */
  @Test
  void longTextKeepsUsualWidth() throws Exception {
    open();
    editing.toggleTool(SketchTool.TEXT_FIELD);
    editing.press(at(52, 48), 4, 6);
    editing.endDrag();

    editing.completeTextField("A text which is much too long for one line of the usual width and wraps");

    assertEquals(160, widthInSource());
  }

  /** A field which the user pulled open keeps the width which was pulled, however short the text is. */
  @Test
  void pulledFieldKeepsItsWidth() throws Exception {
    open();
    editing.toggleTool(SketchTool.TEXT_FIELD);
    editing.press(at(52, 48), 4, 6);
    editing.dragTo(at(252, 58));
    editing.endDrag();

    editing.completeTextField("Hi");

    assertEquals(200, widthInSource());
  }

  /** A field which is dragged from the button is a field of the usual width as well, which shrinks to its text. */
  @Test
  void droppedFieldShrinksToo() throws Exception {
    open();
    editing.newTextField(52, 48);

    editing.completeTextField("Hi");

    assertTrue(widthInSource() < 60, "width " + widthInSource());
  }

  private int widthInSource() {
    java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("width=(\\d+)").matcher(lastSource());
    assertTrue(matcher.find(), lastSource());
    return Integer.parseInt(matcher.group(1));
  }

  /** Without text the field is dropped again, and the diagram stays as it was. */
  @Test
  void emptyTextDropsTheField() throws Exception {
    open();
    editing.toggleTool(SketchTool.TEXT_FIELD);
    editing.press(at(52, 48), 4, 6);
    editing.endDrag();

    editing.completeTextField("");

    assertEquals(0, host.reportedCount());
    assertNull(editing.pendingTextField());
  }

  /** Nothing is shown before the mouse moves, and Esc while pulling it open takes it back. */
  @Test
  void escapeWhilePullingLeavesNothing() throws Exception {
    open();
    editing.toggleTool(SketchTool.TEXT_FIELD);

    editing.press(at(52, 48), 4, 6);
    assertTrue(editing.selectionMarks().frames.isEmpty());
    editing.dragTo(at(252, 60));
    assertFalse(editing.selectionMarks().frames.isEmpty());

    assertTrue(editing.cancelDrag());

    assertNull(editing.pendingTextField());
    assertEquals(0, host.reportedCount());
  }

  /** The release of the mouse starts the typing into the field which was put. */
  @Test
  void releaseStartsTyping() throws Exception {
    open();
    editing.toggleTool(SketchTool.TEXT_FIELD);

    control.pressed(at(52, 48));
    assertTrue(started.isEmpty());
    control.dragged(at(252, 60));
    control.released(at(252, 60));

    assertEquals(1, started.size());
    assertEquals(200, started.get(0).width);
  }

  /** The tool is no placement of a shape, it is its own. */
  @Test
  void textFieldToolIsNoShapePlacement() {
    assertFalse(SketchTool.TEXT_FIELD.isPlacement());
    assertTrue(SketchTool.TEXT_FIELD.isTextField());
  }
}
