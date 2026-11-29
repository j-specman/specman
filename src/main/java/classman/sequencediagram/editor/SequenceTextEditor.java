package classman.sequencediagram.editor;

import classman.classdiagram.editor.DiagramCanvas;
import classman.classdiagram.editor.DocumentChangeAdapter;
import classman.classdiagram.editor.FocusLostAdapter;
import classman.classdiagram.render.DiagramFonts;
import classman.classdiagram.render.TextFont;
import classman.sequencediagram.render.MessageArea;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.LineBorder;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

/** Lets the user type the text of a message into a text field which lies over the text in the diagram, in its font,
 * centered like it. White if changes are not tracked, otherwise in the pale color of the change set. Return or leaving
 * the field gives the message its text, Esc leaves it as it was. Ctrl+Return or Shift+Return make a line break. The
 * field of a message which has just been drawn is open at once: if it is empty when the user finishes it, the message
 * is dropped again. */
class SequenceTextEditor {
  private static final int FIELD_MARGIN = 3;
  private static final int TEXT_MARGIN = 4;
  private static final int BORDER_WIDTH = 1;
  private static final int CARET_WIDTH = 2;
  private static final int MIN_FIELD_WIDTH = 120;
  private static final Color BORDER_COLOR = new Color(0x2D7FF9);

  private final DiagramCanvas canvas;
  private final SequenceDiagramEditing editing;
  private final Runnable showDiagram;
  private JTextArea field;
  private MessageArea edited;
  private boolean isNew;

  /** @param showDiagram shows the diagram as the editing has it now */
  SequenceTextEditor(DiagramCanvas canvas, SequenceDiagramEditing editing, Runnable showDiagram) {
    this.canvas = canvas;
    this.editing = editing;
    this.showDiagram = showDiagram;
  }

  boolean isEditing() { return field != null; }

  /** Starts to edit the text of the message. Nothing happens while another text is being edited.
   * @param isNewMessage true for a message which has just been drawn and is not yet in the history */
  void start(MessageArea message, boolean isNewMessage) {
    if (field != null) {
      return;
    }
    edited = message;
    isNew = isNewMessage;
    field = newField(editing.textOf(message.message));
    canvas.add(field);
    resizeToText();
    canvas.repaint();
    field.requestFocusInWindow();
    field.selectAll();
  }

  private JTextArea newField(String content) {
    JTextArea component = new JTextArea(content);
    float size = (float) (TextFont.DEFAULT.size * canvas.zoom());
    component.setFont(DiagramFonts.plain(TextFont.DEFAULT.family, size));
    component.setBorder(BorderFactory.createCompoundBorder(new LineBorder(BORDER_COLOR, BORDER_WIDTH),
      BorderFactory.createEmptyBorder(1, TEXT_MARGIN, 1, TEXT_MARGIN)));
    Color trackedColor = editing.trackedFieldColor();
    component.setBackground(trackedColor != null ? trackedColor : Color.WHITE);
    component.getDocument().addDocumentListener(
      new DocumentChangeAdapter(() -> SwingUtilities.invokeLater(this::resizeToText)));
    component.addFocusListener(new FocusLostAdapter(() -> {
      if (field == component) {
        commit();
      }
    }));
    component.registerKeyboardAction(e -> commit(), KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0),
      JComponent.WHEN_FOCUSED);
    component.registerKeyboardAction(e -> component.replaceSelection("\n"),
      KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK), JComponent.WHEN_FOCUSED);
    component.registerKeyboardAction(e -> component.replaceSelection("\n"),
      KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK), JComponent.WHEN_FOCUSED);
    component.registerKeyboardAction(e -> cancel(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
      JComponent.WHEN_FOCUSED);
    return component;
  }

  /** The field is as large as its text needs, at least wide enough to type, and stays centered over the place of the
   * text. */
  private void resizeToText() {
    if (field == null) {
      return;
    }
    Rectangle textArea = canvas.toCanvas(edited.textArea);
    int width = Math.max((int) Math.round(MIN_FIELD_WIDTH * canvas.zoom()), widthOfText());
    int height = Math.max(textArea.height + 2 * FIELD_MARGIN, heightOfText());
    Rectangle bounds = new Rectangle(textArea.x + (textArea.width - width) / 2, textArea.y - FIELD_MARGIN, width, height);
    if (!bounds.equals(field.getBounds())) {
      field.setBounds(bounds);
    }
  }

  /** The width which the lines of the text and the borders of the field need. */
  private int widthOfText() {
    FontMetrics metrics = field.getFontMetrics(field.getFont());
    int widest = 0;
    for (String line : field.getText().split("\n", -1)) {
      widest = Math.max(widest, metrics.stringWidth(line));
    }
    Insets borders = field.getInsets();
    return widest + borders.left + borders.right + CARET_WIDTH;
  }

  private int heightOfText() {
    Insets borders = field.getInsets();
    int lines = field.getText().split("\n", -1).length;
    return lines * field.getFontMetrics(field.getFont()).getHeight() + borders.top + borders.bottom;
  }

  /** Gives the message the text. For a message which has just been drawn that completes it, and the empty text drops
   * it. For any other message the empty text removes its text. Tabs which were typed or pasted become spaces. */
  private void commit() {
    if (field == null) {
      return;
    }
    String content = field.getText().replace('\t', ' ').strip();
    MessageArea message = edited;
    boolean wasNew = isNew;
    close();
    if (wasNew) {
      editing.completeMessage(content);
    }
    else {
      editing.setMessageText(message.message, content);
    }
    showDiagram.run();
  }

  /** Leaves the text as it was, and drops a message which has just been drawn. */
  private void cancel() {
    boolean wasNew = isNew;
    close();
    if (wasNew) {
      editing.cancelPendingMessage();
    }
    showDiagram.run();
  }

  private void close() {
    JTextArea closing = field;
    field = null;
    edited = null;
    canvas.remove(closing);
    canvas.repaint();
    canvas.requestFocusInWindow();
  }
}
