package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.sequencediagram.render.ActivationArea;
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

  /** The Delete key deletes the selected activation alone, as one operation. */
  @Test
  void deleteKey() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(ONE_BAR, host);
    Rectangle2D.Double bar = bars(editing).get(0).bar;
    editing.selectAt(new Point2D.Double(bar.getCenterX(), bar.getCenterY()));

    editing.deleteSelected();

    assertNull(editing.selectedActivation());
    assertEquals(0, parse(editing.source()).activations().size());
    assertEquals(3, parse(editing.source()).messages().size());
    assertEquals(1, host.reportedCount());
  }

  /** While changes are tracked, the activation is marked as removed and stays. */
  @Test
  void trackedDeletion() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(ONE_BAR, host);
    Rectangle2D.Double bar = bars(editing).get(0).bar;
    editing.selectAt(new Point2D.Double(bar.getCenterX(), bar.getCenterY()));

    editing.deleteSelected();

    assertEquals("removed", parse(editing.source()).activations().get(0).change.type.keyword());
    assertEquals("yellow", parse(editing.source()).activations().get(0).change.changeSet);
  }
}
