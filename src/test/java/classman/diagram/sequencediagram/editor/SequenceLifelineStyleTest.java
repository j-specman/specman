package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceLifelineStyleTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n"
    + "  actor B (22222222) change(removed, yellow) at(400)\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private static ElementStyleModel_V001 style(String fill) {
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = fill;
    return style;
  }

  private static LifelineModel_V001 lifeline(SequenceDiagramEditing editing, String id)
      throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source()).lifelines().stream()
      .filter(lifeline -> id.equals(lifeline.id)).findFirst().orElseThrow();
  }

  private SequenceDiagramEditing editing() throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(SOURCE, host);
  }

  /** @return the lifeline of the editing itself (not of a copy read from its source), found by selecting its head */
  private static LifelineModel_V001 lifelineAt(SequenceDiagramEditing editing, double x) {
    editing.selectAt(new Point2D.Double(x, 5), 4);
    return editing.selectedLifeline();
  }

  /** A style is one operation which can be undone, and marks nothing, also while changes are tracked. */
  @Test
  void styleSetAsOneOperation() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = editing();

    editing.setStyle(lifelineAt(editing, 100), style("#ffee00"));

    assertEquals("#ffee00", lifeline(editing, "11111111").style.fill);
    assertNull(lifeline(editing, "11111111").change);
    assertEquals(1, host.reportedCount());

    editing.undo();

    assertEquals(SOURCE, editing.source());
  }

  /** A style which the lifeline has already is no operation, and a style without parts gives the standard look back. */
  @Test
  void sameStyleIsNoOperation() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.setStyle(lifelineAt(editing, 100), style("#ffee00"));

    editing.setStyle(lifelineAt(editing, 100), style("#ffee00"));
    assertEquals(1, host.reportedCount());

    editing.setStyle(lifelineAt(editing, 100), new ElementStyleModel_V001());
    assertEquals(2, host.reportedCount());
    assertFalse(editing.source().contains("style("), editing.source());
  }

  /** The lifeline keeps a copy of the style, so changing the one which was given doesn't change the lifeline. */
  @Test
  void lifelineKeepsACopy() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    ElementStyleModel_V001 given = style("#ffee00");
    editing.setStyle(lifelineAt(editing, 100), given);

    given.fill = "#000000";

    assertEquals("#ffee00", lifeline(editing, "11111111").style.fill);
  }

  /** A lifeline which a change set has removed can't get a style, and says why. */
  @Test
  void removedLifelineHasNoStyle() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    LifelineModel_V001 removed = lifelineAt(editing, 400);

    assertTrue(editing.canChangeStyle(lifelineAt(editing, 100)).can());
    assertFalse(editing.canChangeStyle(removed).can());
    assertFalse(editing.canChangeStyle(removed).whyNot().isEmpty());
    editing.setStyle(lifelineAt(editing, 400), style("#ffee00"));
    assertEquals(0, host.reportedCount());
  }
}
