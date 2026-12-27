package classman.app;

import org.junit.jupiter.api.Test;

import javax.swing.JFrame;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** The list in which the user keeps the tag keys of a stereotype. */
class TagKeysEditorTest {
  private final TagKeysEditor editor = new TagKeysEditor(List.of("TABLENAME", "OWNER"));

  @Test
  void showsTheKeysInTheirOrder() {
    assertEquals(List.of("TABLENAME", "OWNER"), editor.keys());
  }

  @Test
  void typedKeyIsAddedAtTheEndAndSelected() {
    editor.keyField().setText("  SCHEMA ");
    editor.addTyped();

    assertEquals(List.of("TABLENAME", "OWNER", "SCHEMA"), editor.keys());
    assertEquals("", editor.keyField().getText());
    assertEquals(2, editor.keyList().getSelectedIndex());
  }

  /** A key is a name of the diagram format, not any text: "OWNER    bla" is the case which has to be refused. */
  @Test
  void textWhichIsNoKeyIsRefused() {
    editor.keyField().setText("OWNER    bla");

    assertEquals(AppTexts.tagKeyInvalid("OWNER    bla"), editor.problem());
    editor.addTyped();
    assertEquals(List.of("TABLENAME", "OWNER"), editor.keys());
    assertEquals("OWNER    bla", editor.keyField().getText());
  }

  @Test
  void keyWhichIsInTheListIsRefused() {
    editor.keyField().setText("OWNER");

    assertEquals(AppTexts.tagKeyTaken("OWNER"), editor.problem());
    editor.addTyped();
    assertEquals(2, editor.keys().size());
  }

  @Test
  void keysWithHyphenAndSlashAreFine() {
    editor.keyField().setText("table-name");
    assertNull(editor.problem());
    editor.addTyped();
    editor.keyField().setText("a/b");
    assertNull(editor.problem());
  }

  /** A key which is typed and could be added counts, so it is not lost if the user forgets to add it. */
  @Test
  void typedKeyCountsWithoutAdding() {
    editor.keyField().setText("SCHEMA");

    assertEquals(List.of("TABLENAME", "OWNER", "SCHEMA"), editor.keys());
    editor.keyField().setText("not a key");
    assertEquals(List.of("TABLENAME", "OWNER"), editor.keys());
  }

  @Test
  void selectedKeyIsRemoved() {
    editor.keyList().setSelectedIndex(0);

    editor.removeSelected();

    assertEquals(List.of("OWNER"), editor.keys());
    assertEquals(0, editor.keyList().getSelectedIndex());
  }

  @Test
  void selectedKeyMovesUpAndDown() {
    editor.keyList().setSelectedIndex(1);

    editor.moveSelected(-1);
    assertEquals(List.of("OWNER", "TABLENAME"), editor.keys());
    assertEquals(0, editor.keyList().getSelectedIndex());

    editor.moveSelected(-1);
    assertEquals(List.of("OWNER", "TABLENAME"), editor.keys());

    editor.moveSelected(1);
    assertEquals(List.of("TABLENAME", "OWNER"), editor.keys());
  }


  /** The key which has been added is in view, also if the list has to scroll for it. The layout needs a screen. */
  @Test
  void addedKeyIsScrolledIntoView() {
    assumeFalse(GraphicsEnvironment.isHeadless(), "the list is laid out only when its window exists");
    TagKeysEditor longList = new TagKeysEditor(List.of("A1", "A2", "A3", "A4", "A5", "A6", "A7", "A8"));
    JFrame frame = new JFrame();
    try {
      frame.add(longList);
      frame.pack();

      longList.keyField().setText("LAST");
      longList.addTyped();

      Rectangle cell = longList.keyList().getCellBounds(8, 8);
      assertTrue(longList.keyList().getVisibleRect().contains(cell),
        longList.keyList().getVisibleRect() + " does not show " + cell);
    }
    finally {
      frame.dispose();
    }
  }

  /** A key which is moved stays in view as well. */
  @Test
  void movedKeyIsScrolledIntoView() {
    assumeFalse(GraphicsEnvironment.isHeadless(), "the list is laid out only when its window exists");
    TagKeysEditor longList = new TagKeysEditor(List.of("A1", "A2", "A3", "A4", "A5", "A6", "A7", "A8"));
    JFrame frame = new JFrame();
    try {
      frame.add(longList);
      frame.pack();
      longList.keyList().setSelectedIndex(0);

      for (int i = 0; i < 7; i++) {
        longList.moveSelected(1);
      }

      Rectangle cell = longList.keyList().getCellBounds(7, 7);
      assertTrue(longList.keyList().getVisibleRect().contains(cell),
        longList.keyList().getVisibleRect() + " does not show " + cell);
    }
    finally {
      frame.dispose();
    }
  }
  @Test
  void listenersHearOfChanges() {
    int[] calls = {0};
    editor.whenChanged(() -> calls[0]++);

    editor.keyField().setText("X");
    editor.addTyped();
    editor.removeSelected();

    assertTrue(calls[0] >= 3, "calls: " + calls[0]);
  }
}
