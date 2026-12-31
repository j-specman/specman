package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A text behind the diagram is a box whose fill and line are transparent. It is no operation until it has a text, and a
 * box like that goes away when its text is deleted, because nothing of it could be seen or found any more. */
class ClassFreeTextTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String CLASS = "class Book (04de91aa) at(300, 300)";
  private static final String INVISIBLE = "box (b0000001) at(50, 50) size(200, 60) style(fill=\"#00000000\", linecolor=\"#00000000\") \"Billing\"";
  private static final String VISIBLE = "box (b0000001) at(50, 50) size(200, 60) \"Billing\"";

  private final RecordingEditorHost host = new RecordingEditorHost();

  private DiagramEditing open(String... elements) throws ClassDiagramParseException {
    return new DiagramEditing("classdiagram {\n  " + String.join("\n  ", elements) + "\n}", host);
  }

  private static ClassDiagramModel_V001 parse(DiagramEditing editing) throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source());
  }

  /** The new text is in the picture and selected, but nothing is reported before it has a text. */
  @Test
  void newTextIsNoOperationYet() throws ClassDiagramParseException {
    DiagramEditing editing = open(CLASS);

    BoxModel_V001 box = editing.newFreeText(20, 30);

    assertTrue(host.reportedSources.isEmpty());
    assertEquals(1, editing.scene().freeBoxes.size());
    assertEquals(box, editing.selectedFreeBox());
  }

  /** With its text it is one operation: a box with transparent fill and line, as high as its text. */
  @Test
  void textMakesItAnOperation() throws ClassDiagramParseException {
    DiagramEditing editing = open(CLASS);
    BoxModel_V001 box = editing.newFreeText(20, 30);

    editing.setFreeBoxText(box, "Billing");

    BoxModel_V001 saved = parse(editing).freeBoxes().get(0);
    assertEquals("Billing", saved.text);
    assertEquals(160, saved.width);
    assertNull(saved.height);
    assertEquals("#00000000", saved.style.fill);
    assertEquals("#00000000", saved.style.lineColor);
    assertEquals(1, host.reportedSources.size());
  }

  /** Nothing typed: the text goes away again and nothing was reported. */
  @Test
  void emptyTextGoesAway() throws ClassDiagramParseException {
    DiagramEditing editing = open(CLASS);
    BoxModel_V001 box = editing.newFreeText(20, 30);

    editing.setFreeBoxText(box, "");

    assertTrue(editing.scene().freeBoxes.isEmpty());
    assertTrue(host.reportedSources.isEmpty());
    assertFalse(editing.hasSelection());
  }

  /** Giving up with Esc takes it away, too. */
  @Test
  void cancelledTextGoesAway() throws ClassDiagramParseException {
    DiagramEditing editing = open(CLASS);
    editing.newFreeText(20, 30);

    editing.discardNewPart();

    assertTrue(editing.scene().freeBoxes.isEmpty());
  }

  /** While changes are tracked, the text is marked as added. */
  @Test
  void trackedTextIsAdded() throws ClassDiagramParseException {
    host.trackedChangeSet = "yellow";
    DiagramEditing editing = open(CLASS);

    editing.setFreeBoxText(editing.newFreeText(20, 30), "Billing");

    BoxModel_V001 saved = parse(editing).freeBoxes().get(0);
    assertEquals(ChangeType_V001.ADDED, saved.change.type);
    assertNull(saved.textChange);
  }

  /** Deleting the whole text of a box which has nothing else to see deletes the box. */
  @Test
  void invisibleBoxGoesWithItsText() throws ClassDiagramParseException {
    DiagramEditing editing = open(INVISIBLE, CLASS);
    editing.selectAt(new Point2D.Double(100, 80), 4);

    editing.setFreeBoxText(editing.selectedFreeBox(), "");

    assertTrue(parse(editing).freeBoxes().isEmpty());
    assertEquals(1, host.reportedSources.size());
    assertFalse(editing.hasSelection());
  }

  /** While changes are tracked, a box which an earlier change set made is marked as removed instead. */
  @Test
  void trackedInvisibleBoxIsMarkedRemoved() throws ClassDiagramParseException {
    host.trackedChangeSet = "yellow";
    DiagramEditing editing = open(INVISIBLE, CLASS);
    editing.selectAt(new Point2D.Double(100, 80), 4);

    editing.setFreeBoxText(editing.selectedFreeBox(), "");

    assertEquals(ChangeType_V001.REMOVED, parse(editing).freeBoxes().get(0).change.type);
  }

  /** A box which can be seen stays when its text is deleted. */
  @Test
  void visibleBoxKeepsItself() throws ClassDiagramParseException {
    DiagramEditing editing = open(VISIBLE, CLASS);
    editing.selectAt(new Point2D.Double(50, 80), 4);

    editing.setFreeBoxText(editing.selectedFreeBox(), "");

    BoxModel_V001 saved = parse(editing).freeBoxes().get(0);
    assertNull(saved.text);
  }

  /** A box with a transparent fill and a visible line stays, too. */
  @Test
  void boxWithLineKeepsItself() throws ClassDiagramParseException {
    DiagramEditing editing = open(INVISIBLE.replace(", linecolor=\"#00000000\"", ""), CLASS);
    editing.selectAt(new Point2D.Double(50, 80), 4);

    editing.setFreeBoxText(editing.selectedFreeBox(), "");

    assertEquals(1, parse(editing).freeBoxes().size());
  }
}
