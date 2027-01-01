package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.shape.HorizontalAlign_V001;
import classman.diagram.common.model.v001.shape.VerticalAlign_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A new box or text is put behind the diagram, on top of the other boxes, and a box is deleted like other elements. */
class SeqBoxCreationTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String LIFELINE = "lifeline A (11111111) at(100)";
  private static final String FIRST = "box (b0000001) at(300, 150) size(100, 100) \"First\"";
  private static final String SECOND = "box (b0000002) at(350, 200) size(100, 100) \"Second\"";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost("");

  /** The box has the usual size, its top left corner at the point, and its text at the top left. */
  @Test
  void newBoxHasUsualSize() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(diagram(LIFELINE), host);

    editing.newFreeBox(30, 40);

    BoxModel_V001 box = freeBoxes(editing).get(0);
    assertEquals(30, box.x);
    assertEquals(40, box.y);
    assertEquals(240, box.width);
    assertEquals(160, box.height);
    assertEquals(HorizontalAlign_V001.LEFT, box.align.horizontal);
    assertEquals(VerticalAlign_V001.TOP, box.align.vertical);
    assertEquals(1, host.reportedCount());
  }

  /** The new box is selected, with its handles, so the user can size it right away. */
  @Test
  void newBoxIsSelected() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(diagram(LIFELINE), host);

    BoxModel_V001 box = editing.newFreeBox(30, 40);

    assertEquals(box, editing.selectedFreeBox());
    assertEquals(8, editing.selectionMarks().squareHandles.size());
  }

  /** The box is written before the other elements, so the source shows that it lies behind them. */
  @Test
  void boxIsWrittenFirst() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(diagram(LIFELINE), host);

    editing.newFreeBox(0, 0);

    List<AbstractElementModel_V001> elements = parse(editing).elements;
    assertTrue(elements.get(0) instanceof BoxModel_V001);
    assertEquals(2, elements.size());
  }

  /** The box lies on top of the other boxes, which is the one written last of them. */
  @Test
  void boxIsOnTopOfOtherBoxes() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(diagram(FIRST, SECOND, LIFELINE), host);

    editing.newFreeBox(0, 0);

    List<BoxModel_V001> boxes = freeBoxes(editing);
    assertEquals(3, boxes.size());
    assertEquals(List.of("First", "Second"), boxes.stream().limit(2).map(box -> box.text).toList());
    assertNull(boxes.get(2).text);
    assertTrue(parse(editing).elements.get(3) instanceof LifelineModel_V001);
  }

  /** Every box has an ID of its own. */
  @Test
  void newBoxGetsFreshId() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(diagram(FIRST, LIFELINE), host);

    editing.newFreeBox(0, 0);

    List<BoxModel_V001> boxes = freeBoxes(editing);
    assertNotNull(boxes.get(1).id);
    assertNotEquals(boxes.get(0).id, boxes.get(1).id);
  }

  /** While changes are tracked, the box is marked as added by the change set. */
  @Test
  void trackedBoxIsAdded() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(diagram(LIFELINE), host);

    editing.newFreeBox(0, 0);

    BoxModel_V001 box = freeBoxes(editing).get(0);
    assertEquals(ChangeType_V001.ADDED, box.change.type);
    assertEquals("yellow", box.change.changeSet);
  }

  /** The new text is no operation until it has a text, and then it is one. */
  @Test
  void newTextWaitsForItsText() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(diagram(LIFELINE), host);

    BoxModel_V001 pending = editing.newFreeText(30, 40);

    assertEquals(0, host.reportedCount());
    assertTrue(editing.layout().freeBoxOf(pending) != null);
    editing.setFreeBoxText(pending, "Hello");
    assertEquals(1, host.reportedCount());
    BoxModel_V001 text = freeBoxes(editing).get(0);
    assertEquals("Hello", text.text);
    assertEquals(160, text.width);
    assertNull(text.height);
    assertEquals("#00000000", text.style.fill);
    assertEquals("#00000000", text.style.lineColor);
  }

  /** A text which stays empty goes away again and leaves no operation. */
  @Test
  void emptyNewTextVanishes() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(diagram(LIFELINE), host);
    BoxModel_V001 pending = editing.newFreeText(30, 40);

    editing.setFreeBoxText(pending, "");

    assertEquals(0, host.reportedCount());
    assertTrue(editing.model().freeBoxes().isEmpty());
    assertFalse(editing.hasSelection());
  }

  /** Giving up the new text with Esc takes it out of the picture. */
  @Test
  void cancelledNewTextVanishes() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(diagram(LIFELINE), host);
    editing.newFreeText(30, 40);

    editing.cancelPendingFreeText();

    assertTrue(editing.model().freeBoxes().isEmpty());
    assertEquals(0, host.reportedCount());
  }

  /** Deleting the selected box removes it, and undo brings it back. */
  @Test
  void deleteRemovesBox() throws SequenceDiagramParseException {
    String source = diagram(FIRST, LIFELINE);
    RecordingSequenceEditorHost ownHost = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, ownHost);
    editing.selectAt(new Point2D.Double(300, 200), 4);

    editing.deleteSelected();

    assertTrue(freeBoxes(editing).isEmpty());
    editing.undo();
    assertEquals(1, freeBoxes(editing).size());
  }

  /** While changes are tracked, a box is marked as removed, and one which the change set added is gone at once. */
  @Test
  void trackedDeleteMarksRemoved() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    String source = diagram(FIRST, SECOND.replace("(b0000002)", "(b0000002) change(added, yellow)"), LIFELINE);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, host);
    editing.selectAt(new Point2D.Double(300, 200), 4);
    editing.deleteSelected();

    editing.selectAt(new Point2D.Double(350, 250), 4);
    editing.deleteSelected();

    List<BoxModel_V001> boxes = freeBoxes(editing);
    assertEquals(1, boxes.size());
    assertEquals(ChangeType_V001.REMOVED, boxes.get(0).change.type);
  }

  private static String diagram(String... elements) {
    return "sequencediagram {\n  " + String.join("\n  ", elements) + "\n}";
  }

  private static SequenceDiagramModel_V001 parse(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private static List<BoxModel_V001> freeBoxes(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return parse(editing).freeBoxes();
  }
}
