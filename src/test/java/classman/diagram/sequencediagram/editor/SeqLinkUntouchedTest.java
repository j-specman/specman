package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Work on the lifelines and messages of a diagram leaves its links as they are, the editor can't see them yet. */
class SeqLinkUntouchedTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String LINK = "link (c1c1c1c1) at(400, 300) <<classdiagram>> \"classman://#bbbbbbbb,Kunden\"";
  private static final String SOURCE = "sequencediagram {\n  " + LINK + "\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222)\n  message 11111111 -> 22222222 \"go\"\n}";
  private static final Point2D ON_B = new Point2D.Double(240, 5);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  /** Deleting a lifeline with its messages changes nothing about the link, and undo brings everything back. */
  @Test
  void linkSurvivesWorkOnLifelines() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(ON_B, 4);

    editing.deleteSelected();

    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(editing.source());
    assertEquals(1, model.lifelines().size());
    assertEquals("classman://#bbbbbbbb,Kunden", model.links().get(0).url);

    editing.undo();

    assertEquals(SOURCE, editing.source());
  }
}
