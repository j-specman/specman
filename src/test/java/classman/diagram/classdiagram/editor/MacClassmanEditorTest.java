package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.render.SceneTextArea;
import classman.diagram.classdiagram.render.TextKind;
import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.PaletteDragAdapter;
import common.input.UiInputConventions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class MacClassmanEditorTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String DIAGRAM = "classdiagram {\n  class Book (04de91aa) at(10, 20)\n}";
  private final String originalOsName = System.getProperty("os.name");
  private final RecordingEditorHost host = new RecordingEditorHost();

  @AfterEach
  void restoreOsName() {
    if (originalOsName == null) {
      System.clearProperty("os.name");
    } else {
      System.setProperty("os.name", originalOsName);
    }
    UiInputConventions.reinitialize();
  }

  @Test
  void textEditorNewlineUsesCmdEnterOnMacAndCtrlEnterOnWindows() throws Exception {
    System.setProperty("os.name", "Mac OS X");
    UiInputConventions.reinitialize();
    JTextComponent macField = openClassNameField();
    assertNotNull(macField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.META_DOWN_MASK)));
    assertNotNull(macField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK)));
    assertNull(macField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK)));

    SwingUtilities.invokeAndWait(() -> {
      macField.setText("Line1");
      macField.setCaretPosition(5);
      ActionListener newline = macField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.META_DOWN_MASK));
      newline.actionPerformed(new ActionEvent(macField, ActionEvent.ACTION_PERFORMED, ""));
    });
    assertEquals("Line1\n", macField.getText());

    System.setProperty("os.name", "Windows 11");
    UiInputConventions.reinitialize();
    JTextComponent winField = openClassNameField();
    assertNotNull(winField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK)));
    assertNotNull(winField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK)));
    assertNull(winField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.META_DOWN_MASK)));
  }

  @Test
  void paletteDragAdapterIgnoresMacCtrlClickAndRightClick() {
    System.setProperty("os.name", "Mac OS X");
    UiInputConventions.reinitialize();
    AtomicInteger pressedCount = new AtomicInteger();
    JButton button = new JButton("Class");
    PaletteDragAdapter adapter = new PaletteDragAdapter(() -> "Class", () -> null, p -> { }, pressedCount::incrementAndGet);

    adapter.mousePressed(new MouseEvent(button, MouseEvent.MOUSE_PRESSED, 0L,
      MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, 5, 5, 1, false, MouseEvent.BUTTON1));
    adapter.mousePressed(new MouseEvent(button, MouseEvent.MOUSE_PRESSED, 0L,
      MouseEvent.BUTTON3_DOWN_MASK, 5, 5, 1, true, MouseEvent.BUTTON3));
    assertEquals(0, pressedCount.get(), "Ctrl+click and right-click on macOS must not start a palette drag");

    adapter.mousePressed(new MouseEvent(button, MouseEvent.MOUSE_PRESSED, 0L,
      MouseEvent.BUTTON1_DOWN_MASK, 5, 5, 1, false, MouseEvent.BUTTON1));
    assertEquals(1, pressedCount.get());
  }

  private JTextComponent openClassNameField() throws Exception {
    JTextComponent[] result = new JTextComponent[1];
    SwingUtilities.invokeAndWait(() -> {
      try {
        DiagramEditing editing = new DiagramEditing(DIAGRAM, host);
        DiagramCanvas canvas = new DiagramCanvas(editing.scene());
        SceneTextArea className = editing.scene().textAreas.stream()
          .filter(t -> t.kind == TextKind.CLASS_NAME).findFirst().orElseThrow();
        new TextEditor(canvas, editing, () -> { }).start(className);
        result[0] = (JTextComponent) canvas.getComponent(0);
      }
      catch (Exception e) {
        throw new IllegalStateException(e);
      }
    });
    return result[0];
  }
}
