package classman.diagram.classdiagram.editor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The zoom of the editor is kept in the diagram. */
class DiagramZoomTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "classdiagram {\n  class Book (04de91aa) at(10, 20)\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();

  /** The zoom is written to the diagram once as an operation of its own, and not again while it is the same. */
  @Test
  void zoomIsRememberedInTheDiagram() throws Exception {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    assertNull(editing.zoomPercent());

    editing.rememberZoom(150);
    editing.rememberZoom(150);

    assertEquals(1, host.reportedSources.size());
    assertTrue(host.reportedSources.get(0).contains("{\n    settings {\n        zoom=150\n    }\n"), host.reportedSources.get(0));
    assertEquals(Integer.valueOf(150), editing.zoomPercent());
  }

  /** A diagram which has a zoom keeps it when something else is changed. */
  @Test
  void zoomSurvivesOtherOperations() throws Exception {
    DiagramEditing editing = new DiagramEditing("classdiagram {\n  settings { zoom=80 }\n  class Book (04de91aa) at(10, 20)\n}", host);

    editing.rememberZoom(80);
    assertEquals(0, host.reportedSources.size());
    editing.rememberZoom(90);

    assertTrue(host.reportedSources.get(0).contains("zoom=90"), host.reportedSources.get(0));
  }
}
