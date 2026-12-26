package classman.diagram.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Copying parts of a sketch and pasting them, without a window and without the system clipboard. */
class SketchCopyPasteTest {
  private static final double HIT = 4;
  private static final String TWO_BOXES_AND_LINE = """
      sketchdiagram {
          settings { grid=10 }
          box (b0b0b0b1) at(0, 0) size(100, 60)
          box (b0b0b0b2) at(200, 0) size(100, 60)
          line (a0a0a0a1) from b0b0b0b1 to b0b0b0b2
      }""";

  private RecordingSketchEditorHost host;

  private SketchDiagramEditing open(String source) throws Exception {
    host = new RecordingSketchEditorHost(source);
    return new SketchDiagramEditing(source, host, new Random(1));
  }

  private String lastSource() {
    return host.history.get(host.reportedCount());
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private static int count(String text, String part) {
    return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
  }

  /** Nothing selected, nothing to copy: the window then copies the whole diagram. */
  @Test
  void nothingSelectedNoClip() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE);

    assertNull(editing.clipOfSelection());
  }

  /** The clip is a sketch diagram of its own with the selected elements only, and has a picture. */
  @Test
  void clipHoldsSelectionOnly() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE);
    editing.press(at(50, 30), HIT, 6);
    editing.endDrag();

    SketchClip clip = editing.clipOfSelection();

    assertTrue(clip.source.contains("b0b0b0b1"), clip.source);
    assertFalse(clip.source.contains("b0b0b0b2"), clip.source);
    assertNotNull(clip.scene);
  }

  /** A line which leaves the copied part ends free where it ended, so the clip is a valid diagram. */
  @Test
  void lineLeavingTheCopyIsFreed() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE);
    editing.press(at(150, 30), HIT, 6);
    editing.endDrag();
    editing.pressWithCtrl(at(50, 30), HIT);

    SketchClip clip = editing.clipOfSelection();

    assertTrue(clip.source.contains("from b0b0b0b1 to (200, 30)"), clip.source);
  }

  /** A pasted copy gets new IDs, stands one step from its original, is selected and is one operation. */
  @Test
  void pasteMakesCopiesNextToOriginals() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE);
    editing.selectAllElements();
    SketchClip clip = editing.clipOfSelection();

    assertTrue(editing.paste(clip.source));

    assertEquals(1, host.reportedCount());
    assertEquals(2, count(lastSource(), "b0b0b0b1"));
    assertTrue(lastSource().contains("at(20, 20)"), lastSource());
    assertTrue(editing.hasSelection());
  }

  /** The line of the copy is glued to the copies of the boxes, not to the originals. */
  @Test
  void pastedLineIsGluedToCopies() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE);
    editing.selectAllElements();
    editing.paste(editing.clipOfSelection().source);

    assertEquals(1, count(lastSource(), "from b0b0b0b1 to b0b0b0b2"), lastSource());
    assertEquals(2, count(lastSource(), "line ("), lastSource());
  }

  /** The second paste of the same content is moved one step further. */
  @Test
  void secondPasteMovesFurther() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE);
    editing.selectAllElements();
    String source = editing.clipOfSelection().source;

    editing.paste(source);
    editing.paste(source);

    assertTrue(lastSource().contains("at(40, 40)"), lastSource());
  }

  /** Pasted at a point, the copies stand with the corner of their frame on the grid point near it, the line along. */
  @Test
  void pasteAtPointPutsFrameCorner() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE);
    editing.selectAllElements();
    String source = editing.clipOfSelection().source;

    assertTrue(editing.pasteAt(source, at(403, 197)));

    assertTrue(lastSource().contains("at(400, 200)"), lastSource());
    assertTrue(lastSource().contains("at(600, 200)"), lastSource());
  }

  /** What was cut and is pasted again stands where it stood. */
  @Test
  void cutAndPasteKeepsPlace() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE);
    editing.press(at(250, 30), HIT, 6);
    editing.endDrag();
    String source = editing.clipOfSelection().source;
    editing.deleteSelected();

    editing.paste(source);

    assertTrue(lastSource().contains("at(200, 0)"), lastSource());
  }

  /** The source of something else than a sketch is not pasted. */
  @Test
  void foreignSourceIsIgnored() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE);

    assertFalse(editing.paste("classdiagram { }"));
    assertFalse(editing.paste("no diagram at all"));

    assertEquals(0, host.reportedCount());
  }

  /** Pasting into a diagram without elements takes over the grid of the copy. */
  @Test
  void pasteIntoEmptyDiagramBringsGrid() throws Exception {
    SketchDiagramEditing source = open(TWO_BOXES_AND_LINE);
    source.selectAllElements();
    String clip = source.clipOfSelection().source;

    SketchDiagramEditing editing = open("sketchdiagram {\n\n}");
    editing.paste(clip);

    assertTrue(lastSource().contains("grid=10"), lastSource());
    assertTrue(lastSource().contains("at(0, 0)"), lastSource());
  }
}
