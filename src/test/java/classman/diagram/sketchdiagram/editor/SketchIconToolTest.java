package classman.diagram.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Putting the icon of a configuration of the host onto the diagram with the tool for icons, without a window. */
class SketchIconToolTest {
  private static final double HIT = 4;
  private static final double HANDLE = 6;

  private RecordingSketchEditorHost host;

  private SketchDiagramEditing open() throws Exception {
    host = new RecordingSketchEditorHost("sketchdiagram {\n}");
    return new SketchDiagramEditing("sketchdiagram {\n}", host, new Random(1));
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private String lastSource() {
    return host.history.get(host.reportedCount());
  }

  /** A click on the diagram puts the icon in its usual size, and the tool is put away. */
  @Test
  void clickPutsIconInUsualSize() throws Exception {
    SketchDiagramEditing editing = open();
    editing.armIcon("calendar");

    editing.press(at(96, 96), HIT, HANDLE);
    editing.endDrag();

    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().matches("(?s).*icon \\([0-9a-f]{8}\\) at\\(96, 96\\) size\\(24, 24\\) \"calendar\".*"),
      lastSource());
    assertFalse(editing.isToolArmed());
  }

  /** Pulling the mouse after the press gives the icon the size which is pulled open, a square with Shift. */
  @Test
  void dragPullsIconOpen() throws Exception {
    SketchDiagramEditing editing = open();
    editing.armIcon("calendar");
    editing.press(at(96, 96), HIT, HANDLE);
    editing.dragTo(at(136, 128), false);
    editing.endDrag();
    editing.armIcon("calendar");
    editing.press(at(200, 96), HIT, HANDLE);
    editing.dragTo(at(240, 128), true);
    editing.endDrag();

    assertTrue(lastSource().contains("at(96, 96) size(40, 32) \"calendar\""), lastSource());
    assertTrue(lastSource().contains("at(200, 96) size(40, 40) \"calendar\""), lastSource());
  }

  /** The button for an icon which is on is switched off by a second press, a press for another icon switches that on. */
  @Test
  void pressingTheButtonTwiceSwitchesOff() throws Exception {
    SketchDiagramEditing editing = open();

    editing.toggleIcon("calendar");
    assertEquals("calendar", editing.armedIconName());
    editing.toggleIcon("trash");
    assertEquals("trash", editing.armedIconName());
    editing.toggleIcon("trash");

    assertNull(editing.armedIconName());
    assertFalse(editing.isToolArmed());
  }

  /** An icon has no text and no look of its own: it can't be edited as text, and the style dialog has nothing for it. */
  @Test
  void iconHasNoTextAndNoStyle() throws Exception {
    SketchDiagramEditing editing = open();
    editing.armIcon("calendar");
    editing.press(at(96, 96), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(100, 100), HIT, HANDLE);
    editing.endDrag();

    assertTrue(editing.formattingOfSelection().isEmpty());
    assertNull(editing.shapeAt(at(100, 100)));
  }
}
