package classman.diagram.sequencediagram.editor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The zoom of the editor is kept in the diagram. */
class SequenceZoomTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n  lifeline A (11111111) at(100)\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  /** The zoom is written to the diagram once as an operation of its own, and not again while it is the same. */
  @Test
  void zoomIsRememberedInTheDiagram() throws Exception {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    assertNull(editing.zoomPercent());

    editing.rememberZoom(150);
    editing.rememberZoom(150);

    assertEquals(1, host.reportedCount());
    assertTrue(host.source().contains("{\n    settings {\n        zoom=150\n    }\n"), host.source());
    assertEquals(Integer.valueOf(150), editing.zoomPercent());
  }
}
