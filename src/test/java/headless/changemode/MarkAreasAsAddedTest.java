package headless.changemode;

import org.junit.jupiter.api.Test;
import specman.Aenderungsart;
import specman.ChangeSet;
import specman.editarea.AbstractListItemEditArea;
import specman.editarea.EditArea;
import specman.editarea.EditContainer;
import specman.editarea.TableEditArea;
import specman.editarea.TextEditArea;
import specman.editarea.image.AbstractImageEditArea;
import specman.undo.manager.UndoRecording;
import specman.view.EinfacherSchrittView;
import specman.visitor.DiagramVisitor;

import java.awt.image.BufferedImage;

import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pictures, list items and tables can be made additions of a change set after the fact, like texts. What is marked
 * as deleted in them is removed for real beforehand, as added content knows no deletions.
 */
class MarkAreasAsAddedTest extends AbstractChangemodeTest {

  private static final ChangeSet EARLIER = ChangeSet.ALL.get("pink");
  private static final ChangeSet TARGET = ChangeSet.ALL.get("blue");

  @Test
  void testPictureBecomesAdded() {
    AbstractImageEditArea picture = pictureBelow(newStepText());
    enableChangeMode(TARGET);

    inUndo(() -> picture.markAsAddedUDBL(TARGET));

    assertAddedBy(picture, TARGET);
    specman.undo();
    assertTrue(picture.getChangeInfo().isUntracked());
  }

  @Test
  void testDeletedPictureIsRemoved() {
    AbstractImageEditArea picture = pictureBelow(newStepText());
    EditContainer container = picture.getParent();
    enableChangeMode(EARLIER);
    inUndo(() -> picture.setGeloeschtMarkiertStilUDBL(EARLIER));

    inUndo(picture::removeDeletedPartsUDBL);

    assertNull(picture.getParent(), "picture is removed");
    specman.undo();
    assertSame(container, picture.getParent());
  }

  @Test
  void testPictureNotDeletedStaysWhenDeletionsAreRemoved() {
    AbstractImageEditArea picture = pictureBelow(newStepText());
    EditContainer container = picture.getParent();

    inUndo(picture::removeDeletedPartsUDBL);

    assertSame(container, picture.getParent());
  }

  @Test
  void testListItemBecomesAdded() {
    AbstractListItemEditArea item = listItemOf(newStepText());
    enableChangeMode(TARGET);

    inUndo(() -> item.markAsAddedUDBL(TARGET));

    assertAddedBy(item, TARGET);
    specman.undo();
    assertTrue(item.getChangeInfo().isUntracked());
  }

  @Test
  void testDeletedListItemIsRemoved() {
    AbstractListItemEditArea item = listItemOf(newStepText());
    EditContainer container = item.getParent();
    enableChangeMode(EARLIER);
    inUndo(() -> item.setGeloeschtMarkiertStilUDBL(EARLIER));

    inUndo(item::removeDeletedPartsUDBL);

    assertNull(item.getParent(), "list item is removed");
    specman.undo();
    assertSame(container, item.getParent());
  }

  @Test
  void testTableBecomesAdded() {
    TableEditArea table = tableOf(newStepText(), 2, 2);
    enableChangeMode(TARGET);

    inUndo(() -> table.markAsAddedUDBL(TARGET));

    assertAddedBy(table, TARGET);
    specman.undo();
    assertTrue(table.getChangeInfo().isUntracked());
  }

  @Test
  void testDeletedRowIsRemovedAndTheRestStays() {
    TableEditArea table = tableOf(newStepText(), 3, 3);
    enableChangeMode(EARLIER);
    inUndo(() -> table.removeRowOrMarkAsDeletedUDBL(1));
    assertEquals(9, cellsOf(table));

    inUndo(table::removeDeletedPartsUDBL);

    assertEquals(6, cellsOf(table));
    specman.undo();
    assertEquals(9, cellsOf(table));
  }

  @Test
  void testDeletedColumnIsRemovedAndTheRestStays() {
    TableEditArea table = tableOf(newStepText(), 3, 3);
    enableChangeMode(EARLIER);
    inUndo(() -> table.removeColumnOrMarkAsDeletedUDBL(2));
    assertEquals(9, cellsOf(table));

    inUndo(table::removeDeletedPartsUDBL);

    assertEquals(6, cellsOf(table));
    specman.undo();
    assertEquals(9, cellsOf(table));
  }

  @Test
  void testDeletedTableIsRemoved() {
    TableEditArea table = tableOf(newStepText(), 2, 2);
    EditContainer container = table.getParent();
    enableChangeMode(EARLIER);
    inUndo(table::removeTableOrMarkAsDeletedUDBL);

    inUndo(table::removeDeletedPartsUDBL);

    assertNull(table.getParent(), "table is removed");
    specman.undo();
    assertSame(container, table.getParent());
  }

  private static TextEditArea newStepText() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = step.getFirstEditArea().asTextArea();
    text.selectAll();
    text.replaceSelection("text");
    return text;
  }

  private static AbstractImageEditArea pictureBelow(TextEditArea text) {
    text.addImage(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB));
    return text.getParent().getEditAreaAt(1).asImageArea();
  }

  private static AbstractListItemEditArea listItemOf(TextEditArea text) {
    return text.toggleListItemUDBL(true).asListItemArea();
  }

  private static TableEditArea tableOf(TextEditArea text, int columns, int rows) {
    return (TableEditArea) text.addTable(columns, rows);
  }

  private static int cellsOf(TableEditArea table) {
    int[] cells = {0};
    DiagramVisitor.traverse(() -> table.accept(new DiagramVisitor() {
      @Override
      public void visitEditContainer(EditContainer editContainer) {
        cells[0]++;
      }
    }));
    return cells[0];
  }

  private static void assertAddedBy(EditArea<?> area, ChangeSet changeSet) {
    assertEquals(Aenderungsart.Hinzugefuegt, area.getChangeInfo().art());
    assertEquals(changeSet, area.getChangeInfo().changeSet());
  }

  private static void inUndo(Runnable action) {
    try (UndoRecording ur = specman.composeUndo()) {
      action.run();
    }
  }
}
