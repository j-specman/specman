package classman.diagram.sequencediagram.editor.session;

import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.sequencediagram.editor.push.SequenceModelEdits;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.OperandArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import classman.diagram.sequencediagram.render.SequenceDiagramLayouter;
import classman.diagram.sequencediagram.render.SequenceSettler;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The structure which the drop derives from the y of the moved rows. */
class StructureDerivationTest {
  private static final String LIFELINES = "lifeline A (11111111)\nlifeline B (22222222)\n";
  private static final String NESTED = LIFELINES
      + "message 11111111 -> 22222222 \"one\"\n"
      + "fragment alt { operand \"g1\" { message 22222222 -> 11111111 \"two\"\n"
      + "    fragment opt { operand { message 11111111 -> 22222222 \"three\" } } }\n"
      + "  operand \"g2\" { message 22222222 -> 11111111 \"four\" } }\n";
  private static final String BESIDE = "lifeline A (11111111)\nlifeline B (22222222)\nlifeline C (33333333)\n"
      + "lifeline D (44444444)\n";

  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());
  private final SequenceSettler settler = new SequenceSettler(layouter::laidOut);
  private SequenceDiagramModel_V001 model;
  private SequenceDiagramLayout layout;
  private SessionGeometry geometry;

  /** Parses the diagram, settles it with every distance doubled so that there is room, and takes the picture. */
  private void settled(String elements) throws Exception {
    model = new SequenceDiagramParser_V001().parse("sequencediagram {\n" + elements + "\n}");
    settler.settle(model);
    model.rows().forEach(row -> row.y = 2 * row.y);
    settler.settle(model);
    layout = layouter.laidOut(model);
    geometry = new SessionGeometry(model, layout);
  }

  private EventModel_V001 row(int index) {
    return model.rows().get(index);
  }

  private double y(int index) {
    return geometry.rowOf(row(index)).y;
  }

  private SequenceModelEdits move(int index, double y) {
    return new StructureDerivation(model, geometry).derive(Map.of(row(index), y));
  }

  /** The texts of the rows in the order of the source. */
  private List<String> order() {
    List<String> texts = new ArrayList<>();
    for (EventModel_V001 event : model.rows()) {
      texts.add(event instanceof FragmentModel_V001 fragment ? fragment.operator.name().toLowerCase() : textOf(event));
    }
    return texts;
  }

  private String textOf(EventModel_V001 event) {
    return ((MessageModel_V001) event).text;
  }

  private List<String> operandTexts(FragmentModel_V001 fragment, int operand) {
    List<String> texts = new ArrayList<>();
    for (EventModel_V001 event : fragment.operands.get(operand).events) {
      texts.add(event instanceof FragmentModel_V001 inner ? inner.operator.name().toLowerCase() : textOf(event));
    }
    return texts;
  }

  /** Nothing moved: nothing is written and the structure stays. */
  @Test
  void nothingMoved() throws Exception {
    settled(NESTED);
    List<String> before = order();

    SequenceModelEdits edits = new StructureDerivation(model, geometry).derive(Map.of());

    assertTrue(edits.isEmpty());
    assertEquals(before, order());
  }

  /** A row put at its own y stays where it is in the structure, and the diagram is still settled. */
  @Test
  void rowAtItsOwnPlace() throws Exception {
    settled(NESTED);
    List<String> before = order();

    move(2, y(2));

    assertEquals(before, order());
    assertTrue(settler.isSettled(model));
  }

  /** A message from the top level which is put between the messages of an operand goes into the operand. */
  @Test
  void intoAnOperand() throws Exception {
    settled(NESTED);
    FragmentModel_V001 alt = (FragmentModel_V001) row(1);

    move(0, (y(2) + y(3)) / 2);

    assertEquals(List.of("two", "one", "opt"), operandTexts(alt, 0));
    assertTrue(settler.isSettled(model));
  }

  /** A message of an operand which is put above the fragment goes to the top level, and its operand keeps its height. */
  @Test
  void outOfAFragment() throws Exception {
    settled(NESTED);
    FragmentModel_V001 alt = (FragmentModel_V001) row(1);
    double heightBefore = layout.areaOf(alt).operands.get(0).box.height;

    move(2, (y(0) + y(1)) / 2);

    assertEquals(List.of("one", "two", "alt", "opt", "three", "four"), order());
    assertTrue(alt.operands.get(0).height >= heightBefore);
    assertTrue(settler.isSettled(model));
  }

  /** A message of an inner fragment which is put into the other operand of the outer fragment goes there. */
  @Test
  void betweenOperands() throws Exception {
    settled(NESTED);
    FragmentModel_V001 alt = (FragmentModel_V001) row(1);
    OperandArea second = layout.areaOf(alt).operands.get(1);

    move(4, (second.contentTop + y(5)) / 2);

    assertEquals(List.of("three", "four"), operandTexts(alt, 1));
    assertTrue(settler.isSettled(model));
  }

  /** A y in the header row of an operand takes no message: nothing is written. */
  @Test
  void headerRow() throws Exception {
    settled(NESTED);
    List<String> before = order();
    double inHeader = layout.areaOf((FragmentModel_V001) row(1)).box.y + 1;

    assertThrows(IllegalArgumentException.class, () -> move(0, inHeader));

    assertEquals(before, order());
    assertEquals(y(0), row(0).y, 0.001);
  }

  /** Reverting the edits gives the structure and the y back. */
  @Test
  void revert() throws Exception {
    settled(NESTED);
    List<String> before = order();
    int yBefore = row(0).y;

    SequenceModelEdits edits = move(0, (y(2) + y(3)) / 2);
    assertFalse(edits.isEmpty());
    edits.revert();

    assertEquals(before, order());
    assertEquals(yBefore, row(0).y);
  }

  private static final String SIDE_BEFORE = BESIDE + "message 33333333 -> 44444444 \"side\"\n"
      + "fragment alt covers 11111111 22222222 { operand { message 11111111 -> 22222222 \"in1\"\n"
      + "  message 22222222 -> 11111111 \"in2\" } }\n";
  private static final String SIDE_AFTER = BESIDE
      + "fragment alt covers 11111111 22222222 { operand { message 11111111 -> 22222222 \"in1\"\n"
      + "  message 22222222 -> 11111111 \"in2\" } }\n"
      + "message 33333333 -> 44444444 \"side\"\n";

  /** A message beside a fragment which stood before it stays before it as long as it is at the height of the box. */
  @Test
  void besideStaysBefore() throws Exception {
    settled(SIDE_BEFORE);
    double middle = (layout.areaOf((FragmentModel_V001) row(1)).box.y + layout.areaOf((FragmentModel_V001) row(1)).box
        .getMaxY()) / 2;

    move(0, middle);

    assertEquals(List.of("side", "alt", "in1", "in2"), order());
  }

  /** A message beside a fragment which stood before it goes behind it when it is below the box. */
  @Test
  void besidePassesTheBoxDownwards() throws Exception {
    settled(SIDE_BEFORE);

    move(0, layout.areaOf((FragmentModel_V001) row(1)).box.getMaxY() + 20);

    assertEquals(List.of("alt", "in1", "in2", "side"), order());
  }

  /** A message beside a fragment which stood after it stays after it as long as it is at the height of the box. */
  @Test
  void besideStaysAfter() throws Exception {
    settled(SIDE_AFTER);
    double middle = (layout.areaOf((FragmentModel_V001) row(0)).box.y + layout.areaOf((FragmentModel_V001) row(0)).box
        .getMaxY()) / 2;

    move(3, middle);

    assertEquals(List.of("alt", "in1", "in2", "side"), order());
  }

  /** A message beside a fragment which stood after it goes before it when it is above the box. */
  @Test
  void besidePassesTheBoxUpwards() throws Exception {
    settled(SIDE_AFTER);

    move(3, layout.areaOf((FragmentModel_V001) row(0)).box.y - 20);

    assertEquals(List.of("side", "alt", "in1", "in2"), order());
  }

  private static final String FRAGMENT_FLOW = LIFELINES + "message 11111111 -> 22222222 \"one\"\n"
      + "fragment alt covers 11111111 22222222 { operand { message 11111111 -> 22222222 \"in1\"\n"
      + "  message 22222222 -> 11111111 \"in2\" } }\n"
      + "message 22222222 -> 11111111 \"after\"\n";

  /** Puts the fragment at its top plus the shift. */
  private SequenceModelEdits moveFragment(int index, double shift) {
    double top = layout.areaOf((FragmentModel_V001) row(index)).box.y;
    return move(index, top + shift);
  }

  /** A moved fragment takes its content along with the same distance, and the order does not change. */
  @Test
  void fragmentRidesWithItsContent() throws Exception {
    settled(FRAGMENT_FLOW);
    double distanceBefore = y(3) - y(2);
    double topBefore = layout.areaOf((FragmentModel_V001) row(1)).box.y;

    moveFragment(1, 15);

    assertEquals(List.of("one", "alt", "in1", "in2", "after"), order());
    assertEquals((int) Math.round(topBefore + 15), row(1).y);
    assertEquals((int) Math.round(y(2) + 15), row(2).y);
    assertEquals(distanceBefore, row(3).y - row(2).y, 1);
    settler.settle(model);
    assertTrue(settler.isSettled(model));
  }

  /** Moves the fragment so that its whole box is above the first message, with or without keeping the order. */
  private void moveFragmentAboveTheFirstMessage(boolean isKeepingOrder) {
    FragmentModel_V001 alt = (FragmentModel_V001) row(1);
    double wholeBoxAbove = geometry.rowOf(row(0)).frame.getMinY() - layout.areaOf(alt).box.height - 50;
    StructureDerivation derivation = new StructureDerivation(model, geometry);
    (isKeepingOrder ? derivation.keeping(OrderKeeping.ON_LIFELINES) : derivation).derive(Map.of(alt, wholeBoxAbove));
  }

  /** A fragment which moves with a group never passes a row at its lifelines, not even with the whole box. */
  @Test
  void fragmentKeepsOrderAtItsLifelines() throws Exception {
    settled(FRAGMENT_FLOW);

    moveFragmentAboveTheFirstMessage(true);

    assertEquals(List.of("one", "alt", "in1", "in2", "after"), order());
  }

  /** A fragment which is put by its y alone (a jump) goes before a row at its lifelines when the whole box is above it. */
  @Test
  void fragmentPassesRowsAtItsLifelinesWhenItIsPutByItsY() throws Exception {
    settled(FRAGMENT_FLOW);

    moveFragmentAboveTheFirstMessage(false);

    assertEquals(List.of("alt", "in1", "in2", "one", "after"), order());
  }

  /** A fragment passes a message beside it only when the whole box has passed it. */
  @Test
  void fragmentPassesBesideMessageWithTheWholeBox() throws Exception {
    settled(SIDE_BEFORE);
    FragmentModel_V001 alt = (FragmentModel_V001) row(1);
    double height = layout.areaOf(alt).box.height;

    moveFragment(1, geometry.rowOf(row(0)).frame.getMinY() - height - 1 - layout.areaOf(alt).box.y);
    assertEquals(List.of("alt", "in1", "in2", "side"), order());
  }

  /** A fragment which only touches the height of a message beside it stays on its side. */
  @Test
  void fragmentStaysBesideMessageWhileTheyOverlap() throws Exception {
    settled(SIDE_BEFORE);
    FragmentModel_V001 alt = (FragmentModel_V001) row(1);

    moveFragment(1, y(0) - 5 - layout.areaOf(alt).box.y);

    assertEquals(List.of("side", "alt", "in1", "in2"), order());
  }

  /** A nested fragment keeps its operand, however far it is moved. */
  @Test
  void nestedFragmentStaysInItsOperand() throws Exception {
    settled(NESTED);
    FragmentModel_V001 alt = (FragmentModel_V001) row(1);

    move(3, y(5) + 100);

    assertEquals(List.of("two", "opt"), operandTexts(alt, 0));
    assertEquals(List.of("four"), operandTexts(alt, 1));
  }

  /** Reverting gives the fragment and its content back. */
  @Test
  void movedFragmentIsReverted() throws Exception {
    settled(FRAGMENT_FLOW);
    int fragmentY = row(1).y;
    int contentY = row(2).y;

    SequenceModelEdits edits = moveFragment(1, 15);
    assertFalse(edits.isEmpty());
    edits.revert();

    assertEquals(fragmentY, row(1).y);
    assertEquals(contentY, row(2).y);
  }
}
