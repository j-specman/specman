package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import static classman.diagram.sequencediagram.editor.SequenceSelectingTest.THREE_LIFELINES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceLifelineTypeEditingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String WITH_TYPE = "sequencediagram {\n  lifeline A (11111111) at(100) : Person type(0a0b0c0d)\n"
    + "  lifeline B (22222222)\n}";
  private static final String WITH_REMOVED_TYPE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100) : \"\" was(blue, \"Person\")\n  lifeline B (22222222)\n}";
  private static final Point2D HEAD_OF_A = new Point2D.Double(100, 5);

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editingOf(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    return new SequenceDiagramEditing(source, host);
  }

  private static LifelineModel_V001 firstLifeline(SequenceDiagramEditing editing) {
    editing.selectAt(HEAD_OF_A);
    return editing.selectedLifeline();
  }

  private static LifelineModel_V001 reparsedFirst(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(editing.source());
    return model.lifelines().get(0);
  }

  /** Typing into the blank row gives the lifeline its type as one operation, the row itself is no operation. */
  @Test
  void typedIntoBlankRow() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(THREE_LIFELINES);
    LifelineModel_V001 lifeline = firstLifeline(editing);

    Rectangle2D row = editing.typeTextArea(lifeline);

    assertNotNull(row);
    assertEquals("", editing.typeTextOf(lifeline));
    assertEquals(0, host.reportedCount());
    editing.setTypeText(lifeline, "Service");
    assertEquals(1, host.reportedCount());
    assertEquals("Service", reparsedFirst(editing).type);
  }

  /** A blank row which stays empty goes away again, and nothing is reported. */
  @Test
  void emptyRowGoesAway() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(THREE_LIFELINES);
    LifelineModel_V001 lifeline = firstLifeline(editing);
    editing.typeTextArea(lifeline);

    editing.setTypeText(lifeline, "");

    assertEquals(0, host.reportedCount());
    assertNull(lifeline.type);
  }

  /** A dropped blank row leaves nothing in the lifeline. */
  @Test
  void droppedRowLeavesNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(THREE_LIFELINES);
    LifelineModel_V001 lifeline = firstLifeline(editing);
    editing.typeTextArea(lifeline);

    editing.discardPendingType();

    assertNull(lifeline.type);
    assertNull(editing.layout().areaOf(lifeline).typeText);
    assertEquals(0, host.reportedCount());
  }

  /** The type which a lifeline has is edited where it stands, and the reference to a class goes with the old text. */
  @Test
  void existingTypeChanged() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_TYPE);
    LifelineModel_V001 lifeline = firstLifeline(editing);

    editing.typeTextArea(lifeline);
    assertEquals("Person", editing.typeTextOf(lifeline));
    editing.setTypeText(lifeline, "Customer");

    LifelineModel_V001 reparsed = reparsedFirst(editing);
    assertEquals("Customer", reparsed.type);
    assertNull(reparsed.typeId);
    assertEquals(1, host.reportedCount());
  }

  /** The empty text takes the type away, nothing is written for it. */
  @Test
  void existingTypeRemoved() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_TYPE);
    LifelineModel_V001 lifeline = firstLifeline(editing);

    editing.setTypeText(lifeline, "");

    assertNull(reparsedFirst(editing).type);
    assertEquals(1, host.reportedCount());
  }

  /** The same text is no operation. */
  @Test
  void sameTypeChangesNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_TYPE);
    LifelineModel_V001 lifeline = firstLifeline(editing);

    editing.setTypeText(lifeline, "Person");

    assertEquals(0, host.reportedCount());
  }

  /** While changes are tracked, a changed type gets the mark with the former type as backup. */
  @Test
  void changedWhileTracked() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_TYPE);
    host.trackedChangeSet = "blue";
    LifelineModel_V001 lifeline = firstLifeline(editing);

    editing.setTypeText(lifeline, "Customer");

    LifelineModel_V001 reparsed = reparsedFirst(editing);
    assertEquals("Customer", reparsed.type);
    assertEquals("blue", reparsed.typeChange.changeSet);
    assertEquals("Person", reparsed.typeChange.backup);
  }

  /** While changes are tracked, a removed type stays as the empty text with its mark, and typing the old text again
   * takes the removal back. */
  @Test
  void removedWhileTracked() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_TYPE);
    host.trackedChangeSet = "blue";
    LifelineModel_V001 lifeline = firstLifeline(editing);

    editing.setTypeText(lifeline, "");

    LifelineModel_V001 reparsed = reparsedFirst(editing);
    assertEquals("", reparsed.type);
    assertEquals("Person", reparsed.typeChange.backup);
    editing.setTypeText(lifeline, "Person");
    assertEquals("Person", reparsedFirst(editing).type);
    assertNull(reparsedFirst(editing).typeChange);
  }

  /** The blank row of a type which a change set has removed takes the place of the empty text, and the removal is
   * back when the row is dropped. */
  @Test
  void removedTypeComesBackWhenRowIsDropped() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_REMOVED_TYPE);
    LifelineModel_V001 lifeline = firstLifeline(editing);

    assertNotNull(editing.typeTextArea(lifeline));
    assertEquals("", editing.typeTextOf(lifeline));
    editing.discardPendingType();

    assertEquals("", lifeline.type);
    assertEquals("Person", lifeline.typeChange.backup);
    assertEquals(0, host.reportedCount());
  }

  /** A lifeline which a change set has added gets its type without a mark of its own. */
  @Test
  void addedLifelineGetsNoTypeMark() throws SequenceDiagramParseException {
    String source = "sequencediagram {\n  lifeline A (11111111) change(added, blue) at(100) : Person\n}";
    SequenceDiagramEditing editing = editingOf(source);
    host.trackedChangeSet = "blue";
    LifelineModel_V001 lifeline = firstLifeline(editing);

    editing.setTypeText(lifeline, "Customer");

    LifelineModel_V001 reparsed = reparsedFirst(editing);
    assertEquals("Customer", reparsed.type);
    assertNull(reparsed.typeChange);
    assertEquals(ChangeType_V001.ADDED, reparsed.change.type);
  }

  /** A lifeline which a change set has removed can't get a type, with the reason. */
  @Test
  void removedLifelineCantGetType() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(THREE_LIFELINES);
    host.trackedChangeSet = "blue";
    LifelineModel_V001 lifeline = firstLifeline(editing);
    editing.deleteSelected();

    assertTrue(lifeline.isRemoved());
    assertFalse(editing.canChangeTypeOf(lifeline).can());
    assertEquals("A change set has removed the lifeline.", editing.canChangeTypeOf(lifeline).whyNot());
    assertThrows(IllegalArgumentException.class, () -> editing.typeTextArea(lifeline));
  }

  /** A type is one line. */
  @Test
  void acceptedTexts() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(THREE_LIFELINES);

    assertTrue(editing.acceptsTypeText("Person"));
    assertTrue(editing.acceptsTypeText(""));
    assertFalse(editing.acceptsTypeText("a\nb"));
  }

  /** A double click on the row of the type edits it, but not the row of the name, and a lifeline without a type has
   * no such row. */
  @Test
  void editableTypeAt() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_TYPE);
    LifelineModel_V001 lifeline = firstLifeline(editing);
    Rectangle2D text = editing.typeTextArea(lifeline);
    editing.discardPendingType();
    Point2D onType = new Point2D.Double(text.getCenterX(), text.getCenterY());
    Rectangle2D name = editing.nameTextArea(lifeline);

    assertSame(lifeline, editing.editableTypeAt(onType));
    assertNull(editing.editableTypeAt(new Point2D.Double(name.getCenterX(), name.getCenterY())));
    assertNull(editingOf(THREE_LIFELINES).editableTypeAt(onType));
  }
}
