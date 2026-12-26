package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramRenderer;
import common.input.UiInputConventions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.text.JTextComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class MacSequenceTextEditorTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String DIAGRAM = "sequencediagram {\n  lifeline A (11111111)\n  lifeline B (22222222)\n"
    + "  message 11111111 -> 22222222 \"ping\"\n}";
  private final String originalOsName = System.getProperty("os.name");
  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(DIAGRAM);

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
  void sequenceTextEditorNewlineUsesCmdEnterOnMacAndCtrlEnterOnWindows() throws Exception {
    System.setProperty("os.name", "Mac OS X");
    UiInputConventions.reinitialize();
    JTextComponent macField = openMessageField();
    assertNotNull(macField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.META_DOWN_MASK)));
    assertNotNull(macField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK)));
    assertNull(macField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK)));

    SwingUtilities.invokeAndWait(() -> {
      macField.setText("ping");
      macField.setCaretPosition(4);
      ActionListener newline = macField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.META_DOWN_MASK));
      newline.actionPerformed(new ActionEvent(macField, ActionEvent.ACTION_PERFORMED, ""));
    });
    assertEquals("ping\n", macField.getText());

    System.setProperty("os.name", "Windows 11");
    UiInputConventions.reinitialize();
    JTextComponent winField = openMessageField();
    assertNotNull(winField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK)));
    assertNotNull(winField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK)));
    assertNull(winField.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.META_DOWN_MASK)));
  }

  private JTextComponent openMessageField() throws Exception {
    JTextComponent[] result = new JTextComponent[1];
    SwingUtilities.invokeAndWait(() -> {
      try {
        SequenceDiagramEditing editing = new SequenceDiagramEditing(DIAGRAM, host);
        DiagramCanvas canvas = new DiagramCanvas(editing.scene());
        MessageArea message = new SequenceDiagramRenderer(ChangeColors.NONE, "x")
          .laidOut(new SequenceDiagramParser_V001().parse(DIAGRAM)).messageAreas.get(0);
        new SequenceTextEditor(canvas, editing, () -> { }).start(message, false);
        result[0] = (JTextComponent) canvas.getComponent(0);
      }
      catch (Exception e) {
        throw new IllegalStateException(e);
      }
    });
    return result[0];
  }
}
