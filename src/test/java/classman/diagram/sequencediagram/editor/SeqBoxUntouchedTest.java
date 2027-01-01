package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Work on the lifelines and messages of a diagram leaves its free boxes as they are. */
class SeqBoxUntouchedTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String BOX = "box (b0000001) at(0, 0) size(400, 300) radius=12 style(fill=\"#e8f0ff\") \"Billing\"";
  private static final String SOURCE = "sequencediagram {\n  " + BOX + "\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222)\n  message 11111111 -> 22222222 \"go\"\n}";
  private static final Point2D ON_B = new Point2D.Double(240, 5);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private static SequenceDiagramModel_V001 parsed(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  /** Deleting a lifeline with its messages changes nothing about the box, and undo brings everything back. */
  @Test
  void boxSurvivesWorkOnLifelines() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(ON_B, 4);

    editing.deleteSelected();

    SequenceDiagramModel_V001 model = parsed(editing);
    assertEquals(1, model.lifelines().size());
    assertEquals(1, model.freeBoxes().size());
    assertEquals("Billing", model.freeBoxes().get(0).text);

    editing.undo();

    assertEquals(SOURCE, editing.source());
  }
}
