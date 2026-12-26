package classman.diagram.classdiagram.editor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** With a host which keeps one history for everything, the editor asks it what can be undone, and shows what it holds. */
class GlobalUndoTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String BOOK = "classdiagram {\n  class Book (04de91aa) at(10, 20)\n}";
  private static final String BOOK_AND_PAGE = "classdiagram {\n  class Book (04de91aa) at(10, 20)\n"
    + "  class Page (11111111) at(300, 20)\n}";

  private final GlobalHistoryHost host = new GlobalHistoryHost(BOOK);

  /** The editor hasn't done anything itself, and can still undo what happened outside of it. */
  @Test
  void undoReachesStepsOutsideOfTheEditor() throws Exception {
    DiagramEditing editing = new DiagramEditing(BOOK, host);
    assertFalse(editing.canUndo());
    host.changeOutsideOfEditor(BOOK_AND_PAGE);
    editing.refreshFromHost();
    assertTrue(editing.source().contains("Page"));

    assertTrue(editing.canUndo());
    editing.undo();

    assertFalse(editing.source().contains("Page"));
    assertTrue(editing.canRedo());
    editing.redo();
    assertTrue(editing.source().contains("Page"));
  }

  /** A host which hasn't changed anything which concerns the editor leaves its selection alone. */
  @Test
  void sameSourceKeepsSelection() throws Exception {
    GlobalHistoryHost both = new GlobalHistoryHost(BOOK_AND_PAGE);
    DiagramEditing editing = new DiagramEditing(BOOK_AND_PAGE, both);
    editing.selectAllBoxes();

    editing.refreshFromHost();

    assertTrue(editing.hasSelection());
  }

  /** What the editor reports itself doesn't make it reload, but what comes from outside does. */
  @Test
  void outsideSourceReloads() throws Exception {
    DiagramEditing editing = new DiagramEditing(BOOK, host);
    editing.selectAllBoxes();
    host.changeOutsideOfEditor(BOOK_AND_PAGE);

    editing.refreshFromHost();

    assertEquals(BOOK_AND_PAGE, editing.source());
    assertFalse(editing.hasSelection());
  }
}
