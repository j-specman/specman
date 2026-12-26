package classman.diagram.classdiagram.editor;

import org.junit.jupiter.api.Test;

import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import static common.input.UiInputConventions.menuShortcutMask;
import static common.input.UiInputConventions.redoKeyStrokes;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The editor panel works without a window: its keys, Esc and the title. */
class ClassDiagramEditorPanelTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String TWO = "classdiagram {\n  class Book (04de91aa) at(10, 20)\n"
    + "  class Page (11111111) at(300, 20)\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();

  /** Esc takes the selection away and tells so, and says it had nothing to do when nothing is left. */
  @Test
  void escapeLeavesWhenNothingIsLeft() throws Exception {
    ClassDiagramEditorPanel panel = panelOf(TWO, JComponent.WHEN_IN_FOCUSED_WINDOW);
    press(panel, KeyEvent.VK_A, menuShortcutMask());

    assertTrue(panel.escape());
    assertFalse(panel.escape());
  }

  /** Delete removes what is selected, and is reported to the host like any operation. */
  @Test
  void deleteRemovesSelectedBoxes() throws Exception {
    ClassDiagramEditorPanel panel = panelOf(TWO, JComponent.WHEN_IN_FOCUSED_WINDOW);
    press(panel, KeyEvent.VK_A, menuShortcutMask());

    press(panel, KeyEvent.VK_DELETE, 0);

    assertEquals(1, host.reportedSources.size());
    assertFalse(host.source().contains("Book"));
    assertFalse(host.source().contains("Page"));
  }

  /** An embedded panel reacts to its keys only while the focus is inside it. */
  @Test
  void embeddedKeysNeedFocusInPanel() throws Exception {
    ClassDiagramEditorPanel panel = panelOf(TWO, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);

    assertEquals(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT,
      panel.getConditionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0)));
  }

  /** The title says the editor, with the name of the diagram if it has one. */
  @Test
  void titleNamesTheDiagram() throws Exception {
    String named = "classdiagram \"Library\" {\n  class Book (04de91aa) at(10, 20)\n}";

    assertEquals("Class Diagram", panelOf(TWO, JComponent.WHEN_IN_FOCUSED_WINDOW).title());
    assertEquals("Class Diagram - Library", panelOf(named, JComponent.WHEN_IN_FOCUSED_WINDOW).title());
  }

  /** The panel undoes and redoes with its own keys, as far as the host's history goes, which may reach beyond the
   * editor. */
  @Test
  void undoKeysFollowTheHostHistory() throws Exception {
    String one = "classdiagram {\n  class Book (04de91aa) at(10, 20)\n}";
    GlobalHistoryHost global = new GlobalHistoryHost(one);
    ClassDiagramEditorPanel panel = new ClassDiagramEditorPanel(one, global, JComponent.WHEN_IN_FOCUSED_WINDOW);
    global.changeOutsideOfEditor(TWO);
    panel.reloadFromHost();

    press(panel, KeyEvent.VK_Z, menuShortcutMask());
    assertEquals(one, global.source());
    KeyStroke redo = redoKeyStrokes().get(0);
    press(panel, redo.getKeyCode(), redo.getModifiers());

    assertEquals(TWO, global.source());
  }

  private ClassDiagramEditorPanel panelOf(String source, int keyCondition) throws Exception {
    return new ClassDiagramEditorPanel(source, host, keyCondition);
  }

  private static void press(JComponent panel, int keyCode, int modifiers) {
    panel.getActionForKeyStroke(KeyStroke.getKeyStroke(keyCode, modifiers))
      .actionPerformed(new ActionEvent(panel, ActionEvent.ACTION_PERFORMED, ""));
  }
}
