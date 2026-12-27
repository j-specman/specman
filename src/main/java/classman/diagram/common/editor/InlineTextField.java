package classman.diagram.common.editor;

import classman.diagram.common.render.DiagramFonts;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JTextArea;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.border.LineBorder;
import javax.swing.text.AbstractDocument;
import javax.swing.text.JTextComponent;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import static common.input.UiInputConventions.menuShortcut;

/** The text field which the user types a text of a diagram into, whatever the form of the diagram: it lies over the
 * text in the diagram, in its font, aligned like it. White if changes are not tracked, otherwise in the pale color of
 * the change set. It is as large as its text needs and grows while the user types. Return, leaving the field and Esc are
 * reported, what they mean is up to the editor. Ctrl+Return or Shift+Return make a line break, unless the text is one
 * line. The field opens at once, with its content selected, and stays until it is removed. */
public final class InlineTextField {
  private static final int FIELD_MARGIN = 3;
  private static final int TEXT_MARGIN = 4;
  private static final int BORDER_WIDTH = 1;
  /** How far the text in a field is from its edge sideways: a field which is to wrap its text at a width has to be this
   * much wider than the width on both sides. */
  public static final int SIDE_INSET = TEXT_MARGIN + BORDER_WIDTH;
  private static final int CARET_WIDTH = 2;
  private static final Color BORDER_COLOR = new Color(0x2D7FF9);
  private static final Color REJECTED_BORDER_COLOR = new Color(0xD32F2F);

  private final DiagramCanvas canvas;
  private final InlineTextSpec spec;
  private final Rectangle textArea;
  private final Rectangle boxArea;
  private final JTextComponent field;
  private boolean rejected;
  private boolean removed;

  /** Puts the field over the text and gives it the focus.
   * @param onReturn is run when the user presses Return
   * @param onFocusLost is run when the field loses the focus while it isn't removed
   * @param onEscape is run when the user presses Esc */
  public InlineTextField(DiagramCanvas canvas, InlineTextSpec spec, Runnable onReturn, Runnable onFocusLost,
                         Runnable onEscape) {
    this.canvas = canvas;
    this.spec = spec;
    this.textArea = canvas.toCanvas(spec.textArea);
    this.boxArea = spec.boxArea == null ? null : canvas.toCanvas(spec.boxArea);
    this.field = newField(onReturn, onFocusLost, onEscape);
    canvas.add(field);
    resizeToText();
    canvas.repaint();
    field.requestFocusInWindow();
    field.selectAll();
  }

/** Puts the caret behind the content, so that what the user types goes on from it instead of replacing it. */  public void caretToEnd() {    field.setCaretPosition(field.getText().length());  }
  /** @return what the user typed, tabs which were typed or pasted are blanks, without blanks at its ends */
  public String content() {
    return field.getText().replace('\t', ' ').strip();
  }

  /** Marks the content as one which the text can't have, with a red border, until the user types again. */
  public void showRejected() {
    rejected = true;
    field.setBorder(border(REJECTED_BORDER_COLOR));
  }

  /** Takes the field away and gives the focus back to the canvas. */
  public void remove() {
    removed = true;
    canvas.remove(field);
    canvas.repaint();
    canvas.requestFocusInWindow();
  }

  private JTextComponent newField(Runnable onReturn, Runnable onFocusLost, Runnable onEscape) {
    JTextComponent component = isWrappedLeft() ? wrappingArea(spec.content) : textPane(spec.content, alignmentOf(spec.content));
    float size = (float) (spec.font.size * canvas.zoom());
    component.setFont(DiagramFonts.of(spec.font.family, spec.bold, spec.font.italic, size));
    component.setBorder(border(BORDER_COLOR));
    showColors(component);
    component.getDocument().addDocumentListener(new DocumentChangeAdapter(() -> {
      showAsAccepted();
      SwingUtilities.invokeLater(this::resizeToText);
    }));
    component.addFocusListener(new FocusLostAdapter(() -> {
      if (!removed) {
        onFocusLost.run();
      }
    }));
    component.registerKeyboardAction(e -> onReturn.run(), KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0),
      JComponent.WHEN_FOCUSED);
    if (spec.singleLine) {
      ((AbstractDocument) component.getDocument()).setDocumentFilter(new SingleLineFilter());
    }
    else {
      if (spec.flushLeftWhenSeveralLines && component instanceof JTextPane) {
        ((AbstractDocument) component.getDocument()).setDocumentFilter(new AfterChangeFilter(this::alignToText));
      }
      component.registerKeyboardAction(e -> component.replaceSelection("\n"),
        menuShortcut(KeyEvent.VK_ENTER), JComponent.WHEN_FOCUSED);
      component.registerKeyboardAction(e -> component.replaceSelection("\n"),
        KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK), JComponent.WHEN_FOCUSED);
    }
    component.registerKeyboardAction(e -> onEscape.run(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
      JComponent.WHEN_FOCUSED);
    return component;
  }

  /** Changes which are tracked make the background the pale color of the change set, with the usual text. Else the field
   * has the colors of the diagram if it has any of its own, and is black on white if it has none. */
  private void showColors(JTextComponent component) {
    if (spec.trackedColor != null) {
      component.setBackground(spec.trackedColor);
      return;
    }
    component.setBackground(spec.fillColor != null ? spec.fillColor : Color.WHITE);
    if (spec.textColor != null) {
      component.setForeground(spec.textColor);
      component.setCaretColor(spec.textColor);
    }
  }

  /** The frame of the field, and inside it the text which the diagram draws around the edited one, if any. */
  private Border border(Color color) {
    Border frame = BorderFactory.createCompoundBorder(new LineBorder(color, BORDER_WIDTH),
      BorderFactory.createEmptyBorder(1, TEXT_MARGIN, 1, TEXT_MARGIN));
    boolean hasBrackets = !spec.prefix.isEmpty() || !spec.suffix.isEmpty();
    return hasBrackets ? BorderFactory.createCompoundBorder(frame, new BracketBorder(spec.prefix, spec.suffix)) : frame;
  }

  private void showAsAccepted() {
    if (rejected && !removed) {
      rejected = false;
      field.setBorder(border(BORDER_COLOR));
    }
  }

  /** A text which is wrapped at the width of its box and starts at the left is typed into a text area which wraps at
   * words. */
  private boolean isWrappedLeft() {
    return spec.wrapped && !spec.centered && !spec.rightAligned;
  }

  private static JTextArea wrappingArea(String content) {
    JTextArea area = new JTextArea(content);
    area.setLineWrap(true);
    area.setWrapStyleWord(true);
    return area;
  }

  /** A text which makes its box wider, or which is wrapped and centered or at the right, is typed into a text pane,
   * because that can align the text like the diagram. */
  private static JTextPane textPane(String content, int paragraphAlignment) {
    JTextPane pane = new JTextPane();
    pane.setText(content);
    StyledDocument document = pane.getStyledDocument();
    SimpleAttributeSet alignment = new SimpleAttributeSet();
    StyleConstants.setAlignment(alignment, paragraphAlignment);
    document.setParagraphAttributes(0, document.getLength() + 1, alignment, false);
    return pane;
  }

  /** @return how the text is aligned in the field: a centered text is centered, unless it has several lines and is to
   * be flush left then, as the diagram draws it */
  private int alignmentOf(String text) {
    if (spec.rightAligned) {
      return StyleConstants.ALIGN_RIGHT;
    }
    boolean isFlushLeft = !spec.centered || spec.flushLeftWhenSeveralLines && text.indexOf('\n') >= 0;
    return isFlushLeft ? StyleConstants.ALIGN_LEFT : StyleConstants.ALIGN_CENTER;
  }

  /** Aligns the text as the diagram will draw it, which can change with every line break which is typed or deleted. It
   * runs right after the change, before the caret is placed again, so that the caret of a new line stands at the left
   * at once. */
  private void alignToText() {
    if (removed || !spec.flushLeftWhenSeveralLines || !(field instanceof JTextPane pane)) {
      return;
    }
    SimpleAttributeSet alignment = new SimpleAttributeSet();
    StyleConstants.setAlignment(alignment, alignmentOf(pane.getText()));
    pane.getStyledDocument().setParagraphAttributes(0, pane.getDocument().getLength() + 1, alignment, false);
  }

  /** The field is as large as its text needs, at least wide enough to type. A text which is wrapped in its box has
   * the width of the box, and grows downwards. A text which makes its box wider is at least as wide as it was, a
   * centered one stays centered, any other starts where it started. The top is where the top of the text is. */
  private void resizeToText() {
    if (removed) {
      return;
    }
    Rectangle bounds = spec.wrapped ? wrappedBounds() : growingBounds();
    if (!bounds.equals(field.getBounds())) {
      field.setBounds(bounds);
    }
  }

  /** The width a field has at least: it grows and shrinks with the zoom, like the font in it. */
  private int minFieldWidth() {
    return (int) Math.round(spec.minFieldWidth * canvas.zoom());
  }

  private Rectangle wrappedBounds() {
    int width = Math.max(boxArea.width, minFieldWidth());
    int height = Math.max(textArea.height + 2 * FIELD_MARGIN, heightAtWidth(width));
    return new Rectangle(boxArea.x, textArea.y - FIELD_MARGIN, width, height);
  }

  /** The height the text needs when it is wrapped at the given width of the field. The field must be higher than its
   * borders while it is asked, otherwise it takes the width of its borders as its width. */
  private int heightAtWidth(int width) {
    field.setSize(width, textArea.height + 2 * FIELD_MARGIN);
    return field.getPreferredSize().height;
  }

  /** The width a text field starts with: at least the width of a text which exists, and at least what its text needs.
   * The field for a text which doesn't exist yet starts as wide as its place, which the user sees as a dashed
   * rectangle around the area of the text, and covers it exactly sideways. It is as high as the field for a text which
   * exists, the dashed rectangle is higher than that. */
  private Rectangle growingBounds() {
    int margin = spec.placeholder ? canvas.placeholderMargin() : 0;
    int minimumWidth = spec.placeholder
      ? textArea.width + 2 * margin
      : Math.max(textArea.width, minFieldWidth());
    int width = Math.max(minimumWidth, widthOfText());
    int height = Math.max(textArea.height + 2 * FIELD_MARGIN, heightAtWidth(width));
    int x = spec.centered
      ? textArea.x + (textArea.width - width) / 2
      : textArea.x - (spec.placeholder ? margin : TEXT_MARGIN + BORDER_WIDTH);
    return new Rectangle(x, textArea.y - FIELD_MARGIN, width, height);
  }

  /** The width which the lines of the text and the borders of the field need. The preferred width of the field is no
   * help: some looks and feels give an empty field a minimum width of their own, which would make a field for a short
   * text wider than the text it replaces. */
  private int widthOfText() {
    FontMetrics metrics = field.getFontMetrics(field.getFont());
    int widest = 0;
    for (String line : field.getText().split("\n", -1)) {
      widest = Math.max(widest, metrics.stringWidth(line));
    }
    Insets borders = field.getInsets();
    return widest + borders.left + borders.right + CARET_WIDTH;
  }
}
