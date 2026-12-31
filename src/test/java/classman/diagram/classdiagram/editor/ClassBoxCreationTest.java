package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.shape.HorizontalAlign_V001;
import classman.diagram.common.model.v001.shape.VerticalAlign_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A new box is put behind the diagram, on top of the other boxes, and is selected so that it can be sized and styled. */
class ClassBoxCreationTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String CLASS = "class Book (04de91aa) at(10, 20)";
  private static final String FIRST = "box (b0000001) at(0, 0) size(100, 100) \"First\"";
  private static final String SECOND = "box (b0000002) at(50, 50) size(100, 100) \"Second\"";

  private final RecordingEditorHost host = new RecordingEditorHost();

  /** The box has the usual size, its top left corner at the point, and its text at the top left. */
  @Test
  void newBoxHasUsualSize() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing("classdiagram {\n  " + CLASS + "\n}", host);

    editing.newFreeBox(30, 40);

    BoxModel_V001 box = freeBoxes(editing).get(0);
    assertEquals(30, box.x);
    assertEquals(40, box.y);
    assertEquals(240, box.width);
    assertEquals(160, box.height);
    assertEquals(HorizontalAlign_V001.LEFT, box.align.horizontal);
    assertEquals(VerticalAlign_V001.TOP, box.align.vertical);
    assertEquals(1, host.reportedSources.size());
  }

  /** The new box is selected, with its handles, so the user can size it right away. */
  @Test
  void newBoxIsSelected() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing("classdiagram {\n  " + CLASS + "\n}", host);

    BoxModel_V001 box = editing.newFreeBox(30, 40);

    assertNotNull(editing.selectedFreeBox());
    assertEquals(box.x, editing.selectedFreeBox().x);
    assertEquals(8, editing.selectionMarks().squareHandles.size());
  }

  /** The box is written before the classes, so the source shows that it lies behind them. */
  @Test
  void boxIsWrittenBeforeClasses() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing("classdiagram {\n  " + CLASS + "\n}", host);

    editing.newFreeBox(0, 0);

    List<AbstractDiagramElementModel_V001> elements = parse(editing).elements;
    assertTrue(elements.get(0) instanceof BoxModel_V001);
    assertTrue(elements.get(1) instanceof ClassModel_V001);
  }

  /** The box lies on top of the other boxes, which is the one written last. */
  @Test
  void boxIsOnTopOfOtherBoxes() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing("classdiagram {\n  " + FIRST + "\n  " + SECOND + "\n  " + CLASS
      + "\n}", host);

    editing.newFreeBox(0, 0);

    List<BoxModel_V001> boxes = freeBoxes(editing);
    assertEquals(3, boxes.size());
    assertEquals(List.of("First", "Second"), boxes.stream().limit(2).map(box -> box.text).toList());
    assertNull(boxes.get(2).text);
    assertTrue(parse(editing).elements.get(3) instanceof ClassModel_V001);
  }

  /** While changes are tracked, the box is marked as added by the change set. */
  @Test
  void trackedBoxIsAdded() throws ClassDiagramParseException {
    host.trackedChangeSet = "yellow";
    DiagramEditing editing = new DiagramEditing("classdiagram {\n  " + CLASS + "\n}", host);

    editing.newFreeBox(0, 0);

    BoxModel_V001 box = freeBoxes(editing).get(0);
    assertEquals(ChangeType_V001.ADDED, box.change.type);
    assertEquals("yellow", box.change.changeSet);
  }

  private static ClassDiagramModel_V001 parse(DiagramEditing editing) throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source());
  }

  private static List<BoxModel_V001> freeBoxes(DiagramEditing editing) throws ClassDiagramParseException {
    return parse(editing).freeBoxes();
  }
}
