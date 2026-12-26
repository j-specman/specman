package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A group which consists of heads of lifelines only moves sideways together, with the mouse and with the arrow keys. */
class SequenceLifelineGroupMovingTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(150)\n  lifeline B (22222222) at(450)\n  lifeline C (33333333) at(750)\n"
    + "  message (aaaaaaa1) y=120 11111111 -> 22222222 \"one\"\n"
    + "  message (aaaaaaa2) y=220 22222222 -> 33333333 \"two\"\n"
    + "  note (ccccccc1) at(900, 150) width=100 \"first\"\n}";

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
    return host.renderer().laidOut(new SequenceDiagramParser_V001().parse(editing.source()));
  }

  private LifelineArea lifeline(String id) throws SequenceDiagramParseException {
    return layout().lifelineAreaWithId(id);
  }

  private Point2D onHead(String id) throws SequenceDiagramParseException {
    LifelineArea area = lifeline(id);
    return new Point2D.Double(area.head.getCenterX(), area.head.getCenterY());
  }

  private void selectFirstTwo() throws SequenceDiagramParseException {
    editing.selectAt(onHead("11111111"), TOLERANCE);
    editing.pressWithCtrl(onHead("22222222"), TOLERANCE);
  }

  private void dragSelectedBy(double dx) throws SequenceDiagramParseException {
    Point2D press = onHead("22222222");
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX() + dx, press.getY() + 40));
    editing.endDrag();
  }

  private List<String> selectedIds() {
    return editing.selectedElements().stream().map((AbstractElementModel_V001 element) -> element.id).toList();
  }

  /** Dragging one head of a group of heads moves all of them by the same distance, sideways only, as one operation; the
   * others stay, and the group stays selected. */
  @Test
  void headsMoveTogether() throws SequenceDiagramParseException {
    selectFirstTwo();
    double firstBefore = lifeline("11111111").centerX();
    double thirdBefore = lifeline("33333333").centerX();
    double headTop = lifeline("22222222").head.getY();

    Point2D press = onHead("22222222");
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX() + 60, press.getY() + 40));
    editing.endDrag();

    assertEquals(firstBefore + 60, lifeline("11111111").centerX(), 0.5);
    assertEquals(450 + 60, lifeline("22222222").centerX(), 0.5);
    assertEquals(thirdBefore, lifeline("33333333").centerX(), 0.5);
    assertEquals(headTop, lifeline("22222222").head.getY(), 0.5);
    assertEquals(1, host.reportedCount());
    assertEquals(2, editing.selectedElements().size());
  }

  /** The group stops as a whole at the left edge of the diagram, so the heads keep their distance. */
  @Test
  void groupStopsAtTheLeftEdge() throws SequenceDiagramParseException {
    selectFirstTwo();

    dragSelectedBy(-900);

    assertEquals(lifeline("11111111").head.getWidth() / 2, lifeline("11111111").centerX(), 1);
    assertEquals(300, lifeline("22222222").centerX() - lifeline("11111111").centerX(), 0.5);
  }

  /** A head which would come too near to a head which stays puts the whole move back: nothing is reported. */
  @Test
  void tooNearToAHeadWhichStaysIsPutBack() throws SequenceDiagramParseException {
    selectFirstTwo();

    Point2D press = onHead("22222222");
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX() + 280, press.getY()));
    assertTrue(editing.isDropForbidden());
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertEquals(450, lifeline("22222222").centerX(), 0.5);
    assertEquals(150, lifeline("11111111").centerX(), 0.5);
  }

  /** The heads of a group which stand closer than allowed, as in a diagram written by hand, are no obstacle for
   * each other: the group can be moved. */
  @Test
  void headsOfTheGroupAreNoObstacleForEachOther() throws SequenceDiagramParseException {
    String tight = "sequencediagram {\n  lifeline A (11111111) at(150)\n  lifeline B (22222222) at(170)\n"
      + "  lifeline C (33333333) at(750)\n}";
    RecordingSequenceEditorHost tightHost = new RecordingSequenceEditorHost(tight);
    SequenceDiagramEditing tightEditing = new SequenceDiagramEditing(tight, tightHost);
    SequenceDiagramLayout start = tightHost.renderer().laidOut(new SequenceDiagramParser_V001().parse(tight));
    LifelineArea first = start.lifelineAreaWithId("11111111");
    LifelineArea second = start.lifelineAreaWithId("22222222");
    tightEditing.selectAt(new Point2D.Double(first.head.getX() + 3, first.head.getCenterY()), TOLERANCE);
    Point2D press = new Point2D.Double(second.head.getMaxX() - 3, second.head.getCenterY());
    tightEditing.pressWithCtrl(press, TOLERANCE);
    assertEquals(2, tightEditing.selectedElements().size());

    tightEditing.selectAt(press, TOLERANCE);
    tightEditing.startDrag(press, TOLERANCE);
    tightEditing.dragTo(new Point2D.Double(press.getX() + 100, press.getY()));
    tightEditing.endDrag();

    assertEquals(1, tightHost.reportedCount());
    assertEquals(250, tightHost.renderer().laidOut(new SequenceDiagramParser_V001().parse(tightEditing.source()))
      .lifelineAreaWithId("11111111").centerX(), 0.5);
  }

  /** A click on a member without moving makes it the only selected one, and changes nothing. */
  @Test
  void clickOnAHeadCollapsesTheGroup() throws SequenceDiagramParseException {
    selectFirstTwo();
    Point2D press = onHead("22222222");

    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.endDrag();

    assertEquals(List.of("22222222"), selectedIds());
    assertEquals(0, host.reportedCount());
  }

  /** A group of heads and something else doesn't move. */
  @Test
  void headsWithANoteDoNotMove() throws SequenceDiagramParseException {
    editing.selectAt(onHead("11111111"), TOLERANCE);
    editing.pressWithCtrl(new Point2D.Double(950, 170), TOLERANCE);
    assertEquals(2, editing.selectedElements().size());

    Point2D press = onHead("11111111");
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX() + 50, press.getY()));
    editing.endDrag();

    assertEquals(150, lifeline("11111111").centerX(), 0.5);
    assertEquals(0, host.reportedCount());
  }

  /** The arrow keys move a group of heads sideways, not up and down. */
  @Test
  void arrowKeysMoveTheHeadsSideways() throws SequenceDiagramParseException {
    selectFirstTwo();

    assertTrue(editing.canNudge(1, 0));
    assertFalse(editing.canNudge(0, 1));
    editing.nudgeSelected(10, 0);

    assertEquals(160, lifeline("11111111").centerX(), 0.5);
    assertEquals(460, lifeline("22222222").centerX(), 0.5);
    assertEquals(750, lifeline("33333333").centerX(), 0.5);
  }
}
