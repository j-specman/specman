package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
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

class SequenceTaggedValueEditingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String WITH_TAGS = "sequencediagram {\n  lifeline A (11111111) at(100) {OWNER=hr, TIER=2}\n"
    + "  lifeline B (22222222)\n}";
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
    return new SequenceDiagramParser_V001().parse(editing.source()).lifelines().get(0);
  }

  /** A new tagged value is typed into a blank row, which is no operation, and is added as one operation. */
  @Test
  void addedThroughBlankRow() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_TAGS);
    LifelineModel_V001 lifeline = firstLifeline(editing);

    TaggedValueModel_V001 blank = editing.addTaggedValueRow(lifeline);

    assertNotNull(editing.taggedValueRowOf(lifeline, blank));
    assertEquals("", editing.taggedValueTextOf(blank));
    assertEquals(0, host.reportedCount());
    editing.setTaggedValueText(lifeline, blank, "NEW=1");
    assertEquals(1, host.reportedCount());
    assertEquals(3, reparsedFirst(editing).taggedValues.size());
    assertEquals("NEW", reparsedFirst(editing).taggedValues.get(2).key);
  }

  /** A blank row which stays empty goes away again, and nothing is reported. */
  @Test
  void emptyRowGoesAway() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_TAGS);
    LifelineModel_V001 lifeline = firstLifeline(editing);
    TaggedValueModel_V001 blank = editing.addTaggedValueRow(lifeline);

    editing.setTaggedValueText(lifeline, blank, "");

    assertEquals(0, host.reportedCount());
    assertEquals(2, lifeline.taggedValues.size());
  }

  /** A dropped blank row goes away as well, without an entry in the history. */
  @Test
  void droppedRowGoesAway() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_TAGS);
    LifelineModel_V001 lifeline = firstLifeline(editing);
    editing.addTaggedValueRow(lifeline);

    editing.discardPendingTaggedValue();

    assertEquals(2, lifeline.taggedValues.size());
    assertEquals(0, host.reportedCount());
  }

  /** Changing a tagged value is one operation, the empty text deletes it. */
  @Test
  void changedAndDeleted() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_TAGS);
    LifelineModel_V001 lifeline = firstLifeline(editing);
    TaggedValueModel_V001 owner = lifeline.taggedValues.get(0);

    assertEquals("OWNER=hr", editing.taggedValueTextOf(owner));
    editing.setTaggedValueText(lifeline, owner, "OWNER=it");
    assertEquals("it", reparsedFirst(editing).taggedValues.get(0).value);
    editing.setTaggedValueText(lifeline, owner, "");

    assertEquals(1, reparsedFirst(editing).taggedValues.size());
    assertEquals("TIER", reparsedFirst(editing).taggedValues.get(0).key);
    assertEquals(2, host.reportedCount());
  }

  /** While changes are tracked a new tag is marked as added, a deleted one as removed, and a change keeps the old
   * value as backup. */
  @Test
  void tracked() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_TAGS);
    host.trackedChangeSet = "blue";
    LifelineModel_V001 lifeline = firstLifeline(editing);

    editing.setTaggedValueText(lifeline, lifeline.taggedValues.get(0), "OWNER=it");
    editing.setTaggedValueText(lifeline, lifeline.taggedValues.get(1), "");
    editing.setTaggedValueText(lifeline, editing.addTaggedValueRow(lifeline), "NEW=1");

    LifelineModel_V001 reparsed = reparsedFirst(editing);
    assertEquals("hr", reparsed.taggedValues.get(0).valueChange.backup);
    assertEquals(ChangeType_V001.REMOVED, reparsed.taggedValues.get(1).change.type);
    assertEquals(ChangeType_V001.ADDED, reparsed.taggedValues.get(2).change.type);
  }

  /** Only a row which can be changed is found at a point, and only for the selected lifeline. */
  @Test
  void editableTaggedValueAt() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_TAGS);
    LifelineModel_V001 lifeline = firstLifeline(editing);
    Rectangle2D row = editing.taggedValueRowOf(lifeline, lifeline.taggedValues.get(1));
    Point2D onRow = new Point2D.Double(row.getCenterX(), row.getCenterY());

    assertSame(lifeline.taggedValues.get(1), editing.editableTaggedValueAt(onRow));
    assertNull(editing.editableTaggedValueAt(new Point2D.Double(onRow.getX(), 400)));
    editing.deselect();
    assertNull(editing.editableTaggedValueAt(onRow));
  }

  /** A removed tagged value has no row to change, and a removed lifeline can't get any change. */
  @Test
  void removedCantBeChanged() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(
      "sequencediagram {\n  lifeline A (11111111) at(100) {K=1 change(removed, blue)}\n}");
    LifelineModel_V001 lifeline = firstLifeline(editing);

    assertNull(editing.taggedValueRowOf(lifeline, lifeline.taggedValues.get(0)));

    SequenceDiagramEditing tracked = editingOf(THREE_LIFELINES);
    host.trackedChangeSet = "blue";
    LifelineModel_V001 removed = firstLifeline(tracked);
    tracked.deleteSelected();
    assertFalse(tracked.canAddTaggedValueTo(removed).can());
    assertThrows(IllegalArgumentException.class, () -> tracked.addTaggedValueRow(removed));
  }

  /** The text must be a key, or a key with an equals sign and a value, or empty. */
  @Test
  void acceptedTexts() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_TAGS);

    assertTrue(editing.acceptsTaggedValueText("K=v"));
    assertTrue(editing.acceptsTaggedValueText("flag"));
    assertTrue(editing.acceptsTaggedValueText(""));
    assertFalse(editing.acceptsTaggedValueText("K="));
    assertFalse(editing.acceptsTaggedValueText("=v"));
  }
}
