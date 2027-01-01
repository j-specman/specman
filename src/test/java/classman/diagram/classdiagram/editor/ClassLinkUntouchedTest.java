package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Work on the classes of a diagram leaves its links as they are, the editor can't see them yet. */
class ClassLinkUntouchedTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String LINK = "link (c1c1c1c1) at(300, 300) <<classdiagram>> \"classman://#bbbbbbbb,Kunden\"";
  private static final String SOURCE = "classdiagram {\n  " + LINK + "\n  class Book (04de91aa) at(10, 20)\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();

  /** Moving and deleting a class changes nothing about the link. */
  @Test
  void linkSurvivesWorkOnClasses() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(new Point2D.Double(15, 25));
    editing.startDrag(new Point2D.Double(15, 25));
    editing.dragTo(new Point2D.Double(115, 75));
    editing.endDrag();

    assertEquals(1, new ClassDiagramParser_V001().parse(editing.source()).links().size());

    editing.deleteSelected();

    var model = new ClassDiagramParser_V001().parse(editing.source());
    assertEquals(0, model.classes().size());
    assertEquals("classman://#bbbbbbbb,Kunden", model.links().get(0).url);
    assertEquals("classdiagram", model.links().get(0).stereotype);
  }
}
