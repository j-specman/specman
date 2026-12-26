package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SequenceActivationEditingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String TWO_LIFELINES = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222)\n";
  private static final String ONE_BAR = TWO_LIFELINES
    + "  message (aaaaaaa1) 11111111 -> 22222222\n  return (aaaaaaa2) 22222222 -> 11111111\n"
    + "  message (aaaaaaa3) 11111111 -> 22222222\n"
    + "  activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa2\n}";
  private static final String NESTED_BARS = TWO_LIFELINES
    + "  message (aaaaaaa1) 11111111 -> 22222222\n  message (aaaaaaa2) 11111111 -> 22222222\n"
    + "  return (aaaaaaa3) 22222222 -> 11111111\n  return (aaaaaaa4) 22222222 -> 11111111\n"
    + "  activation (eeeeee01) 22222222 from aaaaaaa2 to aaaaaaa3\n"
    + "  activation (eeeeee02) 22222222 from aaaaaaa1 to aaaaaaa4\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(ONE_BAR);

  private static SequenceDiagramModel_V001 parse(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(source);
  }

  private List<ActivationArea> bars(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return host.renderer().laidOut(parse(editing.source())).activationAreas;
  }

  /** A press on the bar selects the activation and not the lifeline whose line it covers, and it gets a frame. A press
   * on the dashed line below the bar still selects the lifeline. */
  @Test
  void barSelectsActivation() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(ONE_BAR, host);
    Rectangle2D.Double bar = bars(editing).get(0).bar;

    editing.selectAt(new Point2D.Double(bar.getCenterX(), bar.getCenterY()));

    assertEquals("eeeeee01", editing.selectedActivation().id);
    assertNull(editing.selectedLifeline());
    assertEquals(List.of(bar), editing.selectionMarks().frames);

    editing.selectAt(new Point2D.Double(bar.getCenterX(), bar.getMaxY() + 20));

    assertNull(editing.selectedActivation());
    assertEquals("B", editing.selectedLifeline().name);
  }

  /** Where bars lie on each other, the press selects the innermost one, and the part of the outer bar which sticks out. */
  @Test
  void nestedBarsSelectedAtTheirOwnPart() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(NESTED_BARS, host);
    List<ActivationArea> bars = bars(editing);
    Rectangle2D.Double inner = bars.get(0).bar;
    Rectangle2D.Double outer = bars.get(1).bar;

    editing.selectAt(new Point2D.Double(inner.getCenterX(), inner.getCenterY()));
    assertEquals("eeeeee01", editing.selectedActivation().id);

    editing.selectAt(new Point2D.Double(outer.x + 1, inner.getCenterY()));
    assertEquals("eeeeee02", editing.selectedActivation().id);
  }

  /** The Delete key deletes the selected activation with the messages which start or end at its bar, as one operation.
   * A message which only touches the lifeline below the bar stays. */
  @Test
  void deleteKey() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(ONE_BAR, host);
    Rectangle2D.Double bar = bars(editing).get(0).bar;
    editing.selectAt(new Point2D.Double(bar.getCenterX(), bar.getCenterY()));

    editing.deleteSelected();

    assertNull(editing.selectedActivation());
    assertEquals(0, parse(editing.source()).activations().size());
    assertEquals(List.of("aaaaaaa3"), parse(editing.source()).messages().stream().map(message -> message.id).toList());
    assertEquals(1, host.reportedCount());
  }

  /** The messages which meet an inner bar belong to it: deleting the bar which holds it takes only its own messages,
   * and the inner bar stays with them. */
  @Test
  void deletingOuterBarKeepsInnerOnes() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(NESTED_BARS, host);
    Rectangle2D.Double outer = bars(editing).get(1).bar;
    editing.selectAt(new Point2D.Double(outer.x + 1, outer.y + 2));

    editing.deleteSelected();

    SequenceDiagramModel_V001 model = parse(editing.source());
    assertEquals(List.of("aaaaaaa2", "aaaaaaa3"), model.messages().stream().map(message -> message.id).toList());
    assertEquals(List.of("eeeeee01"), model.activations().stream().map(activation -> activation.id).toList());
  }

  /** While changes are tracked, the activation and its messages are marked as removed and stay. */
  @Test
  void trackedDeletion() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(ONE_BAR, host);
    Rectangle2D.Double bar = bars(editing).get(0).bar;
    editing.selectAt(new Point2D.Double(bar.getCenterX(), bar.getCenterY()));

    editing.deleteSelected();

    assertEquals("removed", parse(editing.source()).activations().get(0).change.type.keyword());
    assertEquals("yellow", parse(editing.source()).activations().get(0).change.changeSet);
    assertEquals(List.of("removed", "removed"), parse(editing.source()).messages().subList(0, 2).stream()
      .map(message -> message.change.type.keyword()).toList());
    assertNull(parse(editing.source()).messages().get(2).change);
  }
}
