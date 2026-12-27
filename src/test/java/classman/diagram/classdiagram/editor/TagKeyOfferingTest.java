package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import org.junit.jupiter.api.Test;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A class whose stereotype refers to a configuration of the host with tag keys is offered the keys which it doesn't have
 * yet when a tagged value is added. Any other key can still be typed. */
class TagKeyOfferingTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String WITH_ENTITY =
    "classdiagram {\n  class A (11111111) at(10, 60) <<:Entity>> {TABLENAME=kunde}\n}";
  private static final String WITH_FREE_TEXT = "classdiagram {\n  class A (11111111) at(10, 60) <<Entity>>\n}";
  private static final String BARE = "classdiagram {\n  class A (11111111) at(10, 60)\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();
  private final EditorTexts texts = new EditorTexts(host.locale());
  private DiagramEditing editing;
  private DiagramCanvas canvas;
  private TextEditor textEditor;

  private void open(String source) throws Exception {
    host.stereotypeLooks.put("Entity", new StereotypeLook("Entity", null));
    host.tagKeys.put("Entity", List.of("TABLENAME", "OWNER", "SCHEMA"));
    SwingUtilities.invokeAndWait(() -> {
      try {
        editing = new DiagramEditing(source, host);
      }
      catch (Exception e) {
        throw new IllegalStateException(e);
      }
      canvas = new DiagramCanvas(editing.scene());
      textEditor = new TextEditor(canvas, editing, () -> canvas.setScene(editing.scene()));
    });
    Rectangle2D area = editing.scene().elementAreas.get(0).area;
    editing.selectAt(new Point2D.Double(area.getCenterX(), area.getMaxY() - 2));
  }

  private ClassModel_V001 box() {
    return editing.selectedClass();
  }

  private ClassContextMenu menu() {
    return new ClassContextMenu(editing, box(), textEditor, texts, start -> null, () -> { });
  }

  private JMenuItem taggedValueEntry() {
    for (Component component : menu().getComponents()) {
      if (component instanceof JMenuItem item && item.getText().equals(texts.get("menu.class.add.taggedvalue"))) {
        return item;
      }
    }
    throw new AssertionError("no entry for a tagged value");
  }

  @Test
  void keysWhichTheClassHasNotYetAreOffered() throws Exception {
    open(WITH_ENTITY);

    assertEquals(List.of("OWNER", "SCHEMA"), editing.offeredTagKeys(box()));
  }

  @Test
  void nothingIsOfferedWithoutAConfigurationOfTheHost() throws Exception {
    open(BARE);
    assertTrue(editing.offeredTagKeys(box()).isEmpty());

    open(WITH_FREE_TEXT);
    assertTrue(editing.offeredTagKeys(box()).isEmpty());
  }

  @Test
  void nothingIsOfferedForAConfigurationWhichHasNoKeys() throws Exception {
    open(WITH_ENTITY);
    host.tagKeys.clear();

    assertTrue(editing.offeredTagKeys(box()).isEmpty());
  }

  /** With keys to offer the entry is a menu: the keys, then the way to type any other, without a line between. */
  @Test
  void entryIsAMenuWithTheKeysAndOther() throws Exception {
    open(WITH_ENTITY);

    assertTrue(taggedValueEntry() instanceof JMenu);
    JMenu entry = (JMenu) taggedValueEntry();

    List<String> items = new ArrayList<>();
    for (Component component : entry.getMenuComponents()) {
      items.add(component instanceof JMenuItem item ? item.getText() : "-");
    }
    assertEquals(List.of("OWNER", "SCHEMA", texts.get("menu.other")), items);
  }

  /** Without keys to offer it stays the entry which it was. */
  @Test
  void entryIsPlainWithoutKeys() throws Exception {
    open(BARE);

    assertFalse(taggedValueEntry() instanceof JMenu);
  }

  /** A key which is chosen is typed into the new row with the equals sign, so that only the value is left to type. */
  @Test
  void chosenKeyStartsTheFieldWithKeyAndEquals() throws Exception {
    open(WITH_ENTITY);
    JMenu entry = (JMenu) taggedValueEntry();

    SwingUtilities.invokeAndWait(() -> ((JMenuItem) entry.getMenuComponent(0)).doClick(0));

    assertTrue(textEditor.isEditing());
    JTextComponent field = (JTextComponent) canvas.getComponent(0);
    assertEquals("OWNER=", field.getText());
    assertEquals(field.getText().length(), field.getCaretPosition());
    assertEquals(field.getCaretPosition(), field.getSelectionStart());
    assertEquals(field.getCaretPosition(), field.getSelectionEnd());
  }

  /** The other entry opens the empty field, as the tagged value entry always did. */
  @Test
  void otherEntryStartsTheEmptyField() throws Exception {
    open(WITH_ENTITY);
    JMenu entry = (JMenu) taggedValueEntry();

    SwingUtilities.invokeAndWait(() -> ((JMenuItem) entry.getMenuComponent(entry.getMenuComponentCount() - 1)).doClick(0));

    assertTrue(textEditor.isEditing());
    assertEquals("", ((JTextComponent) canvas.getComponent(0)).getText());
  }
}
