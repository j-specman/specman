package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.NoteArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The arrow keys move the selected element by single units, with the rules of dragging it. */
class SequenceNudgeTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n"
    + "  message (aaaaaaa1) y=120 11111111 -> 22222222 \"one\"\n"
    + "  message (aaaaaaa2) y=220 11111111 -> 22222222 \"two\"\n"
    + "  fragment (fffffff1) y=300 opt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=120 \"g\" {\n      message (aaaaaaa3) 11111111 -> 22222222 \"in\"\n    }\n  }\n"
    + "  note (ccccccc1) at(600, 150) width=100 \"first\"\n"
    + "  note (ccccccc2) at(0, 250) width=100 \"second\"\n}";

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

  private SequenceDiagramLayout layout() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 parsed = new SequenceDiagramParser_V001().parse(editing.source());
    return host.renderer().laidOut(parsed);
  }

  private NoteArea note(String id) throws SequenceDiagramParseException {
    return layout().noteAreas.stream().filter(area -> id.equals(area.note.id)).findFirst().orElseThrow();
  }

  private MessageArea message(String id) throws SequenceDiagramParseException {
    return layout().messageAreas.stream().filter(area -> id.equals(area.message.id)).findFirst().orElseThrow();
  }

  private void selectNote(String id) throws SequenceDiagramParseException {
    NoteArea area = note(id);
    editing.selectAt(new Point2D.Double(area.frame.getCenterX(), area.frame.getCenterY()), TOLERANCE);
  }

  /** A single key press moves a note by a unit, in each direction, and is one operation each. */
  @Test
  void noteMovesByOneUnit() throws SequenceDiagramParseException {
    selectNote("ccccccc1");

    editing.nudgeSelected(1, 0);
    editing.nudgeSelected(0, -1);

    assertEquals(601, note("ccccccc1").frame.getX(), 0.5);
    assertEquals(149, note("ccccccc1").frame.getY(), 0.5);
    assertEquals(2, host.reportedCount());
  }

  /** Moving a note leaves the other notes where they are. */
  @Test
  void otherNotesStay() throws SequenceDiagramParseException {
    double before = note("ccccccc2").frame.getY();
    selectNote("ccccccc1");

    editing.nudgeSelected(0, 10);

    assertEquals(before, note("ccccccc2").frame.getY(), 0.5);
  }

  /** A note which is moved left stops at the left side of the diagram, as when it is dragged. */
  @Test
  void noteStopsAtTheLeftSide() throws SequenceDiagramParseException {
    selectNote("ccccccc2");

    editing.nudgeSelected(-1, 0);

    assertEquals(0, note("ccccccc2").frame.getX(), 0.5);
  }

  /** A lifeline goes sideways, and can't go up or down. */
  @Test
  void lifelineMovesSideways() throws SequenceDiagramParseException {
    LifelineArea head = layout().lifelineAreas.get(1);
    editing.selectAt(new Point2D.Double(head.head.getCenterX(), head.head.getCenterY()), TOLERANCE);

    assertTrue(editing.canNudge(1, 0));
    assertFalse(editing.canNudge(0, 1));
    editing.nudgeSelected(5, 0);

    assertEquals(head.head.getCenterX() + 5, layout().lifelineAreas.get(1).head.getCenterX(), 0.5);
  }

  /** A message goes up and down, one unit, and can't go sideways. */
  @Test
  void messageMovesUpAndDown() throws SequenceDiagramParseException {
    MessageArea area = message("aaaaaaa2");
    editing.selectAt(new Point2D.Double(area.fromX + 0.2 * (area.toX - area.fromX), area.arrowY), TOLERANCE);

    assertFalse(editing.canNudge(1, 0));
    editing.nudgeSelected(0, 1);
    assertEquals(area.arrowY + 1, message("aaaaaaa2").arrowY, 0.5);
    editing.nudgeSelected(0, -1);
    editing.nudgeSelected(0, -1);

    assertEquals(area.arrowY - 1, message("aaaaaaa2").arrowY, 0.5);
  }

  /** A fragment goes down by a unit by its box, with the rules of the pentagon drag. */
  @Test
  void fragmentMovesDown() throws SequenceDiagramParseException {
    FragmentArea area = layout().fragmentAreas.get(0);
    editing.selectAt(new Point2D.Double(area.pentagon.getCenterX() + 5, area.pentagon.getCenterY()), TOLERANCE);

    editing.nudgeSelected(0, 10);

    assertEquals(area.box.getY() + 10, layout().fragmentAreas.get(0).box.getY(), 0.5);
  }

  /** Without a selection, and while a drag runs, the keys do nothing, which leaves them to the scroll pane. */
  @Test
  void nothingSelectedNothingMoves() throws SequenceDiagramParseException {
    assertFalse(editing.canNudge(1, 0));
    assertFalse(editing.canNudge(0, 1));
    selectNote("ccccccc1");
    NoteArea area = note("ccccccc1");
    editing.startDrag(new Point2D.Double(area.frame.getCenterX(), area.frame.getCenterY()), TOLERANCE);

    assertFalse(editing.canNudge(1, 0));
  }
}
