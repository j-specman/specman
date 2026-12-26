package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The stereotype of a fragment: chosen from the menu, typed into the pentagon, removed, and marked while changes are
 * tracked. */
class SequenceFragmentStereotypeEditingTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String LIFELINES = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222) at(240)\n";
  private static final String PLAIN = LIFELINES
    + "  fragment (fffffff1) y=150 alt \"tenant\" covers 11111111 22222222 {\n    operand { }\n  }\n}";
  private static final String WITH_REFERENCE = LIFELINES
    + "  fragment (fffffff1) y=150 alt <<:Entity>> \"tenant\" covers 11111111 22222222 {\n    operand { }\n  }\n}";
  private static final String WITH_FREE_TEXT = LIFELINES
    + "  fragment (fffffff1) y=150 alt <<Boundary>> \"tenant\" covers 11111111 22222222 {\n    operand { }\n  }\n}";

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editingOf(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    host.stereotypeConfigs = List.of("Entity", "Service");
    return new SequenceDiagramEditing(source, host);
  }

  private FragmentArea area(SequenceDiagramEditing editing) {
    return host.renderer().laidOut(editing.model()).fragmentAreas.get(0);
  }

  /** @return the fragment of the editing itself (not of a copy read from its source), found by selecting its pentagon */
  private FragmentModel_V001 fragmentOf(SequenceDiagramEditing editing) {
    Rectangle2D pentagon = area(editing).pentagon;
    editing.selectAt(new Point2D.Double(pentagon.getMaxX() - 2, pentagon.getCenterY()), TOLERANCE);
    assertNotNull(editing.selectedFragment());
    return editing.selectedFragment();
  }

  private static FragmentModel_V001 reparsed(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source()).fragments().get(0);
  }

  /** Typing into the blank row in the pentagon gives the fragment its stereotype as one operation, the row is none. */
  @Test
  void typedIntoBlankRow() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(PLAIN);
    FragmentModel_V001 fragment = fragmentOf(editing);

    Rectangle2D row = editing.stereotypeTextArea(fragment);

    assertNotNull(row);
    assertEquals(0, host.reportedCount());
    editing.setStereotypeText(fragment, "Boundary");
    assertEquals(1, host.reportedCount());
    assertEquals("Boundary", reparsed(editing).stereotype);
    assertEquals("tenant", reparsed(editing).text);
  }

  /** The blank row stands in the pentagon before the text, and an empty one goes away without a trace. */
  @Test
  void blankRowStandsBeforeTheTextAndGoesAway() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(PLAIN);
    FragmentModel_V001 fragment = fragmentOf(editing);
    double textLeft = area(editing).labelTextArea.x;

    Rectangle2D row = editing.stereotypeTextArea(fragment);

    assertTrue(row.getMaxX() < area(editing).labelTextArea.x);
    assertTrue(row.getMinX() > area(editing).pentagon.x);
    assertTrue(area(editing).labelTextArea.x > textLeft);
    editing.setStereotypeText(fragment, "");
    assertEquals(0, host.reportedCount());
    assertNull(fragment.stereotype);
  }

  /** The row for free text replaces a reference until it is done with, and the reference comes back if it is dropped. */
  @Test
  void referenceComesBackWhenRowIsDropped() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_REFERENCE);
    FragmentModel_V001 fragment = fragmentOf(editing);
    assertEquals("Entity", editing.stereotypeConfigOf(fragment));

    editing.stereotypeTextArea(fragment);
    assertEquals("", fragment.stereotype);
    editing.discardPendingStereotype();

    assertEquals("Entity", editing.stereotypeConfigOf(fragment));
    assertEquals(0, host.reportedCount());
  }

  /** Choosing a configuration replaces the stereotype with a reference, and removing takes it away. */
  @Test
  void configChosenAndRemoved() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_FREE_TEXT);
    FragmentModel_V001 fragment = fragmentOf(editing);
    assertTrue(editing.hasFreeTextStereotype(fragment));

    editing.setStereotypeConfig(fragment, "Service");
    assertEquals("Service", editing.stereotypeConfigOf(fragment));
    assertEquals(":Service", reparsed(editing).stereotype);

    editing.removeStereotype(fragment);
    assertNull(reparsed(editing).stereotype);
    assertEquals(2, host.reportedCount());
    assertFalse(editing.canRemoveStereotypeOf(fragment).can());
  }

  /** While changes are tracked, a new stereotype is marked as added, a removed one stays marked as removed. */
  @Test
  void markedWhileTracked() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(PLAIN);
    host.trackedChangeSet = "blue";
    FragmentModel_V001 fragment = fragmentOf(editing);

    editing.setStereotypeConfig(fragment, "Entity");
    assertEquals(ChangeType_V001.ADDED, reparsed(editing).stereotypeElementChange.type);

    editing.setStereotypeConfig(fragment, "Service");
    assertEquals(":Service", reparsed(editing).stereotype);
    assertEquals(ChangeType_V001.ADDED, reparsed(editing).stereotypeElementChange.type);
  }

  @Test
  void removedWhileTracked() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WITH_FREE_TEXT);
    host.trackedChangeSet = "blue";
    FragmentModel_V001 fragment = fragmentOf(editing);

    editing.removeStereotype(fragment);

    assertEquals("Boundary", reparsed(editing).stereotype);
    assertEquals(ChangeType_V001.REMOVED, reparsed(editing).stereotypeElementChange.type);
    assertFalse(editing.canRemoveStereotypeOf(fragment).can());
  }

  /** A removed fragment can't get a stereotype. */
  @Test
  void removedFragmentCanNot() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(LIFELINES
      + "  fragment (fffffff1) change(removed, blue) y=150 alt covers 11111111 22222222 {\n"
      + "    operand change(removed, blue) { }\n  }\n}");
    FragmentModel_V001 fragment = fragmentOf(editing);

    assertFalse(editing.canChangeStereotypeOf(fragment).can());
  }

  /** A double click on the free text stereotype in the pentagon types it; on a reference nothing is typed, and the text
   * of the fragment is typed where it stands. */
  @Test
  void doubleClickTargets() throws SequenceDiagramParseException {
    SequenceDiagramEditing free = editingOf(WITH_FREE_TEXT);
    FragmentArea freeArea = area(free);
    Point2D onRow = new Point2D.Double(freeArea.stereotypeRow.getCenterX(), freeArea.stereotypeRow.getCenterY());
    Point2D onText = new Point2D.Double(freeArea.labelTextArea.getCenterX(), freeArea.labelTextArea.getCenterY());

    FragmentTextTarget rowTarget = free.editableFragmentTextAt(onRow);
    FragmentTextTarget textTarget = free.editableFragmentTextAt(onText);

    assertTrue(rowTarget.isStereotype());
    assertFalse(textTarget.isStereotype());
    assertEquals("tenant", free.textOf(textTarget));
    SequenceDiagramEditing reference = editingOf(WITH_REFERENCE);
    FragmentArea referenceArea = area(reference);
    assertNull(reference.editableFragmentTextAt(
      new Point2D.Double(referenceArea.stereotypeRow.getCenterX(), referenceArea.stereotypeRow.getCenterY())));
  }
}
