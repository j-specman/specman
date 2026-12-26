package classman.diagram.common.editor;

import classman.diagram.common.render.Scene;
import classman.diagram.common.render.TextFont;
import org.junit.jupiter.api.Test;

import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;
import javax.swing.text.StyleConstants;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The text field over a centered text in the diagram is flush left as soon as the text has several lines, if the
 * diagram draws it so. */
class InlineTextFieldTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private DiagramCanvas canvas;

  private JTextPane open(String content, boolean isFlushLeftWhenSeveralLines) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      canvas = new DiagramCanvas(new Scene(List.of(), 0, 0, 400, 300));
      InlineTextSpec spec = new InlineTextSpec(content, new Rectangle2D.Double(100, 100, 80, 20), null, TextFont.DEFAULT,
        false, true, isFlushLeftWhenSeveralLines, false, false, false, 40, "", "", null);
      new InlineTextField(canvas, spec, () -> { }, () -> { }, () -> { });
    });
    return (JTextPane) canvas.getComponent(0);
  }

  private static int alignmentOf(JTextPane pane) {
    return StyleConstants.getAlignment(pane.getStyledDocument().getParagraphElement(0).getAttributes());
  }

  /** A text with one line is centered, as the diagram draws it. */
  @Test
  void oneLineIsCentered() throws Exception {
    JTextPane pane = open("go", true);

    assertEquals(StyleConstants.ALIGN_CENTER, alignmentOf(pane));
  }

  /** A text which starts with several lines is flush left. */
  @Test
  void severalLinesAreFlushLeft() throws Exception {
    JTextPane pane = open("go\nfurther", true);

    assertEquals(StyleConstants.ALIGN_LEFT, alignmentOf(pane));
  }

  /** The line break which is typed turns the centered text flush left at once, so the caret of the new line is at the
   * left and not where the centered line would have started. */
  @Test
  void typedLineBreakTurnsItFlushLeft() throws Exception {
    JTextPane pane = open("go", true);
    int[] alignmentAtOnce = new int[1];
    double[] caretX = new double[1];

    SwingUtilities.invokeAndWait(() -> {
      pane.setCaretPosition(pane.getDocument().getLength());
      pane.replaceSelection("\n");
      alignmentAtOnce[0] = alignmentOf(pane);
    });
    SwingUtilities.invokeAndWait(() -> {
      try {
        caretX[0] = pane.modelToView2D(pane.getCaretPosition()).getX();
      }
      catch (BadLocationException cannotHappen) {
        throw new IllegalStateException(cannotHappen);
      }
    });

    assertEquals(StyleConstants.ALIGN_LEFT, alignmentAtOnce[0]);
    assertEquals(pane.getInsets().left, caretX[0], 2);
  }

  /** Without the wish a centered text stays centered in several lines. */
  @Test
  void otherTextsStayCentered() throws Exception {
    JTextPane pane = open("go\nfurther", false);

    assertEquals(StyleConstants.ALIGN_CENTER, alignmentOf(pane));
  }
}
