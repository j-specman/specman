package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.shape.FreeBoxContextMenu;
import classman.diagram.common.editor.shape.FreeBoxOrder;
import classman.diagram.common.editor.shape.OutlineChoice;
import classman.diagram.common.editor.shape.ShapeStyleChoice;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.shape.LinePattern_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import org.junit.jupiter.api.Test;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenuItem;
import java.awt.geom.Point2D;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The look of a free box (colors, outline, bold, italic), its place in the order of the boxes, and the format painter
 * between boxes and the other elements. None of it is a change which a change set tracks. */
class SeqBoxStyleTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String FIRST = "box (b0000001) at(300, 150) size(200, 100) align(left, top) bold "
    + "style(fill=\"#e8f0ff\") line(dashed) \"First\"";
  private static final String SECOND = "box (b0000002) at(400, 200) size(200, 100) \"Second\"";
  private static final String FAR = "box (b0000003) at(1000, 1000) size(200, 100) \"Far\"";
  private static final String LIFELINE = "lifeline A (11111111) at(100) style(fill=\"#ffcc00\")";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost("");

  private SequenceDiagramEditing open(String... elements) throws SequenceDiagramParseException {
    return new SequenceDiagramEditing("sequencediagram {\n  " + String.join("\n  ", elements) + "\n}", host);
  }

  private SequenceDiagramEditing openWithSelected(String... elements) throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(elements);
    editing.selectAt(new Point2D.Double(300, 200), TOLERANCE);
    return editing;
  }

  /** What the user chooses in the style dialog is given to the box, as one operation, without a mark of a change set. */
  @Test
  void styleDialogChoiceIsApplied() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = openWithSelected(SECOND.replace("at(400, 200)", "at(300, 150)"));
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = "#e8f0ff";
    OutlineChoice outline = new OutlineChoice();
    outline.pattern = LinePattern_V001.DASHED;

    editing.changeFreeBoxFormat(shapes -> shapes.apply(new ShapeStyleChoice(style, true, null, outline)));

    BoxModel_V001 box = parse(editing).freeBoxes().get(0);
    assertEquals("#e8f0ff", box.style.fill);
    assertEquals(LinePattern_V001.DASHED, box.outline.pattern);
    assertTrue(box.bold);
    assertNull(box.change);
    assertNull(box.textChange);
    assertEquals(1, host.reportedCount());
  }

  /** A choice which changes nothing is no operation. */
  @Test
  void unchangedLookIsNoOperation() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = openWithSelected(FIRST);

    editing.changeFreeBoxFormat(shapes -> shapes.setBold(true));

    assertEquals(0, host.reportedCount());
  }

  /** The menu shows the bold box as checked, and toggling it works for the selected box. */
  @Test
  void menuTogglesBold() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = openWithSelected(FIRST.replace(" bold", ""));
    FreeBoxContextMenu menu = menuOf(editing);
    JCheckBoxMenuItem bold = (JCheckBoxMenuItem) menu.getComponent(2);
    assertEquals("Bold", bold.getText());
    assertFalse(bold.isSelected());

    bold.doClick();

    assertTrue(parse(editing).freeBoxes().get(0).bold);
    assertTrue(((JCheckBoxMenuItem) menuOf(editing).getComponent(2)).isSelected());
  }

  /** The style entry of the menu gives the box what the picker returns, and nothing if the user cancels. */
  @Test
  void menuStyleEntryAppliesChoice() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = openWithSelected(FIRST);
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = "#ffeecc";
    FreeBoxContextMenu cancelled = new FreeBoxContextMenu(editing, new EditorTexts(Locale.ENGLISH), () -> null,
      () -> { });
    ((JMenuItem) cancelled.getComponent(0)).doClick();
    assertEquals(0, host.reportedCount());

    FreeBoxContextMenu chosen = new FreeBoxContextMenu(editing, new EditorTexts(Locale.ENGLISH),
      () -> new ShapeStyleChoice(style, null, null, new OutlineChoice()), () -> { });
    ((JMenuItem) chosen.getComponent(0)).doClick();

    assertEquals("#ffeecc", parse(editing).freeBoxes().get(0).style.fill);
  }

  /** To front puts the box last of the boxes, to back first, and the other elements stay where they are. */
  @Test
  void toFrontAndToBack() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = openWithSelected(FIRST, LIFELINE, SECOND);

    editing.orderFreeBox(FreeBoxOrder.Step.TO_FRONT);

    assertEquals(List.of("Second", "First"), texts(editing));
    assertTrue(parse(editing).elements.get(1) instanceof LifelineModel_V001);
    editing.orderFreeBox(FreeBoxOrder.Step.TO_BACK);
    assertEquals(List.of("First", "Second"), texts(editing));
  }

  /** One step forward goes over the next box which overlaps it, not over one which is far away. */
  @Test
  void forwardSkipsFarBox() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = openWithSelected(FIRST, FAR, SECOND);

    editing.orderFreeBox(FreeBoxOrder.Step.FORWARD);

    assertEquals(List.of("Far", "Second", "First"), texts(editing));
  }

  /** The order can't be changed with one box only. */
  @Test
  void singleBoxHasNoOrder() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = openWithSelected(FIRST);

    assertFalse(editing.canOrderFreeBox());
    editing.orderFreeBox(FreeBoxOrder.Step.TO_FRONT);

    assertEquals(0, host.reportedCount());
  }

  /** The box which the format painter picked up gives its whole look to another box, which keeps size and text. */
  @Test
  void boxGetsWholeLookOfBox() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = openWithSelected(FIRST, FAR);
    editing.toggleFormatPainter();
    assertTrue(editing.isFormatPainterArmed());

    editing.paintFormatAt(new Point2D.Double(1000, 1050), TOLERANCE);

    BoxModel_V001 target = parse(editing).freeBoxes().get(1);
    assertEquals("#e8f0ff", target.style.fill);
    assertTrue(target.bold);
    assertEquals(LinePattern_V001.DASHED, target.outline.pattern);
    assertEquals("Far", target.text);
    assertEquals(1000, target.x);
    assertFalse(editing.isFormatPainterArmed());
    assertEquals("Far", editing.selectedFreeBox().text);
    assertEquals(1, host.reportedCount());
  }

  /** The style of a lifeline goes to a box as far as both have the same parts, bold and outline stay as they are. */
  @Test
  void boxGetsStyleOfLifeline() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(FAR, LIFELINE);
    editing.selectAt(new Point2D.Double(100, 5), TOLERANCE);
    editing.toggleFormatPainter();

    editing.paintFormatAt(new Point2D.Double(1000, 1050), TOLERANCE);

    BoxModel_V001 target = parse(editing).freeBoxes().get(0);
    assertEquals("#ffcc00", target.style.fill);
    assertFalse(target.bold);
    assertNull(target.align);
  }

  /** The button of the painter works while a free box is selected. */
  @Test
  void selectedBoxCanBePickedUp() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(FIRST);
    assertFalse(editing.canPickUpFormat());

    editing.selectAt(new Point2D.Double(300, 200), TOLERANCE);

    assertTrue(editing.canPickUpFormat());
  }

  private FreeBoxContextMenu menuOf(SequenceDiagramEditing editing) {
    return new FreeBoxContextMenu(editing, new EditorTexts(Locale.ENGLISH), () -> null, () -> { });
  }

  private static List<String> texts(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return parse(editing).freeBoxes().stream().map(box -> box.text).toList();
  }

  private static SequenceDiagramModel_V001 parse(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }
}
