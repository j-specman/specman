package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.classdiagram.render.ClassDiagramScene;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.shape.FreeBoxContextMenu;
import classman.diagram.common.editor.shape.FreeBoxOrder;
import classman.diagram.common.editor.shape.OutlineChoice;
import classman.diagram.common.editor.shape.ShapePreview;
import classman.diagram.common.editor.shape.ShapeStyleChoice;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.shape.HorizontalAlign_V001;
import classman.diagram.common.model.v001.shape.LinePattern_V001;
import classman.diagram.common.model.v001.shape.VerticalAlign_V001;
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

/** The look of a free box (colors, outline, bold, italic, alignment) and its place in the order of the boxes. None of it
 * is a change which a change set tracks. */
class ClassBoxStyleTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String FIRST = "box (b0000001) at(0, 0) size(200, 100) \"First\"";
  private static final String SECOND = "box (b0000002) at(100, 50) size(200, 100) \"Second\"";
  private static final String FAR = "box (b0000003) at(1000, 1000) size(200, 100) \"Far\"";
  private static final String CLASS = "class Book (04de91aa) at(600, 20)";

  private final RecordingEditorHost host = new RecordingEditorHost();

  private DiagramEditing openWithSelected(String... elements) throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing("classdiagram {\n  " + String.join("\n  ", elements) + "\n}", host);
    editing.selectAt(new Point2D.Double(0, 50), TOLERANCE);
    return editing;
  }

  /** What the user chooses in the style dialog is given to the box, as one operation, without a mark of a change set. */
  @Test
  void styleDialogChoiceIsApplied() throws ClassDiagramParseException {
    host.trackedChangeSet = "yellow";
    DiagramEditing editing = openWithSelected(FIRST);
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
    assertEquals(1, host.reportedSources.size());
  }

  /** A choice which changes nothing is no operation. */
  @Test
  void unchangedLookIsNoOperation() throws ClassDiagramParseException {
    DiagramEditing editing = openWithSelected(FIRST);

    editing.changeFreeBoxFormat(shapes -> shapes.setBold(false));

    assertTrue(host.reportedSources.isEmpty());
  }

  /** The alignment is changed for the box which is selected. */
  @Test
  void alignmentIsChanged() throws ClassDiagramParseException {
    DiagramEditing editing = openWithSelected(FIRST);

    editing.changeFreeBoxFormat(shapes -> shapes.setHorizontal(HorizontalAlign_V001.LEFT));
    editing.changeFreeBoxFormat(shapes -> shapes.setVertical(VerticalAlign_V001.TOP));

    BoxModel_V001 box = parse(editing).freeBoxes().get(0);
    assertEquals(HorizontalAlign_V001.LEFT, box.align.horizontal);
    assertEquals(VerticalAlign_V001.TOP, box.align.vertical);
  }

  /** The menu shows the bold box as checked, and toggling it works for the selected box. */
  @Test
  void menuTogglesBold() throws ClassDiagramParseException {
    DiagramEditing editing = openWithSelected(FIRST);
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
  void menuStyleEntryAppliesChoice() throws ClassDiagramParseException {
    DiagramEditing editing = openWithSelected(FIRST);
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = "#ffeecc";
    FreeBoxContextMenu cancelled = new FreeBoxContextMenu(editing, new EditorTexts(Locale.ENGLISH), () -> null, () -> { });
    ((JMenuItem) cancelled.getComponent(0)).doClick();
    assertTrue(host.reportedSources.isEmpty());

    FreeBoxContextMenu chosen = new FreeBoxContextMenu(editing, new EditorTexts(Locale.ENGLISH),
      () -> new ShapeStyleChoice(style, null, null, new OutlineChoice()), () -> { });
    ((JMenuItem) chosen.getComponent(0)).doClick();

    assertEquals("#ffeecc", parse(editing).freeBoxes().get(0).style.fill);
  }

  /** The preview of the style dialog is a picture of the box alone. */
  @Test
  void previewShowsTheBox() throws ClassDiagramParseException {
    DiagramEditing editing = openWithSelected(FIRST);
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = "#ffeecc";

    ClassDiagramScene scene = (ClassDiagramScene) host.renderer().freeBoxPreview(ShapePreview.shapeFor(
      editing.selectedFreeBox(), style, null, false, false, new OutlineChoice()));

    assertEquals(1, scene.freeBoxes.size());
    assertEquals("#ffeecc", scene.freeBoxes.get(0).shape.style.fill);
  }

  /** To front puts the box after the other boxes, and the classes between them stay where they are. */
  @Test
  void toFrontKeepsClassesInPlace() throws ClassDiagramParseException {
    DiagramEditing editing = openWithSelected(FIRST, CLASS, SECOND);

    editing.orderFreeBox(FreeBoxOrder.Step.TO_FRONT);

    List<Object> elements = List.copyOf(parse(editing).elements);
    assertEquals(List.of("Second", "Book"), List.of(textOrName(elements.get(0)), textOrName(elements.get(1))));
    assertEquals("First", textOrName(elements.get(2)));
    assertEquals(1, host.reportedSources.size());
  }

  /** To back is the opposite. */
  @Test
  void toBackPutsBoxFirst() throws ClassDiagramParseException {
    DiagramEditing editing = openWithSelected(SECOND.replace("(100, 50)", "(0, 0)"), CLASS, FIRST);
    editing.selectAt(new Point2D.Double(0, 50), TOLERANCE);
    assertEquals("First", editing.selectedFreeBox().text);

    editing.orderFreeBox(FreeBoxOrder.Step.TO_BACK);

    assertEquals("First", textOrName(parse(editing).elements.get(0)));
  }

  /** One step forward goes over the next box which overlaps, not over those far away. */
  @Test
  void forwardStepsOverOverlappingBox() throws ClassDiagramParseException {
    DiagramEditing editing = openWithSelected(FIRST, FAR, SECOND);

    editing.orderFreeBox(FreeBoxOrder.Step.FORWARD);

    List<String> order = parse(editing).freeBoxes().stream().map(box -> box.text).toList();
    assertEquals(List.of("Far", "Second", "First"), order);
  }

  /** With one box there is nothing to order. */
  @Test
  void singleBoxCanNotBeOrdered() throws ClassDiagramParseException {
    DiagramEditing editing = openWithSelected(FIRST);

    assertFalse(editing.canOrderFreeBox());
    editing.orderFreeBox(FreeBoxOrder.Step.TO_FRONT);

    assertTrue(host.reportedSources.isEmpty());
  }

  private FreeBoxContextMenu menuOf(DiagramEditing editing) {
    return new FreeBoxContextMenu(editing, new EditorTexts(Locale.ENGLISH), () -> null, () -> { });
  }

  private static ClassDiagramModel_V001 parse(DiagramEditing editing) throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source());
  }

  private static String textOrName(Object element) {
    return element instanceof BoxModel_V001 box ? box.text : ((ClassModel_V001) element).name;
  }
}
