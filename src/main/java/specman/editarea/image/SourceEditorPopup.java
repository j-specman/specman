package specman.editarea.image;

import common.input.UiInputConventions;
import org.apache.commons.lang.StringEscapeUtils;
import specman.graphics.Styles;
import specman.i18n.Messages;
import specman.util.NoteEditorPopup;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Insets;
import java.util.function.Consumer;

import static common.input.UiInputConventions.platformKey;
import static common.input.UiInputConventions.refreshKeyStrokes;
import static specman.Specman.editor;
import static specman.i18n.Messages.i18n;

/** The editor for the source of a diagram. Most intermediate states while typing are not sensible diagrams, so the
 * diagram is only updated on F5, and the editor can only be left with source that the diagram's validator accepts.
 * A line below the text names the problem, or the F5 key if there is none. */
public class SourceEditorPopup extends NoteEditorPopup {
  private static final Font SOURCE_FONT = Styles.metaTagFont.deriveFont(Font.PLAIN, 13);
  private static final int COLUMNS = 30;
  private static final int MIN_ROWS = 6;
  private static final int MAX_ROWS = 20;
  /** The editor overlaps the right edge of the diagram a little, so it does not sit exactly on the step's border line.
   * Like the font, the inset is given for 100% zoom. */
  private static final int INSET_OVER_DIAGRAM = 20;
  private static final int PROBLEM_CHECK_DELAY_MS = 600;
  private static final Color HINT_COLOR = Color.GRAY;
  private static final Color SEPARATOR_COLOR = Color.GRAY;

  private final JLabel problemLabel = new JLabel();
  private final JLabel hintLabel = new JLabel();
  private final Timer problemCheckTimer = new Timer(PROBLEM_CHECK_DELAY_MS, e -> updateStatus());
  private final SourceValidator validator;
  private final String hintMessageKey;
  private final Consumer<String> onPreview;

  /** @param hintMessageKey the message shown below the text as long as the source has no problem
   * @param onPreview receives the source when the user presses F5 and the source has no problem */
  public SourceEditorPopup(String source, Consumer<String> onCommit, Runnable onClosed, Consumer<String> onPreview,
                           SourceValidator validator, String hintMessageKey) {
    this(scaledSourceFont(), source, onCommit, onClosed, onPreview, validator, hintMessageKey);
  }

  private SourceEditorPopup(Font font, String source, Consumer<String> onCommit, Runnable onClosed,
                            Consumer<String> onPreview, SourceValidator validator, String hintMessageKey) {
    super(font, source, onCommit, onClosed);
    setTextSize(COLUMNS, MIN_ROWS, MAX_ROWS);
    this.onPreview = onPreview;
    this.validator = validator;
    this.hintMessageKey = hintMessageKey;
    setUpStatusArea(font);
    problemCheckTimer.setRepeats(false);
    for (KeyStroke refreshKey : refreshKeyStrokes()) {
      bindKey(refreshKey, "preview", this::preview);
    }
  }

  /** The font is given for 100% zoom and follows the editor's zoom. It is proportional, because a monospaced font is
   * too wide for the narrow editor. */
  private static Font scaledSourceFont() {
    return SOURCE_FONT.deriveFont((float) editor().scale(SOURCE_FONT.getSize2D()));
  }

  /** Shows the editor at the right edge of the diagram, overlapping it a little, see {@link #INSET_OVER_DIAGRAM}. */
  public void showRightOf(JComponent diagram) {
    showRightOf(diagram, (int) Math.round(editor().scale(INSET_OVER_DIAGRAM)));
  }

  @Override
  protected boolean canCommit() {
    problemCheckTimer.stop();
    return validator.problemOf(text()) == null;
  }

  @Override
  protected void textChanged() {
    problemCheckTimer.restart();
  }

  @Override
  protected void beforeShow() {
    updateStatus();
  }

  private void preview() {
    String problem = validator.problemOf(text());
    showStatus(problem);
    if (problem == null) {
      onPreview.accept(text());
    }
  }

  private void updateStatus() {
    showStatus(validator.problemOf(text()));
  }

  /** Below the text: the problem of the source, if there is one, and always the keys of the editor. */
  private void setUpStatusArea(Font font) {
    JPanel statusArea = new JPanel();
    statusArea.setLayout(new BoxLayout(statusArea, BoxLayout.Y_AXIS));
    statusArea.setBackground(NOTE_BACKGROUND);
    statusArea.setOpaque(true);
    statusArea.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, SEPARATOR_COLOR));
    for (JLabel label : new JLabel[] {problemLabel, hintLabel}) {
      label.setFont(font.deriveFont(Font.PLAIN));
      label.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
      label.setAlignmentX(Component.LEFT_ALIGNMENT);
      statusArea.add(label);
    }
    problemLabel.setForeground(Styles.PROBLEM_COLOR);
    hintLabel.setForeground(HINT_COLOR);
    problemLabel.setVisible(false);
    setBelowText(statusArea);
  }

  private void showStatus(String problem) {
    problemLabel.setVisible(problem != null);
    if (problem != null) {
      problemLabel.setText(wrappedToTextWidth(problemLabel, problem));
    }
    hintLabel.setText(wrappedToTextWidth(hintLabel, i18n(platformKey(hintMessageKey, Messages::hasKey))));
    pack();
  }

  /** A long message wraps within the width of the text instead of making the editor wider. A line break in the
   * message stays one. */
  private String wrappedToTextWidth(JLabel label, String message) {
    Insets insets = label.getInsets();
    int labelTextWidth = textWidth() - insets.left - insets.right;
    return "<html><body style='width:" + labelTextWidth + "px'>"
      + StringEscapeUtils.escapeHtml(message).replace("\n", "<br>") + "</body></html>";
  }
}
