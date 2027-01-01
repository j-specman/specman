package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The text of a free box is changed like the text of a box in the sketch, and a double click asks to edit it. */
class SeqBoxTextTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n  box (b0000001) at(300, 150) size(400, 300) \"Billing\"\n"
    + "  lifeline A (11111111) at(100)\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private final List<BoxModel_V001> edited = new ArrayList<>();

  /** A new text is one operation. */
  @Test
  void newTextIsOneOperation() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.setFreeBoxText(box(editing), "Payment");

    assertEquals("Payment", boxOf(editing).text);
    assertEquals(1, host.reportedCount());
  }

  /** The same text changes nothing and reports nothing. */
  @Test
  void sameTextIsNoOperation() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.setFreeBoxText(box(editing), "Billing");

    assertEquals(0, host.reportedCount());
  }

  /** The empty text takes the text away. */
  @Test
  void emptyTextRemovesText() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.setFreeBoxText(box(editing), "");

    assertNull(boxOf(editing).text);
  }

  /** While changes are tracked, the change set keeps the old text. */
  @Test
  void trackedTextKeepsBackup() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.setFreeBoxText(box(editing), "Payment");

    BoxModel_V001 changed = boxOf(editing);
    assertEquals("Payment", changed.text);
    assertNotNull(changed.textChange);
    assertEquals("Billing", changed.textChange.backup);
    assertEquals("yellow", changed.textChange.changeSet);
  }

  /** A box which the change set has added tracks no text change: it is a change as a whole. */
  @Test
  void addedBoxTracksNoTextChange() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(
      SOURCE.replace("(b0000001)", "(b0000001) change(added, yellow)"), host);

    editing.setFreeBoxText(box(editing), "Payment");

    assertNull(boxOf(editing).textChange);
  }

  /** A text which is nothing but its text goes away when its text is deleted. */
  @Test
  void transparentBoxVanishesWithoutText() throws SequenceDiagramParseException {
    String source = SOURCE.replace("size(400, 300)", "size(400, 300) style(fill=\"#00000000\", linecolor=\"#00000000\")");
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, host);

    editing.setFreeBoxText(box(editing), "");

    assertTrue(new SequenceDiagramParser_V001().parse(editing.source()).freeBoxes().isEmpty());
    assertEquals(1, host.reportedCount());
  }

  /** A double click on the border of a box asks to edit its text. */
  @Test
  void doubleClickOnBorderEditsText() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    control(editing).doubleClicked(new Point2D.Double(300, 200));

    assertEquals(1, edited.size());
    assertEquals("Billing", edited.get(0).text);
  }

  /** A double click inside of the box hits no box, and one on a lifeline edits no box. */
  @Test
  void doubleClickElsewhereEditsNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    SequencePointerControl control = control(editing);

    control.doubleClicked(new Point2D.Double(500, 200));
    control.doubleClicked(new Point2D.Double(100, 300));

    assertTrue(edited.isEmpty());
  }

  /** The text of a box which a change set has removed is not edited. */
  @Test
  void removedBoxIsNotEdited() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(
      SOURCE.replace("(b0000001)", "(b0000001) change(removed, yellow)"), host);

    editing.setFreeBoxText(box(editing), "Payment");

    assertEquals(0, host.reportedCount());
  }

  private SequencePointerControl control(SequenceDiagramEditing editing) {
    return new SequencePointerControl(editing, () -> { }, () -> { }, area -> { }, note -> { }, name -> { },
      type -> { }, lifeline -> { }, tag -> { }, target -> { }, edited::add, link -> { }, at -> { }, pixels -> pixels);
  }

  private static BoxModel_V001 box(SequenceDiagramEditing editing) {
    return editing.layout().freeBoxes.get(0).shape instanceof BoxModel_V001 box ? box : null;
  }

  private static BoxModel_V001 boxOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source()).freeBoxes().get(0);
  }
}
