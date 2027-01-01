package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Free boxes are selected together with classes and notes, by Ctrl+click or by the rubber band, and are moved and
 * deleted together with them. */
class ClassBoxGroupTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "classdiagram {\n"
    + "  box (b0000001) at(0, 0) size(400, 300) \"Billing\"\n"
    + "  class Book (04de91aa) at(50, 100)\n"
    + "  class Page (11111111) at(600, 100)\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();
  private DiagramEditing editing;
  private PointerControl control;

  private void open() throws ClassDiagramParseException {
    editing = new DiagramEditing(SOURCE, host);
    control = new PointerControl(editing, () -> { }, text -> { }, freeBox -> { }, link -> { }, at -> { }, pixels -> pixels);
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private ClassDiagramModel_V001 model() throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source());
  }

  private void ctrlClick(Point2D point) {
    control.pressedWithCtrl(point);
    control.released(point);
  }

  private void drag(Point2D from, Point2D to) {
    control.pressed(from);
    control.dragged(to);
    control.released(to);
  }

  /** Ctrl+click on the border of a box adds it to the selected class, and takes it out again. */
  @Test
  void ctrlClickAddsAndRemovesBox() throws ClassDiagramParseException {
    open();
    ctrlClick(at(60, 110));
    assertEquals(1, editing.selectionMarks().frames.size());

    ctrlClick(at(0, 200));
    assertEquals(2, editing.selectionMarks().frames.size());
    assertNull(editing.selectedFreeBox());

    ctrlClick(at(0, 200));
    assertEquals(1, editing.selectionMarks().frames.size());
    assertEquals("Book", editing.selectedClass().name);
  }

  /** Ctrl+click on a box alone selects it, with its handles. */
  @Test
  void ctrlClickOnBoxAloneSelectsIt() throws ClassDiagramParseException {
    open();

    ctrlClick(at(0, 200));

    assertEquals("Billing", editing.selectedFreeBox().text);
  }

  /** The rubber band takes in a box which lies completely inside, with the classes inside, and not one which it only
   * touches. */
  @Test
  void rubberBandSelectsContainedBox() throws ClassDiagramParseException {
    open();

    drag(at(-20, -20), at(420, 320));

    assertEquals(2, editing.selectionMarks().frames.size());
    assertNull(editing.selectedFreeBox());
    editing.deleteSelected();
    assertTrue(model().freeBoxes().isEmpty());
    assertEquals(1, model().classes().size());
  }

  @Test
  void rubberBandSkipsPartlyCoveredBox() throws ClassDiagramParseException {
    open();

    drag(at(-20, -20), at(40, 80));

    assertFalse(editing.hasSelection());
  }

  /** Dragging a class of the group moves the box with it, by the same distance, as one operation. */
  @Test
  void groupMovesTogether() throws ClassDiagramParseException {
    open();
    ctrlClick(at(60, 110));
    ctrlClick(at(0, 200));

    drag(at(60, 110), at(90, 140));

    assertEquals(30, model().freeBoxes().get(0).x);
    assertEquals(30, model().freeBoxes().get(0).y);
    assertEquals(80, model().classes().get(0).position.x);
    assertEquals(130, model().classes().get(0).position.y);
    assertEquals(600, model().classes().get(1).position.x);
    assertEquals(1, host.reportedSources.size());
  }

  /** The border of the box drags the group, too. */
  @Test
  void boxBorderDragsTheGroup() throws ClassDiagramParseException {
    open();
    ctrlClick(at(60, 110));
    ctrlClick(at(0, 200));

    drag(at(0, 200), at(10, 210));

    assertEquals(10, model().freeBoxes().get(0).x);
    assertEquals(60, model().classes().get(0).position.x);
  }

  /** Esc puts the box back, too. */
  @Test
  void cancelPutsBoxBack() throws ClassDiagramParseException {
    open();
    ctrlClick(at(60, 110));
    ctrlClick(at(0, 200));
    control.pressed(at(60, 110));
    control.dragged(at(90, 140));

    assertTrue(editing.cancelDrag());

    assertEquals(0, editing.scene().freeBoxes.get(0).frame.getX());
    assertTrue(host.reportedSources.isEmpty());
  }

  /** Delete takes the whole selection, as one operation. */
  @Test
  void groupIsDeletedTogether() throws ClassDiagramParseException {
    open();
    ctrlClick(at(60, 110));
    ctrlClick(at(0, 200));

    editing.deleteSelected();

    assertTrue(model().freeBoxes().isEmpty());
    assertEquals(names("Page"), model().classes().stream().map(c -> c.name).toList());
    assertEquals(1, host.reportedSources.size());
  }

  /** While changes are tracked, all of them are marked as removed. */
  @Test
  void trackedGroupIsMarkedRemoved() throws ClassDiagramParseException {
    host.trackedChangeSet = "yellow";
    open();
    ctrlClick(at(60, 110));
    ctrlClick(at(0, 200));

    editing.deleteSelected();

    assertEquals(ChangeType_V001.REMOVED, model().freeBoxes().get(0).change.type);
    assertEquals(ChangeType_V001.REMOVED, model().classes().get(0).change.type);
    assertNull(model().classes().get(1).change);
  }

  /** Select all takes the free boxes, too. */
  @Test
  void selectAllTakesBoxes() throws ClassDiagramParseException {
    open();

    editing.selectAllBoxes();

    assertEquals(3, editing.selectionMarks().frames.size());
  }

  private static java.util.List<String> names(String... names) {
    return java.util.List.of(names);
  }
}
