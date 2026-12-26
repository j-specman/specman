package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static classman.diagram.sequencediagram.editor.SequenceSelectingTest.THREE_LIFELINES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceStereotypeEditingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String WITH_REFERENCE = "sequencediagram {\n  lifeline A (11111111) at(100) <<:Entity>>\n"
    + "  lifeline B (22222222)\n}";
  private static final String WITH_FREE_TEXT = "sequencediagram {\n  lifeline A (11111111) at(100) <<Boundary>>\n"
    + "  lifeline B (22222222)\n}";
  private static final Point2D HEAD_OF_A = new Point2D.Double(100, 5);

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editingOf(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    host.stereotypeConfigs = List.of("Entity", "Service");
    return new SequenceDiagramEditing(source, host);
  }

  /** The editing with the first lifeline selected, and that lifeline. */
  private static LifelineModel_V001 firstLifeline(SequenceDiagramEditing editing) {
    editing.selectAt(HEAD_OF_A);
    return editing.selectedLifeline();
  }

  private static LifelineModel_V001 reparsedFirst(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(editing.source());
    return model.lifelines().get(0);
  }

  /** Typing into the blank row gives the lifeline its stereotype as one operation, the row itself is no operation. */
  @Test
  void typedIntoBlankRow() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(THREE_LIFELINES);
    LifelineModel_V001 lifeline = firstLifeline(editing);

    Rectangle2D row = editing.stereotypeTextArea(lifeline);

    assertNotNull(row);
    assertEquals(0, host.reportedCount());
    editing.setStereotypeText(lifeline, "Boundary");
    assertEquals(1, host.reportedCount());
    assertEquals("Boundary", reparsedFirst(editing).stereotype);
  }

  /** A blank row which stays empty goes away again, and nothing is reported. */
  @Test
  void emptyRowGoesAway() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(THREE_LIFELINES);
    LifelineModel_V001 lifeline = firstLifeline(editing);
    editing.stereotypeTextArea(lifeline);

    editing.setStereotypeText(lifeline, "");

    assertEquals(0, host.reportedCount());
    assertNull(lifeline.stereotype);
  }

  /** The row for free text replaces a reference until it is done with, and the reference comes back if it is dropped. */
  @Test
  void referenceComesBackWhenRowIsDropped() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_REFERENCE);
    LifelineModel_V001 lifeline = firstLifeline(editing);
    assertEquals("Entity", editing.stereotypeConfigOf(lifeline));

    editing.stereotypeTextArea(lifeline);
    assertEquals("", lifeline.stereotype);
    editing.discardPendingStereotype();

    assertEquals("Entity", editing.stereotypeConfigOf(lifeline));
    assertEquals(0, host.reportedCount());
  }

  /** The area of an existing free text is inside the head. */
  @Test
  void textAreaOfFreeText() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_FREE_TEXT);
    LifelineModel_V001 lifeline = firstLifeline(editing);

    Rectangle2D row = editing.stereotypeTextArea(lifeline);

    assertTrue(editing.hasFreeTextStereotype(lifeline));
    assertEquals("Boundary", editing.stereotypeTextOf(lifeline));
    assertTrue(row.getWidth() > 0);
    assertTrue(editing.selectedArea().contains(row));
    assertEquals(0, host.reportedCount());
  }

  /** Choosing a configuration replaces the stereotype with a reference, and removing takes it away. */
  @Test
  void configChosenAndRemoved() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_FREE_TEXT);
    LifelineModel_V001 lifeline = firstLifeline(editing);

    editing.setStereotypeConfig(lifeline, "Service");
    assertEquals("Service", editing.stereotypeConfigOf(lifeline));
    assertEquals(":Service", reparsedFirst(editing).stereotype);

    editing.removeStereotype(lifeline);
    assertNull(reparsedFirst(editing).stereotype);
    assertEquals(2, host.reportedCount());
  }

  /** While changes are tracked, a removed stereotype stays in the head, marked, and can't be removed once more. */
  @Test
  void removedWhileTracked() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_FREE_TEXT);
    host.trackedChangeSet = "blue";
    LifelineModel_V001 lifeline = firstLifeline(editing);

    editing.removeStereotype(lifeline);

    LifelineModel_V001 reparsed = reparsedFirst(editing);
    assertEquals("Boundary", reparsed.stereotype);
    assertEquals(ChangeType_V001.REMOVED, reparsed.stereotypeElementChange.type);
    assertFalse(editing.canRemoveStereotypeOf(lifeline).can());
  }

  /** A lifeline which a change set has removed can't get a stereotype, with the reason. */
  @Test
  void removedLifelineCantChange() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(THREE_LIFELINES);
    host.trackedChangeSet = "blue";
    LifelineModel_V001 lifeline = firstLifeline(editing);
    editing.deleteSelected();

    assertTrue(lifeline.isRemoved());
    assertFalse(editing.canChangeStereotypeOf(lifeline).can());
    assertEquals("A change set has removed the lifeline.", editing.canChangeStereotypeOf(lifeline).whyNot());
    assertThrows(IllegalArgumentException.class, () -> editing.stereotypeTextArea(lifeline));
  }

  /** A free text is one line, doesn't close the brackets and doesn't look like a reference. */
  @Test
  void acceptedTexts() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(THREE_LIFELINES);

    assertTrue(editing.acceptsStereotypeText("Boundary"));
    assertFalse(editing.acceptsStereotypeText("a>b"));
    assertFalse(editing.acceptsStereotypeText("a\nb"));
    assertFalse(editing.acceptsStereotypeText(":Entity"));
  }

  /** A double click edits the free text stereotype of the selected lifeline, but not a reference, and nothing else. */
  @Test
  void editableStereotypeAt() throws SequenceDiagramParseException {
    SequenceDiagramEditing free = editingOf(WITH_FREE_TEXT);
    LifelineModel_V001 lifeline = firstLifeline(free);
    Rectangle2D text = free.stereotypeTextArea(lifeline);
    Point2D onText = new Point2D.Double(text.getCenterX(), text.getCenterY());

    assertSame(lifeline, free.editableStereotypeAt(onText));
    assertNull(free.editableStereotypeAt(new Point2D.Double(onText.getX(), 60)));
    free.deselect();
    assertNull(free.editableStereotypeAt(onText));

    SequenceDiagramEditing reference = editingOf(WITH_REFERENCE);
    firstLifeline(reference);
    assertNull(reference.editableStereotypeAt(onText));
  }

  /** The configurations to choose from are the ones the host offers. */
  @Test
  void configsFromHost() throws SequenceDiagramParseException {
    assertEquals(List.of("Entity", "Service"), editingOf(THREE_LIFELINES).stereotypeConfigs());
  }
}
