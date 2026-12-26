package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.render.DiagramStyle;
import classman.diagram.common.render.ScenePolyline;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.AnchorLineArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceAnchorLineEditingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String WITH_ANCHOR = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222) at(240)\n  message (eeeeeee1) 11111111 -> 22222222 \"go\"\n"
    + "  note (aaaaaaa1) at(400, 200) width=100 \"placed\"\n"
    + "  anchor (cccccc01) aaaaaaa1 -- 22222222\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(WITH_ANCHOR);

  private SequenceDiagramEditing editing() throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(WITH_ANCHOR, host);
  }

  private static SequenceDiagramModel_V001 parsed(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  /** @return the middle of the only anchor line of the diagram */
  private Point2D middleOfLine() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(WITH_ANCHOR);
    AnchorLineArea area = host.renderer().laidOut(model).anchorLineAreas.get(0);
    return new Point2D.Double((area.line.xs[0] + area.line.xs[1]) / 2, (area.line.ys[0] + area.line.ys[1]) / 2);
  }

  private static boolean hasSelectedWidth(SequenceDiagramEditing editing) {
    return editing.scene().elements.stream().anyMatch(element -> element instanceof ScenePolyline line
      && line.strokeWidth == DiagramStyle.SELECTED_LINE_WIDTH);
  }

  /** A press on the line selects it, and it is drawn thicker until the selection goes. */
  @Test
  void clickSelectsLine() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    assertFalse(hasSelectedWidth(editing));

    editing.selectAt(middleOfLine(), 4);

    assertEquals("cccccc01", editing.selectedAnchorLine().id);
    assertNull(editing.selectedNote());
    assertNull(editing.selectedLifeline());
    assertTrue(editing.hasSelection());
    assertTrue(hasSelectedWidth(editing));

    editing.deselect();

    assertFalse(editing.hasSelection());
    assertFalse(hasSelectedWidth(editing));
  }

  /** A press far from the line selects nothing. */
  @Test
  void farFromLine() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    Point2D middle = middleOfLine();

    editing.selectAt(new Point2D.Double(middle.getX() + 60, middle.getY() + 60), 4);

    assertNull(editing.selectedAnchorLine());
  }

  /** The note is on top of the line, so a press where both are selects the note. */
  @Test
  void noteWinsOverLine() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    editing.selectAt(new Point2D.Double(450, 210), 4);

    assertEquals("aaaaaaa1", editing.selectedNote().id);
    assertNull(editing.selectedAnchorLine());
  }

  /** Deleting the selected line takes only the line, as one operation which can be undone. */
  @Test
  void lineDeleted() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.selectAt(middleOfLine(), 4);

    editing.deleteSelected();

    assertTrue(parsed(editing).anchorLines().isEmpty());
    assertEquals(1, parsed(editing).notes().size());
    assertFalse(editing.hasSelection());
    assertEquals(1, host.reportedCount());

    editing.undo();

    assertEquals(WITH_ANCHOR, editing.source());
  }

  /** While changes are tracked the line is marked as removed. */
  @Test
  void lineMarkedInChangeMode() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = editing();
    editing.selectAt(middleOfLine(), 4);

    editing.deleteSelected();

    AnchorLineModel_V001 marked = parsed(editing).anchorLines().get(0);
    assertTrue(marked.isRemoved());
    assertEquals("yellow", marked.change.changeSet);
  }

  /** Deleting the note takes its line along. */
  @Test
  void noteTakesItsLine() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.selectAt(new Point2D.Double(450, 210), 4);

    editing.deleteSelected();

    assertTrue(parsed(editing).notes().isEmpty());
    assertTrue(parsed(editing).anchorLines().isEmpty());
    assertEquals(1, host.reportedCount());
  }
}
