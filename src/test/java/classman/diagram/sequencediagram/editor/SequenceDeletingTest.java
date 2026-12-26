package classman.diagram.sequencediagram.editor;

import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.SELECTED_LINE_WIDTH;
import static classman.diagram.sequencediagram.editor.SequenceSelectingTest.THREE_LIFELINES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceDeletingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final Point2D ON_B = new Point2D.Double(240, 5);
  private static final double MIDDLE_OF_ARROW_X = 170;

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(THREE_LIFELINES);

  private SequenceDiagramEditing editing() throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(THREE_LIFELINES, host);
  }

  private static SequenceDiagramModel_V001 parsed(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  /** @return a point on the arrow of the first message, between its lifelines */
  private static Point2D onArrow(SequenceDiagramEditing editing) {
    for (int y = 0; y < 300; y++) {
      Point2D point = new Point2D.Double(MIDDLE_OF_ARROW_X, y);
      if (editing.editableMessageAt(point, 0.5) != null) {
        return point;
      }
    }
    throw new AssertionError("No message found");
  }

  /** A press on the arrow of a message selects it. It gets no frame, its line is drawn thicker. */
  @Test
  void arrowSelectsMessage() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    Point2D onArrow = onArrow(editing);

    editing.selectAt(onArrow, 4);

    assertEquals("go", editing.selectedMessage().text);
    assertNull(editing.selectedLifeline());
    assertTrue(editing.selectionMarks().frames.isEmpty());
    assertEquals(List.of(SELECTED_LINE_WIDTH), horizontalLineWidths(editing.scene()));
  }

  /** The arrowhead of a selected message is drawn thicker with round corners, like the marks of a selected relation. */
  @Test
  void selectedMessageThickArrowhead() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.selectAt(onArrow(editing), 4);

    ScenePolygon arrowhead = editing.scene().elements.stream().filter(ScenePolygon.class::isInstance)
      .map(ScenePolygon.class::cast).filter(polygon -> polygon.xs.length == 3).findFirst().orElseThrow();

    assertEquals(SELECTED_LINE_WIDTH, arrowhead.strokeWidth);
    assertTrue(arrowhead.roundCorners);
  }

  private static List<Double> horizontalLineWidths(Scene scene) {
    return scene.elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
      .filter(line -> line.y1 == line.y2).map(line -> line.strokeWidth).toList();
  }

  /** Deleting the selected message takes it out of the diagram, as one operation which can be undone. */
  @Test
  void messageDeleted() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.selectAt(onArrow(editing), 4);

    editing.deleteSelected();

    assertTrue(parsed(editing).messages().isEmpty());
    assertEquals(3, parsed(editing).lifelines().size());
    assertFalse(editing.hasSelection());
    assertEquals(1, host.reportedCount());

    editing.undo();

    assertEquals(THREE_LIFELINES, editing.source());
  }

  /** Deleting a lifeline takes the messages with it which start or end at it. */
  @Test
  void lifelineDeletedWithItsMessages() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.selectAt(ON_B, 4);

    editing.deleteSelected();

    assertEquals(2, parsed(editing).lifelines().size());
    assertTrue(parsed(editing).messages().isEmpty());
    assertEquals(1, host.reportedCount());
  }

  /** Nothing happens, and nothing is reported, if nothing is selected. */
  @Test
  void nothingSelected() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    editing.deleteSelected();

    assertEquals(0, host.reportedCount());
    assertEquals(THREE_LIFELINES, editing.source());
  }

  /** While changes are tracked, a message is marked as removed, and gets the ID which the mark needs. */
  @Test
  void messageMarkedInChangeMode() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = editing();
    editing.selectAt(onArrow(editing), 4);

    editing.deleteSelected();

    MessageModel_V001 marked = parsed(editing).messages().get(0);
    assertTrue(marked.isRemoved());
    assertEquals("yellow", marked.change.changeSet);
    assertNotNull(marked.id);
  }

  /** While changes are tracked, a lifeline is marked together with its messages, and nothing is really removed. */
  @Test
  void lifelineMarkedInChangeMode() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = editing();
    editing.selectAt(ON_B, 4);

    editing.deleteSelected();

    SequenceDiagramModel_V001 model = parsed(editing);
    assertEquals(3, model.lifelines().size());
    assertTrue(model.lifelines().get(1).isRemoved());
    assertTrue(model.messages().get(0).isRemoved());
  }
}
