package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The text of a free box is typed in place after a double click on its border or its text, and is tracked by change
 * sets like the text of a box in the sketch. */
class ClassBoxTextTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "classdiagram {\n  box (b0000001) at(100, 50) size(400, 300) \"Billing\"\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();
  private final List<BoxModel_V001> edited = new ArrayList<>();

  /** A new text is one operation. */
  @Test
  void newTextIsOneOperation() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.setFreeBoxText(box(editing), "Payment");

    assertEquals("Payment", boxOf(editing).text);
    assertEquals(1, host.reportedSources.size());
  }

  /** The same text changes nothing and reports nothing. */
  @Test
  void sameTextIsNoOperation() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.setFreeBoxText(box(editing), "Billing");

    assertTrue(host.reportedSources.isEmpty());
  }

  /** The empty text takes the text away. */
  @Test
  void emptyTextRemovesText() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.setFreeBoxText(box(editing), "");

    assertNull(boxOf(editing).text);
  }

  /** While changes are tracked, the change set keeps the old text. */
  @Test
  void trackedTextKeepsBackup() throws ClassDiagramParseException {
    host.trackedChangeSet = "yellow";
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.setFreeBoxText(box(editing), "Payment");

    BoxModel_V001 changed = boxOf(editing);
    assertEquals("Payment", changed.text);
    assertNotNull(changed.textChange);
    assertEquals("Billing", changed.textChange.backup);
    assertEquals("yellow", changed.textChange.changeSet);
  }

  /** A box which the change set has added tracks no text change: it is a change as a whole. */
  @Test
  void addedBoxTracksNoTextChange() throws ClassDiagramParseException {
    host.trackedChangeSet = "yellow";
    DiagramEditing editing = new DiagramEditing(SOURCE.replace("(b0000001)", "(b0000001) change(added, yellow)"), host);

    editing.setFreeBoxText(box(editing), "Payment");

    assertNull(boxOf(editing).textChange);
  }

  /** A double click on the border of a box asks to edit its text. */
  @Test
  void doubleClickOnBorderEditsText() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    control(editing).doubleClicked(new Point2D.Double(100, 250));

    assertEquals(1, edited.size());
    assertEquals("Billing", edited.get(0).text);
  }

  /** A double click on a handle is for the handle, and one inside of the box hits no box. */
  @Test
  void doubleClickElsewhereEditsNothing() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    PointerControl control = control(editing);
    control.doubleClicked(new Point2D.Double(100, 250));
    edited.clear();

    control.doubleClicked(new Point2D.Double(500, 200));
    control.doubleClicked(new Point2D.Double(300, 300));

    assertTrue(edited.isEmpty());
  }

  private PointerControl control(DiagramEditing editing) {
    return new PointerControl(editing, () -> { }, text -> { }, edited::add, link -> { }, at -> { }, pixels -> pixels);
  }

  private static BoxModel_V001 box(DiagramEditing editing) throws ClassDiagramParseException {
    return editing.scene().freeBoxes.get(0).shape instanceof BoxModel_V001 box ? box : null;
  }

  private static BoxModel_V001 boxOf(DiagramEditing editing) throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source()).freeBoxes().get(0);
  }
}
