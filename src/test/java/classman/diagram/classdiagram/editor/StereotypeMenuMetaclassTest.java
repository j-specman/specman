package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.render.StereotypeLook;
import classman.model.v001.shared.Metaclass_V001;
import org.junit.jupiter.api.Test;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The stereotype menu of a class offers only the stereotypes which apply to the kind of its box. */
class StereotypeMenuMetaclassTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String CLASS = "classdiagram {\n  class A (11111111) at(10, 60)\n}";
  private static final String INTERFACE = "classdiagram {\n  interface A (11111111) at(10, 60)\n}";
  private static final String ENUM = "classdiagram {\n  enum A (11111111) at(10, 60)\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();
  private final EditorTexts texts = new EditorTexts(host.locale());

  private List<String> configsOffered(String source) throws Exception {
    host.stereotypeLooks.put("Everything", new StereotypeLook("Everything", null));
    host.stereotypeLooks.put("AnyClassifier", new StereotypeLook("AnyClassifier", null));
    host.stereotypeLooks.put("OnlyClass", new StereotypeLook("OnlyClass", null));
    host.stereotypeLooks.put("OnlyInterface", new StereotypeLook("OnlyInterface", null));
    host.stereotypeLooks.put("ForLifelines", new StereotypeLook("ForLifelines", null));
    host.appliesTo.put("AnyClassifier", Metaclass_V001.CLASSIFIER);
    host.appliesTo.put("OnlyClass", Metaclass_V001.CLASS);
    host.appliesTo.put("OnlyInterface", Metaclass_V001.INTERFACE);
    host.appliesTo.put("ForLifelines", Metaclass_V001.LIFELINE);
    List<String> labels = new ArrayList<>();
    SwingUtilities.invokeAndWait(() -> {
      try {
        DiagramEditing editing = new DiagramEditing(source, host);
        TextEditor textEditor = new TextEditor(new DiagramCanvas(editing.scene()), editing, () -> { });
        Rectangle2D area = editing.scene().elementAreas.get(0).area;
        editing.selectAt(new Point2D.Double(area.getCenterX(), area.getMaxY() - 2));
        JMenu menu = new StereotypeMenu(editing, editing.selectedClass(), textEditor, texts, () -> { });
        for (Component component : menu.getPopupMenu().getComponents()) {
          if (component instanceof JMenuItem item) {
            labels.add(item.getText());
          }
        }
      }
      catch (Exception e) {
        throw new IllegalStateException(e);
      }
    });
    labels.removeAll(List.of(texts.get("menu.other"), "Remove"));
    return labels;
  }

  @Test
  void classGetsWhatAppliesToElementClassifierAndClass() throws Exception {
    assertEquals(List.of("Everything", "AnyClassifier", "OnlyClass"), configsOffered(CLASS));
  }

  @Test
  void interfaceGetsWhatAppliesToElementClassifierAndInterface() throws Exception {
    assertEquals(List.of("Everything", "AnyClassifier", "OnlyInterface"), configsOffered(INTERFACE));
  }

  @Test
  void enumerationGetsWhatAppliesToElementAndClassifier() throws Exception {
    assertEquals(List.of("Everything", "AnyClassifier"), configsOffered(ENUM));
  }
}
