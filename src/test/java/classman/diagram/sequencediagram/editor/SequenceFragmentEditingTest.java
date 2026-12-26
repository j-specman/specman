package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.SelectionMarks;
import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.OperandArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A fragment in the editor: selecting it at its border or pentagon, deleting it, changing its operator, and typing the
 * guards of its operands and its free text. */
class SequenceFragmentEditingTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n"
    + "  fragment (fffffff1) y=150 alt \"txt\" covers 11111111 22222222 {\n"
    + "    operand (00000001) height=120 \"ok\" {\n      message (aaaaaaa1) 11111111 -> 22222222 \"in\"\n    }\n"
    + "    operand (00000002) height=120 {\n    }\n  }\n"
    + "  message (aaaaaaa2) y=500 11111111 -> 22222222 \"after\"\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private final SequenceDiagramEditing editing = newEditing();

  private SequenceDiagramEditing newEditing() {
    try {
      return new SequenceDiagramEditing(SOURCE, host);
    }
    catch (SequenceDiagramParseException cannotHappen) {
      throw new IllegalStateException(cannotHappen);
    }
  }

  private SequenceDiagramModel_V001 parsed() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private FragmentArea area() throws SequenceDiagramParseException {
    return host.renderer().laidOut(parsed()).fragmentAreas.get(0);
  }

  private FragmentModel_V001 fragment() throws SequenceDiagramParseException {
    return parsed().elements.stream().filter(FragmentModel_V001.class::isInstance)
      .map(FragmentModel_V001.class::cast).findFirst().orElse(null);
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private void select(double x, double y) {
    editing.selectAt(at(x, y), TOLERANCE);
  }

  /** A press on the left side of the box selects the fragment, and the selection is a frame around the box. */
  @Test
  void borderSelects() throws SequenceDiagramParseException {
    FragmentArea area = area();

    select(area.box.x, area.box.getCenterY());

    assertNotNull(editing.selectedFragment());
    SelectionMarks marks = editing.selectionMarks();
    assertEquals(List.of(area.box), marks.frames);
  }

  /** The pentagon selects too. */
  @Test
  void pentagonSelects() throws SequenceDiagramParseException {
    FragmentArea area = area();

    select(area.pentagon.getCenterX(), area.pentagon.getCenterY());

    assertNotNull(editing.selectedFragment());
  }

  /** Inside of the box, away from messages and the border, a press selects nothing. */
  @Test
  void insideSelectsNothing() throws SequenceDiagramParseException {
    FragmentArea area = area();
    OperandArea second = area.operands.get(1);

    select(second.box.getCenterX(), second.box.getCenterY());

    assertNull(editing.selectedFragment());
    assertFalse(editing.hasSelection());
  }

  /** Delete takes the fragment with the messages inside, and nothing else. */
  @Test
  void deleteTakesContent() throws SequenceDiagramParseException {
    FragmentArea area = area();
    select(area.box.x, area.box.getCenterY());

    editing.deleteSelected();

    SequenceDiagramModel_V001 model = parsed();
    assertNull(fragment());
    assertEquals(List.of("after"), model.messages().stream().map(message -> message.text).toList());
    assertFalse(editing.hasSelection());
  }

  /** While changes are tracked the fragment is marked as removed and stays. */
  @Test
  void trackedDeleteMarksRemoved() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    FragmentArea area = area();
    select(area.box.x, area.box.getCenterY());

    editing.deleteSelected();

    assertEquals(ChangeType_V001.REMOVED, fragment().change.type);
  }

  /** The operator is changed in one operation, without a mark. */
  @Test
  void operatorChanges() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    FragmentArea area = area();
    select(area.box.x, area.box.getCenterY());

    editing.setOperator(editing.selectedFragment(), FragmentOperator_V001.LOOP);

    assertEquals(FragmentOperator_V001.LOOP, fragment().operator);
    assertNull(fragment().change);
    assertEquals(1, host.reportedCount());
  }

  /** The guard of the second operand, which has none, is typed in its header row. */
  @Test
  void guardOfOperandWithoutOneIsTyped() throws SequenceDiagramParseException {
    OperandArea second = area().operands.get(1);

    FragmentTextTarget target = editing.editableFragmentTextAt(at(second.box.x + 40, second.box.y + 5));
    editing.setText(target, "else");

    assertTrue(target.isGuard());
    assertEquals("else", fragment().operands.get(1).guard);
    assertEquals(1, host.reportedCount());
  }

  /** The guard of the first operand starts with what it is. The empty text removes it. */
  @Test
  void guardIsChangedAndRemoved() throws SequenceDiagramParseException {
    OperandArea first = area().operands.get(0);
    FragmentTextTarget target = editing.editableFragmentTextAt(at(first.box.getMaxX() - 10, first.box.y + 5));

    assertEquals("ok", editing.textOf(target));
    editing.setText(target, "");

    assertNull(fragment().operands.get(0).guard);
  }

  /** The same text changes nothing and reports nothing. */
  @Test
  void sameTextIsNoOperation() throws SequenceDiagramParseException {
    OperandArea first = area().operands.get(0);
    FragmentTextTarget target = editing.editableFragmentTextAt(at(first.box.getMaxX() - 10, first.box.y + 5));

    editing.setText(target, "ok");

    assertEquals(0, host.reportedCount());
  }

  /** While changes are tracked a changed guard gets the mark of the change set. */
  @Test
  void trackedGuardGetsMark() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    OperandArea first = area().operands.get(0);
    FragmentTextTarget target = editing.editableFragmentTextAt(at(first.box.getMaxX() - 10, first.box.y + 5));

    editing.setText(target, "fine");

    assertEquals("fine", fragment().operands.get(0).guard);
    assertNotNull(fragment().operands.get(0).guardChange);
  }

  /** The free text of the fragment is typed on its pentagon, and the empty text removes it. */
  @Test
  void freeTextIsTypedOnPentagon() throws SequenceDiagramParseException {
    FragmentArea area = area();
    FragmentTextTarget target = editing.editableFragmentTextAt(at(area.pentagon.getCenterX(), area.pentagon.getCenterY()));

    assertFalse(target.isGuard());
    assertEquals("txt", editing.textOf(target));
    editing.setText(target, "other");
    assertEquals("other", fragment().text);
    editing.setText(target, "");
    assertNull(fragment().text);
  }

  /** In the middle of an operand there is no text to type. */
  @Test
  void noTextInsideOfOperand() throws SequenceDiagramParseException {
    OperandArea second = area().operands.get(1);

    assertNull(editing.editableFragmentTextAt(at(second.box.getCenterX(), second.box.getCenterY())));
  }
}
