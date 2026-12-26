package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.Can;
import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.SequenceSettler;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The operands of a fragment: add one, remove one, and let two change places (the menu of the fragment). */
class SequenceFragmentOperandTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String LIFELINES = "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n";
  private static final String TWO_OPERANDS = "sequencediagram {\n" + LIFELINES
    + "  fragment (fffffff1) y=150 alt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=120 \"one\" {\n      message (aaaaaaa1) 11111111 -> 22222222 \"in1\"\n    }\n"
    + "    operand (00000002) height=120 \"two\" {\n      message (aaaaaaa2) 11111111 -> 22222222 \"in2\"\n    }\n  }\n"
    + "  message (aaaaaaa3) y=500 11111111 -> 22222222 \"last\"\n}";
  private static final String ONE_OPERAND = "sequencediagram {\n" + LIFELINES
    + "  fragment (fffffff1) y=150 opt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=120 {\n    }\n  }\n}";
  private static final String BAR_ACROSS = "sequencediagram {\n" + LIFELINES
    + "  fragment (fffffff1) y=150 alt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=120 {\n"
    + "      message (aaaaaaa1) 11111111 -> 22222222 \"in1\" arrives(bbbbbbb1)\n    }\n"
    + "    operand (00000002) height=120 {\n"
    + "      message (aaaaaaa2) 11111111 -> 22222222 \"in2\" arrives(bbbbbbb1)\n    }\n  }\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n}";

  private final String source;
  private final RecordingSequenceEditorHost host;
  private final SequenceDiagramEditing editing;

  SequenceFragmentOperandTest() throws SequenceDiagramParseException {
    this.source = TWO_OPERANDS;
    this.host = new RecordingSequenceEditorHost(source);
    this.editing = new SequenceDiagramEditing(source, host);
  }

  private static SequenceDiagramEditing editingOn(String source, RecordingSequenceEditorHost host) {
    try {
      return new SequenceDiagramEditing(source, host);
    }
    catch (SequenceDiagramParseException cannotHappen) {
      throw new IllegalStateException(cannotHappen);
    }
  }

  private SequenceDiagramModel_V001 parsed(SequenceDiagramEditing of) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(of.source());
  }

  private FragmentModel_V001 fragment(SequenceDiagramEditing of) throws SequenceDiagramParseException {
    return parsed(of).fragments().get(0);
  }

  private double arrowY(SequenceDiagramEditing of, RecordingSequenceEditorHost ofHost, String text)
    throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parsed(of);
    MessageModel_V001 message = model.messages().stream().filter(candidate -> text.equals(candidate.text))
      .findFirst().orElseThrow();
    return ofHost.renderer().laidOut(model).areaOf(message).arrowY;
  }

  /** @return the fragment of the editing, which a press on its border has selected: the editing knows its own model */
  private FragmentModel_V001 selected(SequenceDiagramEditing of, RecordingSequenceEditorHost ofHost)
    throws SequenceDiagramParseException {
    FragmentArea area = ofHost.renderer().laidOut(parsed(of)).fragmentAreas.get(0);
    of.selectAt(new Point2D.Double(area.box.x, area.box.getCenterY()), 4);
    return of.selectedFragment();
  }

  /** @return the operand of the selected fragment which the editing finds at the height in the box */
  private OperandModel_V001 operandAt(SequenceDiagramEditing of, RecordingSequenceEditorHost ofHost, boolean isFirst)
    throws SequenceDiagramParseException {
    FragmentModel_V001 fragment = selected(of, ofHost);
    FragmentArea area = ofHost.renderer().laidOut(parsed(of)).fragmentAreas.get(0);
    double y = isFirst ? area.operands.get(0).box.getCenterY() : area.box.getMaxY() - 5;
    return of.operandAt(fragment, new Point2D.Double(area.box.getCenterX(), y));
  }

  /** A new operand comes behind the last one, without a guard, and the box grows. */
  @Test
  void addAppendsOperand() throws SequenceDiagramParseException {
    double bottomBefore = host.renderer().laidOut(parsed(editing)).fragmentAreas.get(0).box.getMaxY();

    editing.addOperand(selected(editing, host));

    FragmentModel_V001 fragment = fragment(editing);
    assertEquals(3, fragment.operands.size());
    assertNull(fragment.operands.get(2).guard);
    assertNotNull(fragment.operands.get(2).id);
    assertTrue(host.renderer().laidOut(parsed(editing)).fragmentAreas.get(0).box.getMaxY() > bottomBefore);
    assertEquals(1, host.reportedCount());
  }

  /** A group only frames what belongs together: it gets no second operand. */
  @Test
  void groupGetsNoSecondOperand() throws SequenceDiagramParseException {
    String group = ONE_OPERAND.replace(" opt ", " group ");
    RecordingSequenceEditorHost groupHost = new RecordingSequenceEditorHost(group);
    SequenceDiagramEditing groupEditing = editingOn(group, groupHost);
    FragmentModel_V001 fragment = selected(groupEditing, groupHost);

    assertFalse(groupEditing.canAddOperand(fragment).can());
    groupEditing.addOperand(fragment);

    assertEquals(1, fragment(groupEditing).operands.size());
    assertEquals(0, groupHost.reportedCount());
  }

  /** While changes are tracked the new operand is marked as added. */
  @Test
  void trackedAddIsMarked() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";

    editing.addOperand(selected(editing, host));

    assertEquals(ChangeType_V001.ADDED, fragment(editing).operands.get(2).change.type);
  }

  /** Removing an operand takes what is inside, and what is left stays where it is. */
  @Test
  void removeTakesContentAndKeepsTheRest() throws SequenceDiagramParseException {
    double firstBefore = arrowY(editing, host, "in1");
    double lastBefore = arrowY(editing, host, "last");

    editing.removeOperand(selected(editing, host), operandAt(editing, host, false));

    assertEquals(1, fragment(editing).operands.size());
    assertEquals(List.of("in1", "last"), parsed(editing).messages().stream().map(message -> message.text).toList());
    assertEquals(firstBefore, arrowY(editing, host, "in1"), 1);
    assertEquals(lastBefore, arrowY(editing, host, "last"), 1);
  }

  /** While changes are tracked the operand is marked as removed and stays. */
  @Test
  void trackedRemoveIsMarked() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";

    editing.removeOperand(selected(editing, host), operandAt(editing, host, false));

    assertEquals(2, fragment(editing).operands.size());
    assertEquals(ChangeType_V001.REMOVED, fragment(editing).operands.get(1).change.type);
  }

  /** The last operand of a fragment can't be removed. */
  @Test
  void onlyOperandStays() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost oneHost = new RecordingSequenceEditorHost(ONE_OPERAND);
    SequenceDiagramEditing one = editingOn(ONE_OPERAND, oneHost);

    FragmentModel_V001 fragment = selected(one, oneHost);
    Can can = one.canRemoveOperand(fragment, fragment.operands.get(0));

    assertFalse(can.can());
    assertFalse(can.whyNot().isEmpty());
  }

  /** Two operands change places with their content, and the order of the messages follows. */
  @Test
  void movingDownSwapsOperands() throws SequenceDiagramParseException {
    OperandModel_V001 first = operandAt(editing, host, true);

    editing.moveOperand(selected(editing, host), first, false);

    FragmentModel_V001 fragment = fragment(editing);
    assertEquals(List.of("two", "one"), fragment.operands.stream().map(operand -> operand.guard).toList());
    assertTrue(arrowY(editing, host, "in2") < arrowY(editing, host, "in1"));
    assertEquals(500, arrowY(editing, host, "last"), 1);
  }

  /** What has a y of its own inside moves with its operand. */
  @Test
  void contentWithYMovesWithItsOperand() throws SequenceDiagramParseException {
    String withY = TWO_OPERANDS.replace("(aaaaaaa2) 11111111", "(aaaaaaa2) y=330 11111111");
    RecordingSequenceEditorHost yHost = new RecordingSequenceEditorHost(withY);
    SequenceDiagramEditing withYEditing = editingOn(withY, yHost);

    withYEditing.moveOperand(selected(withYEditing, yHost), operandAt(withYEditing, yHost, true), false);

    assertTrue(arrowY(withYEditing, yHost, "in2") < arrowY(withYEditing, yHost, "in1"));
  }

  /** The new operand grows the box over what is right below it: that moves down together, and the diagram stays settled. */
  @Test
  void addPushesWhatTheBoxGrowsOver() throws SequenceDiagramParseException {
    String tight = TWO_OPERANDS.replace("y=500", "y=400");
    RecordingSequenceEditorHost tightHost = new RecordingSequenceEditorHost(tight);
    SequenceDiagramEditing tightEditing = editingOn(tight, tightHost);
    double before = arrowY(tightEditing, tightHost, "last");

    tightEditing.addOperand(selected(tightEditing, tightHost));

    FragmentArea area = tightHost.renderer().laidOut(parsed(tightEditing)).fragmentAreas.get(0);
    assertTrue(arrowY(tightEditing, tightHost, "last") > Math.max(before, area.box.getMaxY()));
    assertTrue(new SequenceSettler(diagram -> tightHost.renderer().laidOut(diagram)).isSettled(tightEditing.model()));
  }

  /** A fragment inside of an operand changes places with it, together with its content. */
  @Test
  void nestedFragmentMovesWithItsOperand() throws SequenceDiagramParseException {
    String nested = "sequencediagram {\n" + LIFELINES
      + "  fragment (fffffff1) y=150 alt covers 11111111 22222222 {\n"
      + "    operand (00000001) height=200 \"one\" {\n"
      + "      fragment (fffffff2) y=200 opt covers 11111111 22222222 {\n"
      + "        operand (00000003) {\n"
      + "          message (aaaaaaa1) y=290 11111111 -> 22222222 \"inner\"\n        }\n      }\n    }\n"
      + "    operand (00000002) height=120 \"two\" {\n      message (aaaaaaa2) 11111111 -> 22222222 \"in2\"\n    }\n  }\n}";
    RecordingSequenceEditorHost nestedHost = new RecordingSequenceEditorHost(nested);
    SequenceDiagramEditing nestedEditing = editingOn(nested, nestedHost);
    double before = arrowY(nestedEditing, nestedHost, "inner");
    double distanceBefore = before - innerTop(nestedEditing, nestedHost);

    nestedEditing.moveOperand(selected(nestedEditing, nestedHost), operandAt(nestedEditing, nestedHost, true), false);

    assertTrue(arrowY(nestedEditing, nestedHost, "in2") < arrowY(nestedEditing, nestedHost, "inner"));
    assertTrue(arrowY(nestedEditing, nestedHost, "inner") > before);
    assertEquals(distanceBefore, arrowY(nestedEditing, nestedHost, "inner") - innerTop(nestedEditing, nestedHost), 1);
    assertTrue(new SequenceSettler(diagram -> nestedHost.renderer().laidOut(diagram)).isSettled(nestedEditing.model()));
  }

  private double innerTop(SequenceDiagramEditing of, RecordingSequenceEditorHost ofHost)
    throws SequenceDiagramParseException {
    return ofHost.renderer().laidOut(parsed(of)).fragmentAreas.stream()
      .filter(area -> "fffffff2".equals(area.fragment.id)).findFirst().orElseThrow().box.y;
  }

  /** The first operand can't go up, the last can't go down. */
  @Test
  void firstCantGoUpLastCantGoDown() throws SequenceDiagramParseException {
    FragmentModel_V001 fragment = selected(editing, host);

    assertFalse(editing.canMoveOperand(fragment, fragment.operands.get(0), true).can());
    assertFalse(editing.canMoveOperand(fragment, fragment.operands.get(1), false).can());
    assertTrue(editing.canMoveOperand(fragment, fragment.operands.get(0), false).can());
  }

  /** A bar which runs from one operand to the other would run backwards: the operands don't change places. */
  @Test
  void barAcrossStopsTheSwap() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost barHost = new RecordingSequenceEditorHost(BAR_ACROSS);
    SequenceDiagramEditing bar = editingOn(BAR_ACROSS, barHost);

    FragmentModel_V001 fragment = selected(bar, barHost);
    Can can = bar.canMoveOperand(fragment, fragment.operands.get(0), false);

    assertFalse(can.can());
    assertFalse(can.whyNot().isEmpty());
  }
}
