package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.SelectionMarks;
import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tool for a fragment: the box is pulled open in free room, stops at what is in its way, and covers the lifelines
 * whose middle it holds (rule 17 of the editor specification). */
class SequenceFragmentToolTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String LIFELINES = "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n"
    + "  lifeline C (33333333) at(380)\n  lifeline D (44444444) at(520)\n";
  private static final String FREE_BAND = "sequencediagram {\n" + LIFELINES
    + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"first\"\n"
    + "  message (aaaaaaa2) y=400 33333333 -> 44444444 \"last\"\n}";
  private static final String EMPTY_OPERAND = "sequencediagram {\n" + LIFELINES
    + "  fragment (fffffff1) alt covers 11111111 22222222 33333333 {\n"
    + "    operand (00000001) height=300 \"x\" {\n    }\n  }\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(FREE_BAND);
  private final SequenceDiagramEditing editing = editingOn(FREE_BAND, host);

  private static SequenceDiagramEditing editingOn(String source, RecordingSequenceEditorHost host) {
    try {
      return new SequenceDiagramEditing(source, host);
    }
    catch (SequenceDiagramParseException cannotHappen) {
      throw new IllegalStateException(cannotHappen);
    }
  }

  private SequenceDiagramModel_V001 parsed() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private SequenceDiagramLayout layout() throws SequenceDiagramParseException {
    return host.renderer().laidOut(parsed());
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private void draw(FragmentOperator_V001 operator, Point2D from, Point2D to) {
    editing.toggleFragmentTool(operator);
    editing.startDrawing(from, TOLERANCE);
    editing.dragTo(to);
    editing.endDrag();
  }

  private FragmentModel_V001 onlyFragment() throws SequenceDiagramParseException {
    List<FragmentModel_V001> fragments = parsed().elements.stream().filter(FragmentModel_V001.class::isInstance)
      .map(FragmentModel_V001.class::cast).toList();
    assertEquals(1, fragments.size());
    return fragments.get(0);
  }

  /** The box can start right below the arrow of a message, where its short bar reaches: bars are no obstacle, they run
   * through the box. */
  @Test
  void boxCanStartWhereABarReaches() throws SequenceDiagramParseException {
    String withBars = "sequencediagram {\n" + LIFELINES
      + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"first\"\n"
      + "  message (aaaaaaa2) y=400 33333333 -> 44444444 \"last\"\n"
      + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa1 extend=150\n"
      + "  activation (bbbbbbb2) 11111111 from aaaaaaa1 to aaaaaaa1 extend=150\n}";
    RecordingSequenceEditorHost barHost = new RecordingSequenceEditorHost(withBars);
    SequenceDiagramEditing barEditing = editingOn(withBars, barHost);
    double arrowY = barHost.renderer().laidOut(barEditing.model()).messageAreas.get(0).arrowY;
    double pressY = arrowY + FragmentArea.TOP_GAP + 3;

    barEditing.toggleFragmentTool(FragmentOperator_V001.ALT);
    barEditing.startDrawing(at(60, pressY), TOLERANCE);
    barEditing.dragTo(at(300, pressY + 120));
    barEditing.endDrag();

    List<FragmentModel_V001> fragments = barEditing.model().fragments();
    assertEquals(1, fragments.size());
    assertEquals(List.of("11111111", "22222222"), fragments.get(0).coveredLifelineIds);
    assertEquals(Math.ceil(pressY), fragments.get(0).y, 1);
  }

  /** The box drawn between two messages makes a fragment which covers the lifelines it holds, in the place of its y. */
  @Test
  void boxInFreeRoomMakesFragment() throws SequenceDiagramParseException {
    draw(FragmentOperator_V001.ALT, at(60, 180), at(300, 300));

    FragmentModel_V001 fragment = onlyFragment();
    assertEquals(FragmentOperator_V001.ALT, fragment.operator);
    assertEquals(List.of("11111111", "22222222"), fragment.coveredLifelineIds);
    assertEquals(180, fragment.y);
    assertEquals(2, fragment.operands.size());
    assertEquals(120, fragment.operands.stream().mapToInt(operand -> operand.height).sum());
    assertEquals(40, fragment.leftReach);
    assertFalse(editing.isToolArmed());
    assertEquals(1, host.reportedCount());
    FragmentArea area = layout().fragmentAreas.get(0);
    assertEquals(180, area.box.y, 1);
    assertEquals(300, area.box.getMaxY(), 1);
    assertEquals(60, area.box.x, 1);
  }

  /** A group is drawn like the other fragments and starts with one operand. */
  @Test
  void groupStartsWithOneOperand() throws SequenceDiagramParseException {
    draw(FragmentOperator_V001.GROUP, at(60, 180), at(300, 300));

    FragmentModel_V001 fragment = onlyFragment();
    assertEquals(FragmentOperator_V001.GROUP, fragment.operator);
    assertEquals(1, fragment.operands.size());
  }

  /** A group can be drawn as flat as its header row. */
  @Test
  void groupCanBeDrawnAsFlatAsItsHeader() throws SequenceDiagramParseException {
    double header = host.renderer().fragmentSizes().headerRowHeight();

    draw(FragmentOperator_V001.GROUP, at(60, 180), at(300, 180 + header + 1));

    assertEquals(1, host.reportedCount());
    FragmentArea area = layout().fragmentAreas.get(0);
    assertEquals(area.pentagon.getMaxY(), area.box.getMaxY(), 1.5);
  }

  /** A box which is lower than the operands of the fragment need makes the fragment anyway: it gets its least height,
   * and the operands have no height of their own which the box would have to give them. */
  @Test
  void lowBoxMakesFragmentOfItsLeastHeight() throws SequenceDiagramParseException {
    double least = 2 * host.renderer().fragmentSizes().minOperandHeight(FragmentOperator_V001.ALT);

    draw(FragmentOperator_V001.ALT, at(60, 180), at(300, 190));

    assertEquals(1, host.reportedCount());
    assertTrue(onlyFragment().operands.stream().allMatch(operand -> operand.height == null));
    FragmentArea area = layout().fragmentAreas.get(0);
    assertEquals(180, area.box.y, 1);
    assertEquals(least, area.box.height, 1);
  }

  /** In a gap between two messages which is lower than the fragment needs, a low box is enough: what stands below it
   * moves down together, so that the distances below stay what they were. */
  @Test
  void lowBoxInTightGapPushesWhatIsBelow() throws SequenceDiagramParseException {
    String tight = "sequencediagram {\n" + LIFELINES
      + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"first\"\n"
      + "  message (aaaaaaa2) y=165 11111111 -> 22222222 \"second\"\n"
      + "  message (aaaaaaa3) y=225 33333333 -> 44444444 \"third\"\n}";
    RecordingSequenceEditorHost tightHost = new RecordingSequenceEditorHost(tight);
    SequenceDiagramEditing tightEditing = editingOn(tight, tightHost);
    List<MessageArea> before = tightHost.renderer().laidOut(tightEditing.model()).messageAreas;
    double distanceBetweenLast = before.get(2).arrowY - before.get(1).arrowY;

    tightEditing.toggleFragmentTool(FragmentOperator_V001.ALT);
    tightEditing.startDrawing(at(60, 130), TOLERANCE);
    tightEditing.dragTo(at(300, 138));
    assertEquals(138, tightEditing.selectionMarks().rubberBand.getMaxY(), 0.5);
    tightEditing.endDrag();

    assertEquals(1, tightEditing.model().fragments().size());
    SequenceDiagramLayout after = tightHost.renderer().laidOut(tightEditing.model());
    FragmentArea area = after.fragmentAreas.get(0);
    assertTrue(after.messageAreas.get(1).textArea.y >= area.box.getMaxY(), "The second message is below the fragment");
    assertEquals(before.get(0).arrowY, after.messageAreas.get(0).arrowY, 0.5);
    assertEquals(distanceBetweenLast, after.messageAreas.get(2).arrowY - after.messageAreas.get(1).arrowY, 0.5);
  }

  /** A press which is let go without pulling the box open makes no fragment. */
  @Test
  void boxWithoutHeightMakesNothing() throws SequenceDiagramParseException {
    editing.toggleFragmentTool(FragmentOperator_V001.ALT);
    editing.startDrawing(at(60, 180), TOLERANCE);
    editing.dragTo(at(300, 180));

    assertTrue(editing.isDropForbidden());
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertEquals(FragmentOperator_V001.ALT, editing.armedFragmentOperator());
  }

  /** A group which took nothing in gets no height of the drawn box, only its least height: it is a band at once. */
  @Test
  void emptyGroupBecomesABandAtOnce() throws SequenceDiagramParseException {
    draw(FragmentOperator_V001.GROUP, at(60, 180), at(300, 300));

    FragmentModel_V001 fragment = onlyFragment();
    assertNull(fragment.operands.get(0).height);
    FragmentArea area = layout().fragmentAreas.get(0);
    assertEquals(180, area.box.y, 1);
    assertEquals(area.pentagon.getMaxY(), area.box.getMaxY(), 1);
  }

  /** A box which is no wider than the layout makes it anyway has no side of its own. */
  @Test
  void sideAtTheInsetIsNotWritten() throws SequenceDiagramParseException {
    draw(FragmentOperator_V001.LOOP, at(100 - FragmentArea.INSET, 180), at(240 + FragmentArea.INSET, 300));

    FragmentModel_V001 fragment = onlyFragment();
    assertNull(fragment.leftReach);
    assertNull(fragment.rightReach);
    assertEquals(1, fragment.operands.size());
  }

  /** While changes are tracked the new fragment is marked as added, and so are its operands: they are new as well, so the
   * whole area of the fragment shows the color of the change set, the background of a style only the pentagon. */
  @Test
  void trackedFragmentIsMarkedAdded() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";

    draw(FragmentOperator_V001.ALT, at(60, 180), at(300, 300));

    FragmentModel_V001 fragment = onlyFragment();
    assertEquals(ChangeType_V001.ADDED, fragment.change.type);
    assertEquals(2, fragment.operands.size());
    for (OperandModel_V001 operand : fragment.operands) {
      assertEquals(ChangeType_V001.ADDED, operand.change.type);
      assertEquals("yellow", operand.change.changeSet);
    }
  }

  /** The box stops above a message in its way, though the mouse goes on. */
  @Test
  void boxStopsAboveMessageBelow() throws SequenceDiagramParseException {
    MessageArea last = layout().messageAreas.get(1);

    draw(FragmentOperator_V001.OPT, at(60, 180), at(450, 600));

    FragmentArea area = layout().fragmentAreas.get(0);
    assertTrue(area.box.getMaxY() < last.textArea.y, "The box ends above the text of the message");
    assertEquals(List.of("11111111", "22222222", "33333333"), onlyFragment().coveredLifelineIds);
  }

  /** A box which holds no lifeline makes no fragment. */
  @Test
  void boxWithoutLifelineMakesNothing() throws SequenceDiagramParseException {
    editing.toggleFragmentTool(FragmentOperator_V001.OPT);
    editing.startDrawing(at(20, 180), TOLERANCE);
    editing.dragTo(at(60, 300));

    assertTrue(editing.isDropForbidden());
    editing.endDrag();

    assertEquals(0, host.reportedCount());
  }

  /** A press on an arrow starts no fragment. */
  @Test
  void pressOnMessageStartsNothing() throws SequenceDiagramParseException {
    MessageArea first = layout().messageAreas.get(0);
    editing.toggleFragmentTool(FragmentOperator_V001.OPT);
    editing.startDrawing(at((first.fromX + first.toX) / 2, first.arrowY), TOLERANCE);
    editing.dragTo(at(300, 300));

    assertNull(editing.selectionMarks().rubberBand);
    editing.endDrag();
    assertEquals(0, host.reportedCount());
  }

  /** While the box is pulled open it is shown, with a frame around the heads of the lifelines it covers. */
  @Test
  void dragShowsBoxAndCoveredHeads() throws SequenceDiagramParseException {
    editing.toggleFragmentTool(FragmentOperator_V001.OPT);
    editing.startDrawing(at(60, 180), TOLERANCE);
    editing.dragTo(at(300, 300));

    SelectionMarks marks = editing.selectionMarks();

    assertNotNull(marks.rubberBand);
    assertEquals(2, marks.frames.size());
  }

  /** The press chooses the operand of a fragment, the box goes into it as a fragment inside of it. */
  @Test
  void boxInOperandMakesNestedFragment() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost nestedHost = new RecordingSequenceEditorHost(EMPTY_OPERAND);
    SequenceDiagramEditing nested = editingOn(EMPTY_OPERAND, nestedHost);
    FragmentArea outer = nestedHost.renderer().laidOut(new SequenceDiagramParser_V001().parse(EMPTY_OPERAND))
      .fragmentAreas.get(0);
    double top = outer.operands.get(0).contentTop;

    nested.toggleFragmentTool(FragmentOperator_V001.OPT);
    nested.startDrawing(at(240, top + 60), TOLERANCE);
    nested.dragTo(at(300, top + 160));
    nested.endDrag();

    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(nested.source());
    FragmentModel_V001 outerModel = model.elements.stream().filter(FragmentModel_V001.class::isInstance)
      .map(FragmentModel_V001.class::cast).findFirst().orElseThrow();
    assertEquals(1, outerModel.operands.get(0).events.size());
    FragmentModel_V001 inner = (FragmentModel_V001) outerModel.operands.get(0).events.get(0);
    assertEquals(FragmentOperator_V001.OPT, inner.operator);
    assertEquals(outer.box, nestedHost.renderer().laidOut(model).fragmentAreas.get(0).box);
  }

  /** The layout puts what follows a fragment below it, so a box can't be drawn beside one: the press starts nothing. */
  @Test
  void pressBesideFragmentStartsNothing() throws SequenceDiagramParseException {
    String beside = "sequencediagram {\n" + LIFELINES
      + "  fragment (fffffff1) y=200 alt covers 11111111 22222222 {\n"
      + "    operand (00000001) height=200 \"x\" {\n    }\n  }\n}";
    RecordingSequenceEditorHost besideHost = new RecordingSequenceEditorHost(beside);
    SequenceDiagramEditing besideEditing = editingOn(beside, besideHost);

    besideEditing.toggleFragmentTool(FragmentOperator_V001.OPT);
    besideEditing.startDrawing(at(340, 260), TOLERANCE);
    besideEditing.dragTo(at(560, 340));
    besideEditing.endDrag();

    assertEquals(0, besideHost.reportedCount());
  }

  /** A side which would stand closer than an inset to a lifeline which it doesn't take in is held back to that distance,
   * and what is written is what the layout makes of it. */
  @Test
  void sideKeepsAnInsetFromLifelineLeftOut() throws SequenceDiagramParseException {
    draw(FragmentOperator_V001.OPT, at(60, 180), at(380 - FragmentArea.INSET / 2, 300));

    FragmentArea area = layout().fragmentAreas.get(0);
    assertEquals(List.of("11111111", "22222222"), onlyFragment().coveredLifelineIds);
    assertEquals(380 - FragmentArea.INSET, area.box.getMaxX(), 1);
  }

  /** In the header row of an operand nothing is drawn. */
  @Test
  void pressInHeaderRowStartsNothing() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost nestedHost = new RecordingSequenceEditorHost(EMPTY_OPERAND);
    SequenceDiagramEditing nested = editingOn(EMPTY_OPERAND, nestedHost);
    FragmentArea outer = nestedHost.renderer().laidOut(new SequenceDiagramParser_V001().parse(EMPTY_OPERAND))
      .fragmentAreas.get(0);

    nested.toggleFragmentTool(FragmentOperator_V001.OPT);
    nested.startDrawing(at(240, outer.box.y + 5), TOLERANCE);
    nested.dragTo(at(300, outer.box.y + 100));
    nested.endDrag();

    assertEquals(0, nestedHost.reportedCount());
  }
}
