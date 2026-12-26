package classman.diagram.sequencediagram.editor;

import classman.diagram.common.render.SceneLine;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.SELECTED_LINE_WIDTH;
import static classman.diagram.common.render.DiagramStyle.STROKE_WIDTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceSelectingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  static final String THREE_LIFELINES = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222)\n  lifeline C (33333333)\n  message 11111111 -> 22222222 \"go\"\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(THREE_LIFELINES);

  /** A press on the head selects the lifeline, and the canvas gets a frame around the head. */
  @Test
  void headSelectsLifeline() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);

    editing.selectAt(new Point2D.Double(240, 5));

    assertEquals("B", editing.selectedLifeline().name);
    assertEquals(1, editing.selectionMarks().frames.size());
    assertEquals(editing.selectedArea(), editing.selectionMarks().frames.get(0));
  }

  /** The selected lifeline has a frame around its head and its dashed line drawn thicker, the others stay thin. */
  @Test
  void selectedLifelineThickLine() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);
    assertEquals(List.of(STROKE_WIDTH, STROKE_WIDTH, STROKE_WIDTH), dashedLineWidths(editing));

    editing.selectAt(new Point2D.Double(240, 5));

    assertEquals(List.of(STROKE_WIDTH, SELECTED_LINE_WIDTH, STROKE_WIDTH), dashedLineWidths(editing));
  }

  private static List<Double> dashedLineWidths(SequenceDiagramEditing editing) {
    return editing.scene().elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
      .filter(line -> line.dashed).map(line -> line.strokeWidth).toList();
  }

  /** A press near the dashed line selects the lifeline too, one far from it doesn't. */
  @Test
  void lineSelectsLifeline() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);

    editing.selectAt(new Point2D.Double(382, 60));
    assertEquals("C", editing.selectedLifeline().name);

    editing.selectAt(new Point2D.Double(330, 60));
    assertFalse(editing.hasSelection());
  }

  /** A press on empty ground takes the selection away, and nothing is reported to the host. */
  @Test
  void emptyGroundDeselects() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);
    editing.selectAt(new Point2D.Double(240, 5));

    editing.selectAt(new Point2D.Double(900, 400));

    assertNull(editing.selectedLifeline());
    assertTrue(editing.selectionMarks().frames.isEmpty());
    assertEquals(0, host.reportedCount());
  }
}
