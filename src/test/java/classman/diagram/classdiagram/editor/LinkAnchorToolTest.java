package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The anchor tool draws an anchor line from a link to a class, just as it does from a note. */
class LinkAnchorToolTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "classdiagram {\n  class Book (04de91aa) at(10, 20)\n"
    + "  link (c1c1c1c1) at(300, 300) <<sequencediagram>> \"classman://#bbbbbbbb,Konto eroeffnen\"\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();
  private DiagramEditing editing;
  private PointerControl control;

  private void open(String source) throws ClassDiagramParseException {
    editing = new DiagramEditing(source, host);
    control = new PointerControl(editing, () -> { }, text -> { }, freeBox -> { }, link -> { }, at -> { }, pixels -> pixels);
  }

  private Point2D inLink() {
    Rectangle2D frame = editing.scene().linkAreas.get(0).frame;
    return new Point2D.Double(frame.getCenterX(), frame.getCenterY());
  }

  private Point2D inClass() {
    Rectangle2D area = editing.scene().elementAreas.get(0).area;
    return new Point2D.Double(area.getCenterX(), area.getCenterY());
  }

  private void draw(Point2D from, Point2D to) {
    control.pressed(from);
    control.dragged(to);
    control.released(to);
  }

  private ClassDiagramModel_V001 model() throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source());
  }

  /** A press on a link and a drag to a class draws an anchor line from the link, and the link is selected. */
  @Test
  void linkAnchoredToClass() throws ClassDiagramParseException {
    open(SOURCE);
    editing.toggleAnchorTool();

    draw(inLink(), inClass());

    assertEquals(1, model().anchorLines().size());
    assertEquals("c1c1c1c1", model().anchorLines().get(0).startId);
    assertEquals("04de91aa", model().anchorLines().get(0).targetId);
    assertFalse(editing.isToolArmed());
    assertNotNull(editing.selectedLink());
    assertTrue(editing.canUndo());
  }

  /** Anchoring the link to the same class again changes nothing. */
  @Test
  void sameAnchorTwiceIsOne() throws ClassDiagramParseException {
    open(SOURCE);
    editing.toggleAnchorTool();
    draw(inLink(), inClass());
    editing.toggleAnchorTool();

    draw(inLink(), inClass());

    assertEquals(1, model().anchorLines().size());
  }

  private static final String TWO_CLASSES = "classdiagram {\n  class Book (04de91aa) at(10, 20)\n"
    + "  class Shelf (22222222) at(400, 20)\n"
    + "  link (c1c1c1c1) at(300, 300) <<sequencediagram>> \"classman://#bbbbbbbb,Konto eroeffnen\"\n"
    + "  anchor c1c1c1c1 -- 04de91aa\n}";

  private Point2D middleOfLine() {
    List<Point2D> points = editing.scene().attachLines.get(0).points();
    return new Point2D.Double((points.get(0).getX() + points.get(1).getX()) / 2,
      (points.get(0).getY() + points.get(1).getY()) / 2);
  }

  /** The end handle of an anchor line which starts at a link hangs it onto another class. */
  @Test
  void endHungOntoOtherClass() throws ClassDiagramParseException {
    open(TWO_CLASSES);
    control.pressed(middleOfLine());
    control.released(middleOfLine());
    Point2D end = editing.selectedHandles().get(1);
    Rectangle2D shelf = editing.scene().elementAreas.get(1).area;
    Point2D onShelf = new Point2D.Double(shelf.getCenterX(), shelf.getCenterY());

    control.pressed(end);
    control.dragged(onShelf);
    control.released(onShelf);

    assertEquals("22222222", model().anchorLines().get(0).targetId);
  }

  /** The start handle of an anchor line which starts at a link can be dragged as well. */
  @Test
  void startHandleOnLinkCanBeDragged() throws ClassDiagramParseException {
    open(TWO_CLASSES);
    control.pressed(middleOfLine());
    control.released(middleOfLine());
    Point2D start = editing.selectedHandles().get(0);
    Point2D along = new Point2D.Double(start.getX() + 5, start.getY());

    control.pressed(start);
    control.dragged(along);
    control.released(along);

    assertEquals("c1c1c1c1", model().anchorLines().get(0).startId);
  }
}
