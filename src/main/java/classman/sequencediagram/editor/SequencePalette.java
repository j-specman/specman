package classman.sequencediagram.editor;

import classman.classdiagram.editor.EditorTexts;
import classman.sequencediagram.model.v001.MessageKind_V001;

import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import java.util.function.Consumer;

/** The vertical tool bar at the left edge of the sequence diagram editor: a button for each kind of message, which is
 * switched on and then used on the diagram. */
class SequencePalette extends JToolBar {
  private final JToggleButton messageButton;
  private final JToggleButton returnButton;

  /** @param toolToggled is run with the kind of message when its button is pressed */
  SequencePalette(EditorTexts texts, Consumer<MessageKind_V001> toolToggled) {
    super(JToolBar.VERTICAL);
    setFloatable(false);
    messageButton = toolButton(texts, "message", MessageKind_V001.MESSAGE, toolToggled);
    returnButton = toolButton(texts, "return", MessageKind_V001.RETURN, toolToggled);
    add(messageButton);
    add(returnButton);
  }

  private JToggleButton toolButton(EditorTexts texts, String name, MessageKind_V001 kind,
                                   Consumer<MessageKind_V001> toolToggled) {
    JToggleButton button = new JToggleButton(texts.get("palette.label." + name));
    button.setToolTipText(texts.get("palette.create." + name));
    button.setFocusable(false);
    button.addActionListener(e -> toolToggled.accept(kind));
    return button;
  }

  /** Shows which tool is armed.
   * @param armed the kind of message which the armed tool draws, null if no tool is armed */
  void showToolArmed(MessageKind_V001 armed) {
    messageButton.setSelected(armed == MessageKind_V001.MESSAGE);
    returnButton.setSelected(armed == MessageKind_V001.RETURN);
  }
}
