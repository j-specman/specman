package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.classdiagram.render.SceneTextArea;
import classman.diagram.classdiagram.render.TextKind;
import classman.diagram.common.editor.DiagramCanvas;
import org.junit.jupiter.api.Test;

import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Return in the last line of attributes, methods or enum values goes on with the next one, also if the editor read the
 * diagram anew meanwhile: the host does that when it is told of what was typed, and the box which the line belonged to is
 * out of date then. The only line of each class is replaced by another one. */
class NewAttributeAfterRedrawTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private final RedrawingEditorHost host = new RedrawingEditorHost();
  private DiagramEditing editing;
  private DiagramCanvas canvas;

  @Test
  void attributeOfClass() throws Exception {
    open("class Book (04de91aa) at(10, 20) {\n    -title : String\n  }", TextKind.ATTRIBUTE_LINE);

    typeAndPressReturn("-isbn : String");

    assertEquals(1, canvas.getComponentCount());
    assertEquals(List.of("isbn"), attributeNames());
  }

  @Test
  void methodOfInterface() throws Exception {
    open("interface Payable (04de91aa) at(10, 20) {\n    +pay(amount: int) : boolean\n  }", TextKind.METHOD_LINE);

    typeAndPressReturn("+refund(amount: int) : boolean");

    assertEquals(1, canvas.getComponentCount());
    assertEquals(List.of("refund"), methodNames());
  }

  @Test
  void valueOfEnum() throws Exception {
    open("enum Color (04de91aa) at(10, 20) {\n    RED\n  }", TextKind.ATTRIBUTE_LINE);

    typeAndPressReturn("GREEN");

    assertEquals(1, canvas.getComponentCount());
    assertEquals(List.of("GREEN"), attributeNames());
  }

  private void open(String classText, TextKind kind) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      try {
        editing = new DiagramEditing("classdiagram {\n  " + classText + "\n}", host);
      }
      catch (Exception e) {
        throw new IllegalStateException(e);
      }
      host.editing = editing;
      canvas = new DiagramCanvas(editing.scene());
      TextEditor editor = new TextEditor(canvas, editing, () -> canvas.setScene(editing.scene()));
      editor.start(lines(kind).get(0));
    });
  }

  private List<SceneTextArea> lines(TextKind kind) {
    return editing.scene().textAreas.stream().filter(text -> text.kind == kind).toList();
  }

  private void typeAndPressReturn(String text) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      JTextComponent field = (JTextComponent) canvas.getComponent(0);
      field.setText(text);
      field.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0))
        .actionPerformed(new ActionEvent(field, ActionEvent.ACTION_PERFORMED, ""));
    });
    SwingUtilities.invokeAndWait(() -> { });
  }

  private ClassModel_V001 theClass() throws Exception {
    return new ClassDiagramParser_V001().parse(editing.source()).classes().get(0);
  }

  private List<String> attributeNames() throws Exception {
    return theClass().attributes.stream().map(attribute -> attribute.name).toList();
  }

  private List<String> methodNames() throws Exception {
    return theClass().methods.stream().map(method -> method.name).toList();
  }
}
