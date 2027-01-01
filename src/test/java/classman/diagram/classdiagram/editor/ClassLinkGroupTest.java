package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.LinkArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A link is selected together with boxes, as a note is: by Ctrl+click, by a rectangle, by select all. The group moves
 * and is deleted together. */
class ClassLinkGroupTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String DIAGRAM = "classdiagram {\n  class Book (04de91aa) at(10, 20)\n"
    + "  class Page (11111111) at(400, 20)\n"
    + "  link (c1c1c1c1) at(200, 300) <<sequencediagram>> \"classman://#bbbbbbbb,Konto eroeffnen\"\n"
    + "  anchor c1c1c1c1 -- 04de91aa route (120, 200)\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();

  private static Point2D centerOfLink(DiagramEditing editing) {
    Rectangle2D frame = editing.scene().linkAreas.get(0).frame;
    return new Point2D.Double(frame.getCenterX(), frame.getCenterY());
  }

  private static Point2D centerOf(DiagramEditing editing, String className) {
    Rectangle2D area = editing.scene().elementAreas.stream()
      .filter(candidate -> candidate.element instanceof ClassModel_V001 box && box.name.equals(className))
      .findFirst().orElseThrow().area;
    return new Point2D.Double(area.getCenterX(), area.getCenterY());
  }

  private static ClassDiagramModel_V001 parsed(DiagramEditing editing) throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source());
  }

  private static void dragFrom(DiagramEditing editing, Point2D press, double dx, double dy) {
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX() + dx, press.getY() + dy));
    editing.endDrag();
  }

  /** Select all takes the link with the boxes. */
  @Test
  void selectAllTakesLink() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);

    editing.selectAllBoxes();

    assertEquals(3, editing.selectedElements().size());
    assertTrue(editing.selectedElements().contains(editing.scene().linkAreas.get(0).link));
  }

  /** Ctrl+click adds the link to a selected box, and takes it out again. */
  @Test
  void ctrlClickAddsAndRemovesLink() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);
    editing.selectAt(centerOf(editing, "Book"), TOLERANCE);

    editing.pressWithCtrl(centerOfLink(editing), TOLERANCE);

    assertEquals(2, editing.selectedElements().size());

    editing.pressWithCtrl(centerOfLink(editing), TOLERANCE);

    assertFalse(editing.selectedElements().stream().anyMatch(LinkModel_V001.class::isInstance));
  }

  /** Ctrl+click on a link with nothing selected selects the link alone, as a plain click does. */
  @Test
  void ctrlClickOnLinkAloneSelectsIt() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);

    editing.pressWithCtrl(centerOfLink(editing), TOLERANCE);

    assertEquals(editing.scene().linkAreas.get(0).link, editing.selectedLink());
  }

  /** A rectangle takes the links which lie completely inside of it, with the boxes (Book, but not Page). */
  @Test
  void rectangleTakesLink() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);
    LinkArea area = editing.scene().linkAreas.get(0);
    Point2D start = new Point2D.Double(0, 0);
    editing.startRubberBand(start);
    editing.dragTo(new Point2D.Double(area.frame.getMaxX() + 20, area.frame.getMaxY() + 20));
    editing.endDrag();

    assertTrue(editing.selectedElements().contains(area.link));
    assertEquals(2, editing.selectedElements().size());
  }

  private DiagramEditing bookAndLink() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);
    editing.selectAt(centerOf(editing, "Book"), TOLERANCE);
    editing.pressWithCtrl(centerOfLink(editing), TOLERANCE);
    return editing;
  }

  /** A press on the link of a selected group drags the whole group, the waypoint of the line between them goes too. */
  @Test
  void groupMovesWithLink() throws ClassDiagramParseException {
    DiagramEditing editing = bookAndLink();

    dragFrom(editing, centerOfLink(editing), 30, 40);

    ClassDiagramModel_V001 model = parsed(editing);
    assertEquals(230, model.links().get(0).x);
    assertEquals(340, model.links().get(0).y);
    assertEquals(40, model.classes().get(0).position.x);
    assertEquals(60, model.classes().get(0).position.y);
    assertEquals(150, model.anchorLines().get(0).waypoints.get(0).x);
    assertEquals(240, model.anchorLines().get(0).waypoints.get(0).y);
    assertEquals(400, model.classes().get(1).position.x);
    assertEquals(1, host.reportedSources.size());
  }

  /** The group stops at the left edge of the diagram, the link keeps its distance to the box. */
  @Test
  void groupStopsAtEdge() throws ClassDiagramParseException {
    DiagramEditing editing = bookAndLink();

    dragFrom(editing, centerOfLink(editing), -500, 0);

    ClassDiagramModel_V001 model = parsed(editing);
    assertEquals(0, model.classes().get(0).position.x);
    assertEquals(190, model.links().get(0).x);
  }

  /** Esc puts the link back. */
  @Test
  void escapeBringsLinkBack() throws ClassDiagramParseException {
    DiagramEditing editing = bookAndLink();
    Point2D press = centerOfLink(editing);

    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX() + 30, press.getY() + 40));
    assertTrue(editing.cancelDrag());
    editing.endDrag();

    assertEquals(200, parsed(editing).links().get(0).x);
    assertEquals(300, parsed(editing).links().get(0).y);
    assertTrue(host.reportedSources.isEmpty());
  }

  /** A link of a group is deleted with the boxes, with its anchor line, in one operation. */
  @Test
  void groupWithLinkIsDeleted() throws ClassDiagramParseException {
    DiagramEditing editing = bookAndLink();

    editing.deleteSelected();

    ClassDiagramModel_V001 model = parsed(editing);
    assertTrue(model.links().isEmpty());
    assertTrue(model.anchorLines().isEmpty());
    assertEquals(1, model.classes().size());
    assertEquals(1, host.reportedSources.size());
    assertFalse(editing.hasSelection());
  }

  /** A waypoint of a line between a link of the group and a box outside stays where it is. */
  @Test
  void lineToBoxOutsideKeepsWaypoint() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);
    editing.selectAt(centerOf(editing, "Page"), TOLERANCE);
    editing.pressWithCtrl(centerOfLink(editing), TOLERANCE);

    dragFrom(editing, centerOfLink(editing), 30, 40);

    assertEquals(120, parsed(editing).anchorLines().get(0).waypoints.get(0).x);
    assertEquals(230, parsed(editing).links().get(0).x);
  }
}
