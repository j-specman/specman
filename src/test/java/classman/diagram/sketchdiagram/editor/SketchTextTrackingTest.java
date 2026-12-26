package classman.diagram.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the sketch editor writes when the text of a shape changes while the host tracks changes. */
class SketchTextTrackingTest {
  private static final String SOURCE = """
      sketchdiagram {
          settings { grid=10 }
          box (b1b1b1b1) at(0, 0) size(100, 50) "Old"
          box (b2b2b2b2) at(300, 0) size(100, 50)
          text (d1d1d1d1) at(0, 200) width=100 "Hint"
      }""";

  private RecordingSketchEditorHost host;
  private SketchDiagramEditing editing;

  private void open(String source, String trackedChangeSet) throws Exception {
    host = new RecordingSketchEditorHost(source);
    host.trackedChangeSet = trackedChangeSet;
    editing = new SketchDiagramEditing(source, host, new Random(1));
  }

  private void setText(double x, double y, String text) {
    editing.setText(editing.shapeAt(new Point2D.Double(x, y)), text);
  }

  private String lastSource() {
    return host.history.get(host.reportedCount());
  }

  /** The old text is the backup of the change set. */
  @Test
  void changedTextKeepsBackup() throws Exception {
    open(SOURCE, "yellow");

    setText(10, 10, "New");

    assertTrue(lastSource().contains("\"New\" was(yellow, Old)"), lastSource());
  }

  /** However often the text is changed, the backup is the text from before the change set started. */
  @Test
  void backupStaysWhenChangedAgain() throws Exception {
    open(SOURCE, "yellow");
    setText(10, 10, "New");

    setText(10, 10, "Newer");

    assertTrue(lastSource().contains("\"Newer\" was(yellow, Old)"), lastSource());
  }

  /** The mark goes away when the text is set back to the backup. */
  @Test
  void settingBackRemovesMark() throws Exception {
    open(SOURCE, "yellow");
    setText(10, 10, "New");

    setText(10, 10, "Old");

    assertTrue(lastSource().contains("\"Old\"\n"), lastSource());
    assertFalse(lastSource().contains("was("), lastSource());
  }

  /** A text which a shape did not have before has no backup. */
  @Test
  void firstTextOfEmptyShape() throws Exception {
    open(SOURCE, "yellow");

    setText(310, 10, "Hello");

    assertTrue(lastSource().matches("(?s).*\"Hello\" was\\(yellow\\).*"), lastSource());
  }

  /** Taking the text away leaves the mark with the old text as backup, and the shape without text. */
  @Test
  void removedTextKeepsBackup() throws Exception {
    open(SOURCE, "yellow");

    setText(10, 10, "");

    assertTrue(lastSource().contains("\"\" was(yellow, Old)"), lastSource());
  }

  /** The text of a shape which the change set added is no change: the shape is new as a whole. */
  @Test
  void textOfNewShapeHasNoMark() throws Exception {
    open(SOURCE, "yellow");
    editing.createBox(100, 100);
    editing.setText(editing.shapeAt(new Point2D.Double(110, 110)), "Fresh");

    assertTrue(lastSource().contains("change(added, yellow)"), lastSource());
    assertTrue(lastSource().contains("\"Fresh\"\n"), lastSource());
    assertFalse(lastSource().contains("was("), lastSource());
  }

  /** Without tracking the text is just set. */
  @Test
  void textWithoutTrackingHasNoMark() throws Exception {
    open(SOURCE, null);

    setText(10, 10, "New");

    assertFalse(lastSource().contains("was("), lastSource());
    assertTrue(lastSource().contains("\"New\""), lastSource());
  }

  /** A text field without text is deleted, so with tracking it is marked as removed and keeps its text. */
  @Test
  void emptiedTextFieldIsMarkedRemoved() throws Exception {
    open(SOURCE, "yellow");

    setText(10, 210, "");

    assertTrue(lastSource().contains("text (d1d1d1d1) change(removed, yellow)"), lastSource());
    assertTrue(lastSource().contains("\"Hint\""), lastSource());
    assertEquals(0, lastSource().split("was\\(", -1).length - 1, lastSource());
  }
}
