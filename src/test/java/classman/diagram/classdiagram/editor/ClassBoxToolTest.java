package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tools of the palette for a box and a text: a click on the diagram gives the new shape its usual size, pulling
 * opens it, as in the sketch diagram. */
class ClassBoxToolTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "classdiagram {\n  class Book (04de91aa) at(300, 300)\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();
  private final List<BoxModel_V001> typedInto = new ArrayList<>();
  private DiagramEditing editing;
  private PointerControl control;

  private void open(String source) throws ClassDiagramParseException {
    editing = new DiagramEditing(source, host);
    control = new PointerControl(editing, () -> { }, text -> { }, typedInto::add, link -> { }, at -> { }, pixels -> pixels);
  }

  /** A click puts the box with its usual size, its top left corner where the mouse was pressed, and puts the tool away. */
  @Test
  void clickPutsUsualBox() throws ClassDiagramParseException {
    open(SOURCE);
    editing.toggleFreeBoxTool();

    click(30, 40);

    BoxModel_V001 box = freeBoxes().get(0);
    assertEquals(30, box.x);
    assertEquals(40, box.y);
    assertEquals(240, box.width);
    assertEquals(160, box.height);
    assertEquals(1, host.reportedSources.size());
    assertFalse(editing.isToolArmed());
    assertEquals(box.id, editing.selectedFreeBox().id);
  }

  /** Pulling the mouse opens the box to the size which it asks for, as one operation. */
  @Test
  void pullingOpensBox() throws ClassDiagramParseException {
    open(SOURCE);
    editing.toggleFreeBoxTool();

    control.pressed(new Point2D.Double(30, 40));
    control.dragged(new Point2D.Double(130, 90));
    control.dragged(new Point2D.Double(230, 140));
    control.released(new Point2D.Double(230, 140));

    BoxModel_V001 box = freeBoxes().get(0);
    assertEquals(30, box.x);
    assertEquals(40, box.y);
    assertEquals(200, box.width);
    assertEquals(100, box.height);
    assertEquals(1, host.reportedSources.size());
  }

  /** Nothing is part of the diagram before the mouse has moved: the press only prepares the box. */
  @Test
  void pressOnlyPreparesBox() throws ClassDiagramParseException {
    open(SOURCE);
    editing.toggleFreeBoxTool();

    control.pressed(new Point2D.Double(30, 40));

    assertTrue(editing.scene().freeBoxes.isEmpty());
    assertTrue(host.reportedSources.isEmpty());
    control.released(new Point2D.Double(30, 40));
  }

  /** Esc while the box is pulled open takes it away again and leaves the tool armed for another try. */
  @Test
  void escapeTakesPulledBoxAway() throws ClassDiagramParseException {
    open(SOURCE);
    editing.toggleFreeBoxTool();
    control.pressed(new Point2D.Double(30, 40));
    control.dragged(new Point2D.Double(230, 140));

    boolean wasCancelled = editing.cancelDrag();

    assertTrue(wasCancelled);
    assertTrue(editing.scene().freeBoxes.isEmpty());
    assertTrue(host.reportedSources.isEmpty());
    assertTrue(editing.isFreeBoxToolArmed());
    assertFalse(editing.hasSelection());
  }

  /** Esc after the press, before anything moved, takes nothing away and also leaves the tool armed. */
  @Test
  void escapeAfterPressLeavesNothing() throws ClassDiagramParseException {
    open(SOURCE);
    editing.toggleFreeBoxTool();
    control.pressed(new Point2D.Double(30, 40));

    editing.cancelDrag();

    assertTrue(editing.isFreeBoxToolArmed());
    assertTrue(editing.scene().freeBoxes.isEmpty());
  }

  /** The button of the tool switches it off again when it is pressed a second time, and the tools exclude each other. */
  @Test
  void toolsToggle() throws ClassDiagramParseException {
    open(SOURCE);

    editing.toggleFreeBoxTool();
    assertTrue(editing.isFreeBoxToolArmed());
    editing.toggleFreeTextTool();
    assertFalse(editing.isFreeBoxToolArmed());
    assertTrue(editing.isFreeTextToolArmed());
    editing.toggleFreeTextTool();
    assertFalse(editing.isToolArmed());
  }

  /** A new box lies on top of the other boxes, like one which was dropped from the palette. */
  @Test
  void newBoxLiesOnTopOfOtherBoxes() throws ClassDiagramParseException {
    open("classdiagram {\n  box (b0000001) at(0, 0) size(100, 100) \"First\"\n  class Book (04de91aa) at(300, 300)\n}");
    editing.toggleFreeBoxTool();

    click(500, 500);

    List<BoxModel_V001> boxes = freeBoxes();
    assertEquals("First", boxes.get(0).text);
    assertNull(boxes.get(1).text);
  }

  /** While changes are tracked, the box is marked as added by the change set. */
  @Test
  void trackedBoxIsAdded() throws ClassDiagramParseException {
    host.trackedChangeSet = "yellow";
    open(SOURCE);
    editing.toggleFreeBoxTool();

    click(30, 40);

    assertEquals(ChangeType_V001.ADDED, freeBoxes().get(0).change.type);
  }

  /** A text which is pulled open gets the width asked for, is typed into at once, and is no operation until it has
   * its content. */
  @Test
  void pulledTextWaitsForItsContent() throws ClassDiagramParseException {
    open(SOURCE);
    editing.toggleFreeTextTool();

    control.pressed(new Point2D.Double(30, 40));
    control.dragged(new Point2D.Double(330, 40));
    control.released(new Point2D.Double(330, 40));

    assertEquals(1, typedInto.size());
    assertTrue(host.reportedSources.isEmpty());
    assertFalse(editing.isToolArmed());
    BoxModel_V001 text = typedInto.get(0);
    editing.setFreeBoxText(text, "Hello");
    BoxModel_V001 saved = freeBoxes().get(0);
    assertEquals("Hello", saved.text);
    assertEquals(300, saved.width);
    assertNull(saved.height);
    assertEquals("#00000000", saved.style.fill);
    assertEquals(1, host.reportedSources.size());
  }

  /** A click with the tool for a text gives the text its usual width. */
  @Test
  void clickedTextHasUsualWidth() throws ClassDiagramParseException {
    open(SOURCE);
    editing.toggleFreeTextTool();

    click(30, 40);
    editing.setFreeBoxText(typedInto.get(0), "Hello");

    BoxModel_V001 saved = freeBoxes().get(0);
    assertEquals(160, saved.width);
    assertEquals(30, saved.x);
    assertEquals(40, saved.y);
  }

  /** A text which stays empty goes away again and leaves no operation. */
  @Test
  void emptyTextVanishes() throws ClassDiagramParseException {
    open(SOURCE);
    editing.toggleFreeTextTool();
    click(30, 40);

    editing.setFreeBoxText(typedInto.get(0), "");

    assertTrue(editing.scene().freeBoxes.isEmpty());
    assertTrue(host.reportedSources.isEmpty());
  }

  private void click(double x, double y) {
    control.pressed(new Point2D.Double(x, y));
    control.released(new Point2D.Double(x, y));
  }

  private List<BoxModel_V001> freeBoxes() throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source()).freeBoxes();
  }
}
