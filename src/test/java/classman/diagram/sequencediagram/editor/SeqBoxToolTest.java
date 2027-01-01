package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.shape.FreeBoxTool;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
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
class SeqBoxToolTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n  lifeline A (11111111) at(400)\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private final List<BoxModel_V001> typedInto = new ArrayList<>();
  private SequenceDiagramEditing editing;
  private SequencePointerControl control;

  private void open(String source) throws SequenceDiagramParseException {
    host.history.set(0, source);
    editing = new SequenceDiagramEditing(source, host);
    control = new SequencePointerControl(editing, () -> { }, () -> { }, area -> { }, note -> { }, name -> { },
      type -> { }, lifeline -> { }, tag -> { }, target -> { }, typedInto::add, link -> { }, at -> { }, pixels -> pixels);
  }

  /** A click puts the box with its usual size, its top left corner where the mouse was pressed, and puts the tool away. */
  @Test
  void clickPutsUsualBox() throws SequenceDiagramParseException {
    open(SOURCE);
    editing.toggleFreeBoxTool(FreeBoxTool.BOX);

    click(30, 40);

    BoxModel_V001 box = freeBoxes().get(0);
    assertEquals(30, box.x);
    assertEquals(40, box.y);
    assertEquals(240, box.width);
    assertEquals(160, box.height);
    assertEquals(1, host.reportedCount());
    assertFalse(editing.isToolArmed());
    assertEquals(box.id, editing.selectedFreeBox().id);
  }

  /** Pulling the mouse opens the box to the size which it asks for, as one operation. */
  @Test
  void pullingOpensBox() throws SequenceDiagramParseException {
    open(SOURCE);
    editing.toggleFreeBoxTool(FreeBoxTool.BOX);

    control.pressed(new Point2D.Double(30, 40));
    control.dragged(new Point2D.Double(130, 90));
    control.dragged(new Point2D.Double(230, 140));
    control.released(new Point2D.Double(230, 140));

    BoxModel_V001 box = freeBoxes().get(0);
    assertEquals(30, box.x);
    assertEquals(40, box.y);
    assertEquals(200, box.width);
    assertEquals(100, box.height);
    assertEquals(1, host.reportedCount());
  }

  /** Nothing is part of the diagram before the mouse has moved: the press only prepares the box. */
  @Test
  void pressOnlyPreparesBox() throws SequenceDiagramParseException {
    open(SOURCE);
    editing.toggleFreeBoxTool(FreeBoxTool.BOX);

    control.pressed(new Point2D.Double(30, 40));

    assertTrue(editing.model().freeBoxes().isEmpty());
    assertEquals(0, host.reportedCount());
    control.released(new Point2D.Double(30, 40));
  }

  /** Esc while the box is pulled open takes it away again and leaves the tool armed for another try. */
  @Test
  void escapeTakesPulledBoxAway() throws SequenceDiagramParseException {
    open(SOURCE);
    editing.toggleFreeBoxTool(FreeBoxTool.BOX);
    control.pressed(new Point2D.Double(30, 40));
    control.dragged(new Point2D.Double(230, 140));

    boolean wasCancelled = editing.cancelDrag();

    assertTrue(wasCancelled);
    assertTrue(editing.model().freeBoxes().isEmpty());
    assertTrue(editing.layout().freeBoxes.isEmpty());
    assertEquals(0, host.reportedCount());
    assertEquals(FreeBoxTool.BOX, editing.armedFreeBoxTool());
    assertFalse(editing.hasSelection());
  }

  /** Undo takes the placed box away again, in one step. */
  @Test
  void undoTakesPlacedBoxAway() throws SequenceDiagramParseException {
    open(SOURCE);
    editing.toggleFreeBoxTool(FreeBoxTool.BOX);
    click(30, 40);

    editing.undo();

    assertTrue(freeBoxes().isEmpty());
  }

  /** The button of the tool switches it off again when it is pressed a second time, and the tools exclude each other. */
  @Test
  void toolsToggle() throws SequenceDiagramParseException {
    open(SOURCE);

    editing.toggleFreeBoxTool(FreeBoxTool.BOX);
    assertEquals(FreeBoxTool.BOX, editing.armedFreeBoxTool());
    editing.toggleFreeBoxTool(FreeBoxTool.TEXT);
    assertEquals(FreeBoxTool.TEXT, editing.armedFreeBoxTool());
    editing.toggleFreeBoxTool(FreeBoxTool.TEXT);
    assertFalse(editing.isToolArmed());
    editing.toggleFreeBoxTool(FreeBoxTool.BOX);
    editing.toggleAnchorTool();
    assertNull(editing.armedFreeBoxTool());
  }

  /** A new box lies on top of the other boxes, like one which was dropped from the palette. */
  @Test
  void newBoxLiesOnTopOfOtherBoxes() throws SequenceDiagramParseException {
    open("sequencediagram {\n  box (b0000001) at(300, 150) size(100, 100) \"First\"\n  lifeline A (11111111) at(400)\n}");
    editing.toggleFreeBoxTool(FreeBoxTool.BOX);

    click(500, 500);

    List<BoxModel_V001> boxes = freeBoxes();
    assertEquals("First", boxes.get(0).text);
    assertNull(boxes.get(1).text);
  }

  /** While changes are tracked, the box is marked as added by the change set. */
  @Test
  void trackedBoxIsAdded() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    open(SOURCE);
    editing.toggleFreeBoxTool(FreeBoxTool.BOX);

    click(30, 40);

    assertEquals(ChangeType_V001.ADDED, freeBoxes().get(0).change.type);
  }

  /** A text which is pulled open gets the width asked for, is typed into at once, and is no operation until it has
   * its content. */
  @Test
  void pulledTextWaitsForItsContent() throws SequenceDiagramParseException {
    open(SOURCE);
    editing.toggleFreeBoxTool(FreeBoxTool.TEXT);

    control.pressed(new Point2D.Double(30, 40));
    control.dragged(new Point2D.Double(330, 40));
    control.released(new Point2D.Double(330, 40));

    assertEquals(1, typedInto.size());
    assertEquals(0, host.reportedCount());
    assertFalse(editing.isToolArmed());
    editing.setFreeBoxText(typedInto.get(0), "Hello");
    BoxModel_V001 saved = freeBoxes().get(0);
    assertEquals("Hello", saved.text);
    assertEquals(300, saved.width);
    assertNull(saved.height);
    assertEquals("#00000000", saved.style.fill);
    assertEquals(1, host.reportedCount());
  }

  /** A click with the tool for a text gives the text its usual width. */
  @Test
  void clickedTextHasUsualWidth() throws SequenceDiagramParseException {
    open(SOURCE);
    editing.toggleFreeBoxTool(FreeBoxTool.TEXT);

    click(30, 40);
    editing.setFreeBoxText(typedInto.get(0), "Hello");

    BoxModel_V001 saved = freeBoxes().get(0);
    assertEquals(160, saved.width);
    assertEquals(30, saved.x);
    assertEquals(40, saved.y);
  }

  /** A text which stays empty goes away again and leaves no operation. */
  @Test
  void emptyTextVanishes() throws SequenceDiagramParseException {
    open(SOURCE);
    editing.toggleFreeBoxTool(FreeBoxTool.TEXT);
    click(30, 40);

    editing.setFreeBoxText(typedInto.get(0), "");

    assertTrue(editing.model().freeBoxes().isEmpty());
    assertEquals(0, host.reportedCount());
  }

  private void click(double x, double y) {
    control.pressed(new Point2D.Double(x, y));
    control.released(new Point2D.Double(x, y));
  }

  private List<BoxModel_V001> freeBoxes() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source()).freeBoxes();
  }
}
