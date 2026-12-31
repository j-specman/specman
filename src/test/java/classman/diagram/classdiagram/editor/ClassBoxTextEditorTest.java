package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import org.junit.jupiter.api.Test;

import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The text field of a free box and the text fields of the classes don't open at the same time, and a box which a
 * change set has removed keeps its text. */
class ClassBoxTextEditorTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "classdiagram {\n  box (b0000001) at(100, 50) size(400, 300) \"Billing\"\n"
    + "  class Book (04de91aa) at(600, 50)\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();
  private DiagramEditing editing;
  private DiagramCanvas canvas;
  private TextEditor textEditor;

  private void open(String source) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      try {
        editing = new DiagramEditing(source, host);
      }
      catch (ClassDiagramParseException e) {
        throw new IllegalStateException(e);
      }
      canvas = new DiagramCanvas(editing.scene());
      textEditor = new TextEditor(canvas, editing, () -> { });
    });
  }

  /** The field of the box lies over its text, and typing into it gives the box the text. */
  @Test
  void typingChangesBoxText() throws Exception {
    open(SOURCE);
    SwingUtilities.invokeAndWait(() -> {
      textEditor.startFreeBox(editing.scene().freeBoxes.get(0).shape instanceof BoxModel_V001 box ? box : null);
      JTextComponent field = (JTextComponent) canvas.getComponent(0);
      field.setText("Payment");
      field.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0))
        .actionPerformed(new ActionEvent(field, ActionEvent.ACTION_PERFORMED, ""));
    });

    assertEquals("Payment", new ClassDiagramParser_V001().parse(editing.source()).freeBoxes().get(0).text);
    assertFalse(textEditor.isEditing());
  }

  /** While the text of a box is typed, no second field opens for a class. */
  @Test
  void noSecondFieldWhileTypingIntoBox() throws Exception {
    open(SOURCE);
    SwingUtilities.invokeAndWait(() -> {
      BoxModel_V001 box = (BoxModel_V001) editing.scene().freeBoxes.get(0).shape;
      textEditor.startFreeBox(box);
      assertTrue(textEditor.isEditing());
      textEditor.start(editing.scene().textAreas.get(0));
      assertEquals(1, canvas.getComponentCount());
    });
  }

  /** A new text is typed at once: with Return it is part of the diagram, and the field is gone. */
  @Test
  void newFreeTextIsTypedAtOnce() throws Exception {
    open(SOURCE);
    SwingUtilities.invokeAndWait(() -> {
      textEditor.startNewFreeText(20, 500);
      JTextComponent field = (JTextComponent) canvas.getComponent(0);
      field.setText("Hint");
      pressReturn(field);
    });

    assertEquals("Hint", new ClassDiagramParser_V001().parse(editing.source()).freeBoxes().get(1).text);
    assertFalse(textEditor.isEditing());
  }

  /** A new text which is left empty is dropped, and no operation was made. */
  @Test
  void emptyNewFreeTextIsDropped() throws Exception {
    open(SOURCE);
    SwingUtilities.invokeAndWait(() -> {
      textEditor.startNewFreeText(20, 500);
      pressReturn((JTextComponent) canvas.getComponent(0));
    });

    assertTrue(host.reportedSources.isEmpty());
    assertEquals(1, editing.scene().freeBoxes.size());
    assertFalse(textEditor.isEditing());
  }

  private static void pressReturn(JTextComponent field) {
    field.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0))
      .actionPerformed(new ActionEvent(field, ActionEvent.ACTION_PERFORMED, ""));
  }

  /** A box which a change set has removed can't be edited: no field opens, and the text stays. */
  @Test
  void removedBoxKeepsText() throws Exception {
    open(SOURCE.replace("(b0000001)", "(b0000001) change(removed, yellow)"));
    SwingUtilities.invokeAndWait(() -> textEditor.startFreeBox((BoxModel_V001) editing.scene().freeBoxes.get(0).shape));
    assertFalse(textEditor.isEditing());

    editing.setFreeBoxText(editing.scene().freeBoxes.get(0).shape, "Payment");

    assertTrue(host.reportedSources.isEmpty());
  }

  /** The look of a removed box can't be changed, and its menu says so by disabling the entries. */
  @Test
  void removedBoxCannotBeStyled() throws Exception {
    open(SOURCE.replace("(b0000001)", "(b0000001) change(removed, yellow)"));
    editing.selectAt(new Point2D.Double(100, 200), 4);

    editing.changeFreeBoxFormat(shapes -> shapes.setBold(true));

    assertTrue(host.reportedSources.isEmpty());
    assertFalse(editing.canChangeStyle(editing.selectedFreeBox()).can());
    assertFalse(editing.canChangeFreeBox());
  }
}
