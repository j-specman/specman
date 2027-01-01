package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.LinkArea;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A link of a sketch diagram is selected like the other elements of the diagram, moved, deleted and opened. */
class SketchLinkEditingTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final double HANDLE_TOLERANCE = 6;
  private static final String LINK = "link (c1c1c1c1) at(300, 300) <<classdiagram>> \"classman://#bbbbbbbb,Kunden\"";
  private static final String BOX = "box (b0b0b0b1) at(0, 0) size(100, 60) \"Box\"";
  private static final String SOURCE = "sketchdiagram (a1b2c3d4) {\n    " + BOX + "\n    " + LINK + "\n}";

  private final RecordingSketchEditorHost host = new RecordingSketchEditorHost(SOURCE);

  private SketchDiagramEditing open(String source) throws SketchDiagramParseException {
    return new SketchDiagramEditing(source, host, new Random(1));
  }

  private static Point2D centerOf(SketchDiagramEditing editing) {
    Rectangle2D frame = frameOf(editing);
    return new Point2D.Double(frame.getCenterX(), frame.getCenterY());
  }

  private static Rectangle2D frameOf(SketchDiagramEditing editing) {
    LinkArea area = editing.linkAreas().get(0);
    return area.frame;
  }

  private static void drag(SketchDiagramEditing editing, Point2D from, double dx, double dy) {
    editing.press(from, TOLERANCE, HANDLE_TOLERANCE);
    editing.dragTo(new Point2D.Double(from.getX() + dx, from.getY() + dy));
    editing.endDrag();
  }

  private SketchDiagramModel_V001 written() throws SketchDiagramParseException {
    return new SketchDiagramParser_V001().parse(host.source());
  }

  /** A press on a link selects it, and the mark of the selection is the frame of the link. */
  @Test
  void clickSelectsLink() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);

    editing.press(centerOf(editing), TOLERANCE, HANDLE_TOLERANCE);

    assertEquals(editing.linkAreas().get(0).link, editing.selectedLink());
    assertEquals(List.of(frameOf(editing)), editing.selectionMarks().frames);
    assertTrue(editing.hasSelection());
  }

  /** A press beside the link selects nothing. */
  @Test
  void clickBesideSelectsNothing() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);
    editing.press(centerOf(editing), TOLERANCE, HANDLE_TOLERANCE);
    editing.endDrag();

    editing.press(new Point2D.Double(700, 700), TOLERANCE, HANDLE_TOLERANCE);

    assertNull(editing.selectedLink());
    assertFalse(editing.hasSelection());
  }

  /** A link which lies over a box is drawn above it, so it is the one which a press hits. */
  @Test
  void linkOverBoxIsHitFirst() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open("sketchdiagram (a1b2c3d4) {\n    box (b0b0b0b1) at(290, 290) size(100, 100) \"Box\"\n    "
      + LINK + "\n}");

    editing.press(centerOf(editing), TOLERANCE, HANDLE_TOLERANCE);

    assertEquals(editing.linkAreas().get(0).link, editing.selectedLink());
  }

  /** Dragging a link moves it by the distance, as one operation, and nothing else changes. */
  @Test
  void dragMovesLink() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);

    drag(editing, centerOf(editing), 100, 50);

    LinkModel_V001 link = written().links().get(0);
    assertEquals(400, link.x);
    assertEquals(350, link.y);
    assertEquals(1, written().elements.size() - 1);
    assertEquals(1, host.reportedCount());
  }

  /** A press which doesn't move the mouse changes nothing. */
  @Test
  void clickWithoutMovingReportsNothing() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);

    editing.press(centerOf(editing), TOLERANCE, HANDLE_TOLERANCE);
    editing.endDrag();

    assertEquals(0, host.reportedCount());
  }

  /** Cancelling the drag puts the link back. */
  @Test
  void cancelPutsLinkBack() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);
    Point2D start = centerOf(editing);
    editing.press(start, TOLERANCE, HANDLE_TOLERANCE);
    editing.dragTo(new Point2D.Double(start.getX() + 100, start.getY()));

    assertTrue(editing.cancelDrag());

    assertEquals(300, editing.linkAreas().get(0).link.x);
    assertEquals(0, host.reportedCount());
  }

  /** The arrow keys move the selected link. */
  @Test
  void nudgeMovesLink() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);
    editing.press(centerOf(editing), TOLERANCE, HANDLE_TOLERANCE);
    editing.endDrag();

    editing.nudgeSelected(10, -5);

    assertEquals(310, written().links().get(0).x);
    assertEquals(295, written().links().get(0).y);
  }

  /** Select all and a rubber band take the links along with the shapes. */
  @Test
  void groupSelectionsIncludeLinks() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);

    editing.selectAllElements();
    assertEquals(2, editing.selectedElements().size());

    editing.deselect();
    editing.press(new Point2D.Double(250, 250), TOLERANCE, HANDLE_TOLERANCE);
    editing.dragTo(new Point2D.Double(500, 500));
    editing.endDrag();
    assertEquals(editing.linkAreas().get(0).link, editing.selectedLink());
  }

  /** Several selected elements move together with a link among them. */
  @Test
  void linkMovesWithGroupSelection() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);
    editing.selectAllElements();

    drag(editing, centerOf(editing), 20, 30);

    assertEquals(320, written().links().get(0).x);
    assertEquals(330, written().links().get(0).y);
    assertEquals(20, ((classman.diagram.common.model.v001.shape.AbstractShapeModel_V001) written().elements.get(0)).x);
  }

  /** Deleting a selected link takes it out, with the line which is glued to it. */
  @Test
  void deleteTakesLinkAndItsLines() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open("sketchdiagram (a1b2c3d4) {\n    " + BOX + "\n    " + LINK
      + "\n    line (d1d1d1d1) from b0b0b0b1 to c1c1c1c1\n}");
    editing.press(centerOf(editing), TOLERANCE, HANDLE_TOLERANCE);
    editing.endDrag();

    editing.deleteSelected();

    assertTrue(written().links().isEmpty());
    assertEquals(1, written().elements.size());
  }

  /** Opening asks the host for the diagram which the link leads to. */
  @Test
  void openingAsksTheHost() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);
    host.openableDiagrams.add("bbbbbbbb");
    editing.press(centerOf(editing), TOLERANCE, HANDLE_TOLERANCE);
    editing.endDrag();

    assertTrue(editing.linkEditing().canOpenSelectedLink());
    editing.linkEditing().openSelectedLink();

    assertEquals(List.of("bbbbbbbb"), host.openedDiagrams);
  }

  /** A link at a negative place stays readable after it was moved there. */
  @Test
  void linkMovedLeftOfZeroStaysReadable() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);

    drag(editing, centerOf(editing), -400, 0);

    assertEquals(-100, written().links().get(0).x);
  }

  /** Double click on the name renames, on the icon opens; a line of waypoints is not touched by it. */
  @Test
  void doubleClickDecidesByPlace() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);
    host.openableDiagrams.add("bbbbbbbb");
    List<LinkModel_V001> renaming = new ArrayList<>();
    SketchPointerControl pointer = new SketchPointerControl(editing, () -> { }, shape -> { }, renaming::add,
      field -> { }, at -> { }, pixels -> pixels);
    LinkArea area = editing.linkAreas().get(0);
    Point2D onIcon = new Point2D.Double(area.hull.get(0).getCenterX(), area.hull.get(0).getCenterY());
    Point2D onName = new Point2D.Double(area.hull.get(1).getCenterX(), area.hull.get(1).getCenterY());

    pointer.pressed(onName);
    pointer.released(onName);
    pointer.doubleClicked(onName);
    pointer.pressed(onIcon);
    pointer.released(onIcon);
    pointer.doubleClicked(onIcon);

    assertEquals(List.of(area.link), renaming);
    assertEquals(List.of("bbbbbbbb"), host.openedDiagrams);
  }

  /** A typed name becomes the name of the link, as one operation. */
  @Test
  void typedNameIsTheName() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);
    editing.press(centerOf(editing), TOLERANCE, HANDLE_TOLERANCE);
    editing.endDrag();

    editing.linkEditing().setName(editing.selectedLink(), "Mein Name");

    assertEquals("Mein Name", written().links().get(0).name);
    assertEquals(1, host.reportedCount());
  }
}
