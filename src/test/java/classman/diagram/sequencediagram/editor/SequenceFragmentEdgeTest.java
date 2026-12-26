package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Dragging the left or right side of a fragment box takes lifelines in and puts them out (rule 20 of the editor
 * specification), and stops where the events inside or the lifelines forbid it. */
class SequenceFragmentEdgeTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String LIFELINES = "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n"
    + "  lifeline C (33333333) at(380)\n  lifeline D (44444444) at(520)\n";
  private static final String WITH_MESSAGE = "sequencediagram {\n" + LIFELINES
    + "  fragment (fffffff1) y=150 alt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=150 \"x\" {\n      message (aaaaaaa1) 11111111 -> 22222222 \"in\"\n    }\n"
    + "    operand (00000002) height=120 {\n    }\n  }\n}";
  private static final String EMPTY_WIDE = "sequencediagram {\n" + LIFELINES
    + "  fragment (fffffff1) y=150 alt covers 11111111 22222222 33333333 {\n"
    + "    operand (00000001) height=200 \"x\" {\n    }\n  }\n}";
  private static final String WITH_CREATE = "sequencediagram {\n" + LIFELINES
    + "  fragment (fffffff1) y=150 alt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=150 \"x\" {\n    }\n  }\n"
    + "  create (aaaaaaa1) y=500 33333333 -> 44444444\n}";

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private SequenceDiagramEditing editingOn(String source, RecordingSequenceEditorHost host)
    throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(source, host);
  }

  private FragmentModel_V001 fragmentOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(editing.source());
    return model.elements.stream().filter(FragmentModel_V001.class::isInstance)
      .map(FragmentModel_V001.class::cast).findFirst().orElseThrow();
  }

  /** Presses on a side of the fragment, drags to the x and lets go.
   * @param isRight true for the right side */
  private FragmentModel_V001 drag(String source, boolean isRight, double toX) throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = editingOn(source, host);
    FragmentArea area = host.renderer().laidOut(new SequenceDiagramParser_V001().parse(source)).fragmentAreas.get(0);
    Point2D press = at(isRight ? area.box.getMaxX() : area.box.x, area.box.getMaxY() - 8);
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(at(toX, press.getY()));
    editing.endDrag();
    return fragmentOf(editing);
  }

  /** The right side passes the middle of the next lifeline: it is taken in, and the side stands where it was dragged. */
  @Test
  void rightSideTakesLifelineIn() throws SequenceDiagramParseException {
    FragmentModel_V001 fragment = drag(WITH_MESSAGE, true, 430);

    assertEquals(List.of("11111111", "22222222", "33333333"), fragment.coveredLifelineIds);
    assertEquals(50, fragment.rightReach);
  }

  /** A side which is no further out than the layout makes it anyway has no reach of its own. */
  @Test
  void sideNearLifelineHasNoReach() throws SequenceDiagramParseException {
    FragmentModel_V001 fragment = drag(WITH_MESSAGE, true, 390);

    assertEquals(List.of("11111111", "22222222", "33333333"), fragment.coveredLifelineIds);
    assertNull(fragment.rightReach);
  }

  /** The left side goes out over the middle of a lifeline to the left of the first one: nothing there, so it is taken
   * in. A lifeline further left isn't, the side was not dragged that far. */
  @Test
  void leftSideTakesLifelineIn() throws SequenceDiagramParseException {
    FragmentModel_V001 fragment = drag(EMPTY_WIDE, false, 30);

    assertEquals(List.of("11111111", "22222222", "33333333"), fragment.coveredLifelineIds);
    assertEquals(70, fragment.leftReach);
  }

  /** The message inside needs both lifelines: the left side stops at the middle of the first one. */
  @Test
  void leftSideStopsAtNeededLifeline() throws SequenceDiagramParseException {
    FragmentModel_V001 fragment = drag(WITH_MESSAGE, false, 600);

    assertEquals(List.of("11111111", "22222222"), fragment.coveredLifelineIds);
    assertNull(fragment.leftReach);
  }

  /** A lifeline which nothing inside needs is put out when the side passes it. */
  @Test
  void rightSidePutsLifelineOut() throws SequenceDiagramParseException {
    FragmentModel_V001 fragment = drag(EMPTY_WIDE, true, 300);

    assertEquals(List.of("11111111", "22222222"), fragment.coveredLifelineIds);
    assertEquals(60, fragment.rightReach);
  }

  /** One lifeline stays, however far the side is dragged. */
  @Test
  void oneLifelineStays() throws SequenceDiagramParseException {
    FragmentModel_V001 fragment = drag(EMPTY_WIDE, false, 1000);

    assertEquals(List.of("33333333"), fragment.coveredLifelineIds);
  }

  /** The right side can't take in a lifeline which is not there yet in the height of the box: its head stands lower. */
  @Test
  void sideStopsBeforeLifelineNotThereYet() throws SequenceDiagramParseException {
    FragmentModel_V001 fragment = drag(WITH_CREATE, true, 700);

    assertEquals(List.of("11111111", "22222222", "33333333"), fragment.coveredLifelineIds);
  }

  /** Esc puts the sides back. */
  @Test
  void cancelPutsSideBack() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(WITH_MESSAGE);
    SequenceDiagramEditing editing = editingOn(WITH_MESSAGE, host);
    FragmentArea area = host.renderer().laidOut(new SequenceDiagramParser_V001().parse(WITH_MESSAGE))
      .fragmentAreas.get(0);
    Point2D press = at(area.box.getMaxX(), area.box.getMaxY() - 8);
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(at(430, press.getY()));

    editing.cancelDrag();
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertEquals(List.of("11111111", "22222222"), fragmentOf(editing).coveredLifelineIds);
  }
}
