package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.common.render.LinkArea;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A link of a class diagram is selected by a click on its icon or its name, moved, deleted and opened. */
class ClassLinkEditingTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String LINK = "link (c1c1c1c1) at(300, 300) <<sequencediagram>> \"classman://#bbbbbbbb,Konto eroeffnen\"";
  private static final String BOOK = "class Book (04de91aa) at(10, 20)";
  private static final String ANCHOR = "anchor c1c1c1c1 -- 04de91aa";
  private static final String SOURCE = "classdiagram {\n  " + BOOK + "\n  " + LINK + "\n  " + ANCHOR + "\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();

  private static Point2D centerOf(DiagramEditing editing) {
    Rectangle2D frame = editing.scene().linkAreas.get(0).frame;
    return new Point2D.Double(frame.getCenterX(), frame.getCenterY());
  }

  private static ClassDiagramModel_V001 modelOf(DiagramEditing editing) throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source());
  }

  /** A link to a diagram which the model does not have shows the problem icon, one to a diagram it has keeps its icon. */
  @Test
  void brokenLinkShowsProblemIcon() throws ClassDiagramParseException {
    host.linkTargets = id -> false;
    assertTrue(hasProblemIcon(new DiagramEditing(SOURCE, host)));
    host.linkTargets = id -> true;
    assertFalse(hasProblemIcon(new DiagramEditing(SOURCE, host)));
  }

  private static boolean hasProblemIcon(DiagramEditing editing) {
    return editing.scene().elements.stream().anyMatch(element ->
      element instanceof classman.diagram.common.render.SceneVectorImage image
        && image.image == classman.diagram.common.render.ProblemIcon.get());
  }

  /** A press on a link selects it, and the area of the link is the selected area. */
  @Test
  void clickSelectsLink() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    LinkArea area = editing.scene().linkAreas.get(0);

    editing.selectAt(centerOf(editing));

    assertNotNull(editing.selectedLink());
    assertEquals(area.frame, editing.selectedArea());
    assertTrue(editing.hasSelection());
  }

  /** A press beside the link selects nothing. */
  @Test
  void clickBesideSelectsNothing() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(centerOf(editing));

    editing.selectAt(new Point2D.Double(600, 600));

    assertNull(editing.selectedLink());
    assertFalse(editing.hasSelection());
  }

  /** Dragging a link moves it by the distance, as one operation, and nothing else changes. */
  @Test
  void dragMovesLink() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    Point2D start = centerOf(editing);
    editing.selectAt(start);

    editing.startDrag(start);
    editing.dragTo(new Point2D.Double(start.getX() + 100, start.getY() + 50));
    editing.endDrag();

    ClassDiagramModel_V001 model = modelOf(editing);
    assertEquals(400, model.links().get(0).x);
    assertEquals(350, model.links().get(0).y);
    assertEquals(10, model.classes().get(0).position.x);
    assertEquals(1, host.reportedSources.size());
  }

  /** A link doesn't leave the diagram at its left and upper edge. */
  @Test
  void dragStopsAtTopLeftEdge() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    Point2D start = centerOf(editing);
    editing.selectAt(start);

    editing.startDrag(start);
    editing.dragTo(new Point2D.Double(start.getX() - 1000, start.getY() - 1000));
    editing.endDrag();

    assertEquals(0, modelOf(editing).links().get(0).x);
    assertEquals(0, modelOf(editing).links().get(0).y);
  }

  /** A press which doesn't move the mouse changes nothing. */
  @Test
  void clickWithoutMovingReportsNothing() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    Point2D start = centerOf(editing);
    editing.selectAt(start);

    editing.startDrag(start);
    editing.endDrag();

    assertTrue(host.reportedSources.isEmpty());
  }

  /** The arrow keys move the selected link. */
  @Test
  void nudgeMovesLink() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(centerOf(editing));

    editing.nudgeSelected(10, -5);

    assertEquals(310, modelOf(editing).links().get(0).x);
    assertEquals(295, modelOf(editing).links().get(0).y);
  }

  /** Delete takes the link with the anchor line which starts at it and leaves the class. */
  @Test
  void deleteTakesLinkAndItsAnchor() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(centerOf(editing));

    editing.deleteSelected();

    ClassDiagramModel_V001 model = modelOf(editing);
    assertEquals(0, model.links().size());
    assertEquals(0, model.anchorLines().size());
    assertEquals(1, model.classes().size());
    assertFalse(editing.hasSelection());
  }

  /** While changes are tracked, a link is marked as removed, with its anchor line. */
  @Test
  void trackedDeleteMarksLinkRemoved() throws ClassDiagramParseException {
    host.trackedChangeSet = "yellow";
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(centerOf(editing));

    editing.deleteSelected();

    ClassDiagramModel_V001 model = modelOf(editing);
    assertEquals(ChangeType_V001.REMOVED, model.links().get(0).change.type);
    assertEquals(ChangeType_V001.REMOVED, model.anchorLines().get(0).change.type);
  }

  /** A link which the tracked change set has added is gone at once. */
  @Test
  void trackedDeleteOfAddedLinkRemovesIt() throws ClassDiagramParseException {
    host.trackedChangeSet = "yellow";
    DiagramEditing editing = new DiagramEditing(SOURCE.replace("link (c1c1c1c1)", "link (c1c1c1c1) change(added, yellow)"), host);
    editing.selectAt(centerOf(editing));

    editing.deleteSelected();

    assertEquals(0, modelOf(editing).links().size());
  }

  /** A double click on a link opens what it leads to and changes nothing in the diagram. */
  @Test
  void doubleClickOpensTheDiagram() throws ClassDiagramParseException {
    host.openableDiagrams.add("bbbbbbbb");
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    PointerControl control = new PointerControl(editing, () -> { }, text -> { }, freeBox -> { }, link -> { }, at -> { }, pixels -> pixels);

    control.doubleClicked(centerOf(editing));

    assertEquals(List.of("bbbbbbbb"), host.openedDiagrams);
    assertTrue(host.reportedSources.isEmpty());
  }

  /** The context menu of a link is asked for where the link is. */
  @Test
  void contextMenuIsAskedForOnALink() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    List<Point2D> asked = new ArrayList<>();
    PointerControl control = new PointerControl(editing, () -> { }, text -> { }, freeBox -> { }, link -> { }, asked::add, pixels -> pixels);

    control.contextMenuRequested(centerOf(editing));
    control.contextMenuRequested(new Point2D.Double(600, 600));

    assertEquals(2, asked.size());
    assertNull(editing.selectedLink());
  }

  /** A link to a diagram of the model can be shown in the model, and only if the host has a model. */
  @Test
  void targetCanBeShownInTheModel() throws ClassDiagramParseException {
    host.openableDiagrams.add("bbbbbbbb");
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(centerOf(editing));
    assertFalse(editing.linkEditing().canShowSelectedLinkTargetInModel());

    host.canShowInModel = true;
    assertTrue(editing.linkEditing().canShowSelectedLinkTargetInModel());
    editing.linkEditing().showSelectedLinkTargetInModel();

    assertEquals(List.of("bbbbbbbb"), host.shownInModel);
  }

  /** A link to a diagram which the host can open opens it. */
  @Test
  void openLeadsToTheDiagram() throws ClassDiagramParseException {
    host.openableDiagrams.add("bbbbbbbb");
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(centerOf(editing));

    assertTrue(editing.linkEditing().canOpenSelectedLink());
    editing.linkEditing().openSelectedLink();

    assertEquals(List.of("bbbbbbbb"), host.openedDiagrams);
    assertTrue(host.reportedSources.isEmpty());
  }

  /** A link whose target the host doesn't know can't be opened. */
  @Test
  void unknownTargetCannotBeOpened() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(centerOf(editing));

    assertFalse(editing.linkEditing().canOpenSelectedLink());
    editing.linkEditing().openSelectedLink();

    assertTrue(host.openedDiagrams.isEmpty());
  }

  /** A link to anything but a diagram of the document can't be opened yet. */
  @Test
  void foreignLinkCannotBeOpened() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(
      "classdiagram {\n  link at(300, 300) \"http://example.org\" \"Wiki\"\n  " + BOOK + "\n}", host);
    editing.selectAt(centerOf(editing));

    assertNotNull(editing.selectedLink());
    assertFalse(editing.linkEditing().canOpenSelectedLink());
  }
}
