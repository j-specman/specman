package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The stereotype menu of a lifeline has the same order as the one of a class: the configurations of the host, then other,
 * then removing the stereotype. */
class SequenceStereotypeMenuTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String DIAGRAM = "sequencediagram {\n  lifeline A (11111111)\n  lifeline B (22222222)\n"
    + "  message 11111111 -> 22222222 \"ping\"\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(DIAGRAM);
  private final EditorTexts texts = new EditorTexts(host.locale());

  private List<String> labels() throws Exception {
    List<String> labels = new ArrayList<>();
    SwingUtilities.invokeAndWait(() -> {
      try {
        SequenceDiagramEditing editing = new SequenceDiagramEditing(DIAGRAM, host);
        SequenceTextEditor textEditor = new SequenceTextEditor(new DiagramCanvas(editing.scene()), editing, () -> { });
        LifelineModel_V001 lifeline = new SequenceDiagramParser_V001().parse(DIAGRAM).lifelines().get(0);
        JMenu menu = StereotypeMenu.of(editing, lifeline, textEditor, texts, () -> { });
        for (Component component : menu.getPopupMenu().getComponents()) {
          labels.add(component instanceof JMenuItem item ? item.getText() : "-");
        }
      }
      catch (Exception e) {
        throw new IllegalStateException(e);
      }
    });
    return labels;
  }

  @Test
  void configsThenOtherThenRemove() throws Exception {
    host.stereotypeConfigs = List.of("Entity", "Boundary");

    assertEquals(List.of("Entity", "Boundary", "Other...", "-", "Remove"), labels());
  }

  @Test
  void withoutConfigsOnlyOtherAndRemoveRemain() throws Exception {
    assertEquals(List.of("Other...", "-", "Remove"), labels());
  }
}
