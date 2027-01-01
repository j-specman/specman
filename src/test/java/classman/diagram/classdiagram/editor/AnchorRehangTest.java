package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.classdiagram.render.SceneTextArea;
import classman.diagram.classdiagram.render.TextKind;
import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.render.DiagramStyle;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnchorRehangTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String DIAGRAM = "classdiagram {\n  class A (11111111) at(10, 20) {\n    name\n"
    + "    age (0a0a0a0a)\n    a_much_longer_attribute_name_than_the_others\n  }\n  class B (22222222) at(400, 20)\n  class C at(600, 300)\n  class D (77777777) at(10, 500)\n"
    + "  class R (99999999) change(removed, yellow) at(700, 500) {\n    gone\n  }\n"
    + "  association (44444444) 11111111 -- 22222222\n  note (33333333) at(150, 300) \"remember\"\n"
    + "  %s\n}";
  private static final String TO_B = "anchor (55555555) 33333333 -- 22222222";
  private static final String TO_AGE = "anchor (55555555) 33333333 -- 0a0a0a0a";
  private static final String TO_B_ADDED = "anchor (55555555) change(added, yellow) 33333333 -- 22222222";
  private static final String TO_B_REMOVED = "anchor (55555555) change(removed, yellow) 33333333 -- 22222222";
  private static final String TWO_LINES = TO_B + "\n  anchor (55555556) 33333333 -- 77777777";

  private final RecordingEditorHost host = new RecordingEditorHost();
  private DiagramEditing editing;
  private PointerControl control;

  private void open(String anchors) throws ClassDiagramParseException {
    editing = new DiagramEditing(String.format(DIAGRAM, anchors), host);
    control = new PointerControl(editing, () -> { }, text -> { }, freeBox -> { }, link -> { }, at -> { }, pixels -> pixels);
    List<Point2D> points = editing.scene().attachLines.get(0).points();
    Point2D middle = new Point2D.Double((points.get(0).getX() + points.get(1).getX()) / 2,
      (points.get(0).getY() + points.get(1).getY()) / 2);
    control.pressed(middle);
    control.released(middle);
    assertEquals(2, editing.selectedHandles().size());
  }

  private Point2D endHandle() {
    List<Point2D> handles = editing.selectedHandles();
    return handles.get(handles.size() - 1);
  }

  private void pressEnd() {
    control.pressed(endHandle());
  }

  private void dragEndTo(Point2D to) {
    pressEnd();
    control.dragged(to);
  }

  private static Point2D center(Rectangle2D area) {
    return new Point2D.Double(area.getCenterX(), area.getCenterY());
  }

  private Point2D onClass(String name) {
    return center(editing.scene().elementAreas.stream()
      .filter(area -> area.element instanceof ClassModel_V001 box && name.equals(box.name)).findFirst().orElseThrow()
      .area);
  }

  /** A point at the start of the text of the attribute, which its frame surely contains. */
  private Point2D onAttribute(String name) {
    Rectangle2D line = editing.scene().textAreas.stream()
      .filter(text -> text.kind == TextKind.ATTRIBUTE_LINE && text.member != null && name.equals(text.member.name))
      .map((SceneTextArea text) -> text.area).findFirst().orElseThrow();
    return new Point2D.Double(line.getX() + 4, line.getCenterY());
  }

  private Point2D onRelation() {
    List<Point2D> points = editing.scene().relationLines.get(0).points();
    return new Point2D.Double((points.get(0).getX() + points.get(1).getX()) / 2,
      (points.get(0).getY() + points.get(1).getY()) / 2);
  }

  private ClassDiagramModel_V001 model() throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source());
  }

  private AnchorLineModel_V001 anchorLine() throws ClassDiagramParseException {
    return model().anchorLines().get(0);
  }

  /** The end dropped on an attribute without an ID hangs onto it, which gets an ID. One operation. */
  @Test
  void classToAttributeGivingId() throws ClassDiagramParseException {
    open(TO_B);

    dragEndTo(onAttribute("name"));
    control.released(onAttribute("name"));

    String idOfName = model().classes().get(0).attributes.get(0).id;
    assertNotNull(idOfName);
    assertEquals(idOfName, anchorLine().targetId);
    assertEquals(1, host.reportedSources.size());
  }

  /** The end dropped on a relation hangs onto it and stays at a percent of its line. */
  @Test
  void classToRelation() throws ClassDiagramParseException {
    open(TO_B);

    dragEndTo(onRelation());
    control.released(onRelation());

    assertEquals("44444444", anchorLine().targetId);
    assertTrue(anchorLine().end.isOnLine());
  }

  /** The end of a line to an attribute is hung onto a class. */
  @Test
  void attributeToClass() throws ClassDiagramParseException {
    open(TO_AGE);

    dragEndTo(onClass("B"));
    control.released(onClass("B"));

    assertEquals("22222222", anchorLine().targetId);
  }

  /** A class without an ID which the end is dropped on gets one. */
  @Test
  void classWithoutIdGetsOne() throws ClassDiagramParseException {
    open(TO_B);

    dragEndTo(onClass("C"));
    control.released(onClass("C"));

    String idOfC = model().classes().get(2).id;
    assertNotNull(idOfC);
    assertEquals(idOfC, anchorLine().targetId);
  }

  /** While the mouse is on an attribute the end would hang onto, the attribute is framed. */
  @Test
  void attributeFramedWhileDragging() throws ClassDiagramParseException {
    open(TO_B);

    dragEndTo(onAttribute("name"));

    assertTrue(editing.connectionTargetArea().contains(onAttribute("name")));
    editing.cancelDrag();
    assertNull(editing.connectionTargetArea());
  }

  /** The frame of an attribute reaches only as far as its text, like the box at whose border a line is attached, not to
   * the border of the class. */
  @Test
  void attributeFrameAsWideAsItsText() throws ClassDiagramParseException {
    open(TO_B);
    Rectangle2D classA = editing.scene().elementAreas.stream()
      .filter(area -> area.element instanceof ClassModel_V001 box && "A".equals(box.name)).findFirst().orElseThrow()
      .area;

    dragEndTo(onAttribute("name"));
    Rectangle2D withoutId = editing.connectionTargetArea();
    control.dragged(onAttribute("age"));
    Rectangle2D withId = editing.connectionTargetArea();

    assertTrue(withoutId.getMaxX() < classA.getMaxX() - 5);
    assertEquals(editing.plainScene().attachTargets.find("0a0a0a0a").box(), withId);
    assertEquals(withId.getX(), withoutId.getX(), 0.001);
  }

  /** As soon as the end handle is pressed, the target the line hangs on is framed, so the user sees what he has to hit. */
  @Test
  void ownTargetFramedAtStart() throws ClassDiagramParseException {
    open(TO_AGE);

    pressEnd();

    assertTrue(editing.connectionTargetArea().contains(onAttribute("age")));
    control.released(endHandle());
    assertNull(editing.connectionTargetArea());
  }

  /** While the mouse is on a relation the end would hang onto, its line is drawn thick. */
  @Test
  void relationThickWhileDragging() throws ClassDiagramParseException {
    open(TO_B);

    dragEndTo(onRelation());

    assertEquals(DiagramStyle.SELECTED_LINE_WIDTH, editing.scene().relationLines.get(0).line.strokeWidth);
    editing.cancelDrag();
    assertFalse(editing.scene().relationLines.get(0).line.strokeWidth == DiagramStyle.SELECTED_LINE_WIDTH);
  }

  /** Esc puts back the target and the ID which was given: deleting the line writes the live diagram. */
  @Test
  void cancelPutsEverythingBack() throws ClassDiagramParseException {
    open(TO_B);

    dragEndTo(onClass("C"));
    assertTrue(editing.cancelDrag());
    editing.deleteSelected();

    assertNull(model().classes().get(2).id);
    assertFalse(editing.canUndo() && host.reportedSources.size() > 1);
  }

  /** An ID given to a target is taken away again when the end moves on. */
  @Test
  void movingOnTakesGivenIdBack() throws ClassDiagramParseException {
    open(TO_B);

    dragEndTo(onClass("C"));
    control.dragged(onClass("B"));
    control.released(onClass("B"));

    assertNull(model().classes().get(2).id);
    assertEquals("22222222", anchorLine().targetId);
  }

  /** What the note is attached to by another line is no target. */
  @Test
  void targetOfOtherLineIsNoTarget() throws ClassDiagramParseException {
    open(TWO_LINES);

    dragEndTo(onClass("D"));
    control.released(onClass("D"));

    assertEquals("22222222", anchorLine().targetId);
  }

  /** A line which a change set has removed is as good as gone: its end is not hung onto anything else. */
  @Test
  void removedLineStaysOnItsTarget() throws ClassDiagramParseException {
    open(TO_B_REMOVED);

    dragEndTo(onClass("C"));
    control.released(onClass("C"));

    assertEquals("22222222", anchorLine().targetId);
    assertNull(model().classes().get(2).id);
  }

  /** A class which a change set has removed is no target. */
  @Test
  void removedClassIsNoTarget() throws ClassDiagramParseException {
    open(TO_B);
    Point2D onName = new Point2D.Double(onClass("R").getX(), editing.scene().elementAreas.stream()
      .filter(area -> area.element instanceof ClassModel_V001 box && "R".equals(box.name)).findFirst().orElseThrow()
      .area.getMinY() + 4);

    dragEndTo(onName);
    control.released(onName);

    assertEquals("22222222", anchorLine().targetId);
  }

  /** The attributes of a class which a change set has removed are no targets either. */
  @Test
  void attributeOfRemovedClassIsNoTarget() throws ClassDiagramParseException {
    open(TO_B);

    dragEndTo(onAttribute("gone"));
    control.released(onAttribute("gone"));

    assertEquals("22222222", anchorLine().targetId);
  }

  /** While changes are tracked, a line which no change set has added stays at its target. */
  @Test
  void trackedLineStaysOnItsTarget() throws ClassDiagramParseException {
    open(TO_B);
    host.trackedChangeSet = "yellow";

    dragEndTo(onClass("C"));
    control.released(onClass("C"));

    assertEquals("22222222", anchorLine().targetId);
    assertNull(model().classes().get(2).id);
  }

  /** While changes are tracked, a line which a change set added may be hung onto another target. */
  @Test
  void trackedAddedLineMayHang() throws ClassDiagramParseException {
    open(TO_B_ADDED);
    host.trackedChangeSet = "yellow";

    dragEndTo(onClass("C"));
    control.released(onClass("C"));

    assertEquals(model().classes().get(2).id, anchorLine().targetId);
  }
}
