package classman.diagram.sequencediagram.editor;

import classman.diagram.common.render.SceneLine;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.DestroyArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.SELECTED_LINE_WIDTH;
import static classman.diagram.common.render.DiagramStyle.STROKE_WIDTH;
import static classman.diagram.sequencediagram.editor.SequenceSelectingTest.THREE_LIFELINES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceDestroyEditingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String WITH_DESTROY = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222)\n  destroy (dddddd01) 22222222\n}";
  private static final Point2D ON_B = new Point2D.Double(240, 5);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(WITH_DESTROY);

  private static SequenceDiagramModel_V001 parse(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(source);
  }

  /** @return the middle of the X of the destroy, which selects it */
  private Point2D onTheCross(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    DestroyArea area = host.renderer().laidOut(parse(editing.source())).destroyAreas.get(0);
    return new Point2D.Double(area.x, area.y);
  }

  /** A press on the X selects the destroy, which is drawn with thick lines. */
  @Test
  void crossSelectsDestroy() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(WITH_DESTROY, host);
    assertEquals(List.of(STROKE_WIDTH, STROKE_WIDTH), crossWidths(editing));

    editing.selectAt(onTheCross(editing));

    assertEquals("dddddd01", editing.selectedDestroy().id);
    assertEquals(List.of(SELECTED_LINE_WIDTH, SELECTED_LINE_WIDTH), crossWidths(editing));
    assertTrue(editing.selectionMarks().frames.isEmpty(), "the X needs no frame, it is drawn thicker");
  }

  /** A press next to the X selects the lifeline below it, as before. */
  @Test
  void lifelineStillSelectable() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(WITH_DESTROY, host);
    Point2D cross = onTheCross(editing);

    editing.selectAt(new Point2D.Double(cross.getX(), cross.getY() - 30));

    assertEquals("B", editing.selectedLifeline().name);
    assertNull(editing.selectedDestroy());
  }

  /** The Delete key deletes the selected destroy as one operation. */
  @Test
  void deleteKey() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(WITH_DESTROY, host);
    editing.selectAt(onTheCross(editing));

    editing.deleteSelected();

    assertNull(editing.selectedDestroy());
    assertEquals(0, host.renderer().laidOut(parse(editing.source())).destroyAreas.size());
    assertEquals(1, host.reportedCount());
  }

  /** The context menu entry ends the lifeline with a destroy, at the end of the time, as one operation. */
  @Test
  void menuEndsLifeline() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);
    editing.selectAt(ON_B);

    assertTrue(editing.canEndLifeline(editing.selectedLifeline()).can());
    assertFalse(editing.hasDestroy(editing.selectedLifeline()));
    editing.endLifeline(editing.selectedLifeline());

    DestroyModel_V001 added = parse(editing.source()).destroys().get(0);
    assertEquals("22222222", added.lifelineId);
    assertTrue(added.id != null);
    assertTrue(parse(editing.source()).isEnded("22222222"));
    assertEquals(1, host.reportedCount());
  }

  /** The entry takes the destroy away again: the lifeline reaches the bottom again, one operation. */
  @Test
  void menuTakesTheEndAway() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(WITH_DESTROY, host);
    editing.selectAt(ON_B);

    assertTrue(editing.hasDestroy(editing.selectedLifeline()));
    editing.endLifeline(editing.selectedLifeline());

    assertEquals(0, parse(editing.source()).destroys().size());
    assertFalse(parse(editing.source()).isEnded("22222222"));
    assertEquals(1, host.reportedCount());
  }

  /** A lifeline which a delete message has ended gets no destroy: the entry can't be chosen. */
  @Test
  void noEndAfterDelete() throws SequenceDiagramParseException {
    String source = "sequencediagram {\n  lifeline A (11111111) at(100)\n  lifeline B (22222222)\n"
      + "  delete 11111111 -> 22222222\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, new RecordingSequenceEditorHost(source));
    editing.selectAt(ON_B);

    assertFalse(editing.canEndLifeline(editing.selectedLifeline()).can());
    assertFalse(editing.hasDestroy(editing.selectedLifeline()));
  }

  /** While changes are tracked, the destroy is marked as added. Taking it away again is like deleting: a destroy
   * which the change set added goes at once, one which it didn't is marked as removed. */
  @Test
  void trackedChanges() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);
    editing.selectAt(ON_B);
    editing.endLifeline(editing.selectedLifeline());

    DestroyModel_V001 added = parse(editing.source()).destroys().get(0);
    assertEquals("added", added.change.type.keyword());
    assertEquals("yellow", added.change.changeSet);

    SequenceDiagramEditing removing = new SequenceDiagramEditing(editing.source(), host);
    removing.selectAt(ON_B);
    removing.endLifeline(removing.selectedLifeline());

    assertEquals(0, parse(removing.source()).destroys().size(), "what the change set added goes at once");
    assertEquals(2, host.reportedCount());

    String source = "sequencediagram {\n  lifeline A (11111111) at(100)\n  lifeline B (22222222)\n"
      + "  destroy (dddddd01) 22222222\n}";
    RecordingSequenceEditorHost otherHost = new RecordingSequenceEditorHost(source);
    otherHost.trackedChangeSet = "yellow";
    SequenceDiagramEditing marking = new SequenceDiagramEditing(source, otherHost);
    marking.selectAt(ON_B);
    marking.endLifeline(marking.selectedLifeline());

    DestroyModel_V001 removed = parse(marking.source()).destroys().get(0);
    assertEquals("removed", removed.change.type.keyword());
    assertTrue(parse(marking.source()).isEnded("22222222"), "a removed destroy still ends the lifeline");
  }

  /** A lifeline without an ID gets one, because the destroy refers to it by ID. */
  @Test
  void lifelineGetsId() throws SequenceDiagramParseException {
    String source = "sequencediagram {\n  lifeline A at(100)\n  lifeline B\n}";
    RecordingSequenceEditorHost withoutIds = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, withoutIds);
    editing.selectAt(new Point2D.Double(100, 5));

    editing.endLifeline(editing.selectedLifeline());

    SequenceDiagramModel_V001 parsed = parse(editing.source());
    assertEquals(parsed.lifelines().get(0).id, parsed.destroys().get(0).lifelineId);
  }

  private static List<Double> crossWidths(SequenceDiagramEditing editing) {
    return editing.scene().elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
      .filter(line -> line.x1 != line.x2 && line.y1 != line.y2).map(line -> line.strokeWidth).toList();
  }
}
