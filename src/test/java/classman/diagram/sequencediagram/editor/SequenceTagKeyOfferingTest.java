package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import org.junit.jupiter.api.Test;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A lifeline whose stereotype refers to a configuration of the host with tag keys is offered the keys which it doesn't
 * have yet when a tagged value is added, as a class is. Any other key can still be typed. */
class SequenceTagKeyOfferingTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String WITH_ENTITY = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100) <<:Entity>> {TABLENAME=kunde}\n  lifeline B (22222222) at(240)\n}";
  private static final String WITH_FREE_TEXT = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100) <<Entity>>\n  lifeline B (22222222) at(240)\n}";
  private static final String BARE = "sequencediagram {\n  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n}";

  private RecordingSequenceEditorHost host;
  private EditorTexts texts;
  private SequenceDiagramEditing editing;
  private DiagramCanvas canvas;
  private SequenceTextEditor textEditor;

  private void open(String source) throws Exception {
    host = new RecordingSequenceEditorHost(source);
    host.stereotypeConfigs = List.of("Entity");
    host.tagKeys.put("Entity", List.of("TABLENAME", "OWNER", "SCHEMA"));
    texts = new EditorTexts(host.locale());
    SwingUtilities.invokeAndWait(() -> {
      try {
        editing = new SequenceDiagramEditing(source, host);
      }
      catch (Exception e) {
        throw new IllegalStateException(e);
      }
      canvas = new DiagramCanvas(editing.scene());
      textEditor = new SequenceTextEditor(canvas, editing, () -> canvas.setScene(editing.scene()));
    });
  }

  private LifelineModel_V001 lifeline() {
    return editing.model().lifelines().get(0);
  }

  private JMenuItem taggedValueEntry() {
    LifelineContextMenu menu = new LifelineContextMenu(editing, lifeline(), textEditor, texts, start -> null,
      lifeline -> { }, () -> { });
    for (Component component : menu.getComponents()) {
      if (component instanceof JMenuItem item && item.getText().equals(texts.get("menu.class.add.taggedvalue"))) {
        return item;
      }
    }
    throw new AssertionError("no entry for a tagged value");
  }

  @Test
  void keysWhichTheLifelineHasNotYetAreOffered() throws Exception {
    open(WITH_ENTITY);

    assertEquals(List.of("OWNER", "SCHEMA"), editing.offeredTagKeys(lifeline()));
  }

  @Test
  void nothingIsOfferedWithoutAConfigurationOfTheHost() throws Exception {
    open(BARE);
    assertTrue(editing.offeredTagKeys(lifeline()).isEmpty());

    open(WITH_FREE_TEXT);
    assertTrue(editing.offeredTagKeys(lifeline()).isEmpty());
  }

  @Test
  void entryIsAMenuWithTheKeysAndOther() throws Exception {
    open(WITH_ENTITY);

    assertTrue(taggedValueEntry() instanceof JMenu);
    List<String> items = new ArrayList<>();
    for (Component component : ((JMenu) taggedValueEntry()).getMenuComponents()) {
      items.add(component instanceof JMenuItem item ? item.getText() : "-");
    }
    assertEquals(List.of("OWNER", "SCHEMA", texts.get("menu.other")), items);
  }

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

    JTextComponent field = (JTextComponent) canvas.getComponent(0);
    assertEquals("OWNER=", field.getText());
    assertEquals(field.getText().length(), field.getCaretPosition());
    assertEquals(field.getCaretPosition(), field.getSelectionStart());
    assertEquals(field.getCaretPosition(), field.getSelectionEnd());
  }

  @Test
  void otherEntryStartsTheEmptyField() throws Exception {
    open(WITH_ENTITY);
    JMenu entry = (JMenu) taggedValueEntry();

    SwingUtilities.invokeAndWait(() -> ((JMenuItem) entry.getMenuComponent(entry.getMenuComponentCount() - 1)).doClick(0));

    assertEquals("", ((JTextComponent) canvas.getComponent(0)).getText());
  }
}
