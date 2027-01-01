package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.LinkArea;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A link of a sequence diagram is selected by a click on its icon or its name, moved, deleted and opened. */
class SeqLinkEditingTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String LINK = "link (c1c1c1c1) at(400, 300) <<classdiagram>> \"classman://#bbbbbbbb,Kunden\"";
  private static final String LIFELINES = "lifeline A (11111111) at(100)\n  lifeline B (22222222)\n"
    + "  message 11111111 -> 22222222 \"go\"";
  private static final String ANCHOR = "anchor c1c1c1c1 -- 22222222";
  private static final String SOURCE = "sequencediagram {\n  " + LIFELINES + "\n  " + LINK + "\n  " + ANCHOR + "\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private static Point2D centerOf(SequenceDiagramEditing editing) {
    Rectangle2D frame = editing.layout().linkAreas.get(0).frame;
    return new Point2D.Double(frame.getCenterX(), frame.getCenterY());
  }

  private static SequenceDiagramModel_V001 modelOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private static SequencePointerControl pointer(SequenceDiagramEditing editing, Consumer<LinkModel_V001> renaming,
                                                Consumer<Point2D> menuAsked) {
    return new SequencePointerControl(editing, () -> { }, () -> { }, area -> { }, note -> { }, name -> { },
      type -> { }, lifeline -> { }, tag -> { }, target -> { }, freeBox -> { }, renaming, menuAsked, pixels -> pixels);
  }

  private SequenceDiagramEditing open(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(source, host);
  }

  /** A link to a diagram which the model does not have shows the problem icon, one to a diagram it has keeps its icon. */
  @Test
  void brokenLinkShowsProblemIcon() throws SequenceDiagramParseException {
    host.linkTargets = id -> false;
    assertTrue(hasProblemIcon(open(SOURCE)));
    host.linkTargets = id -> true;
    assertFalse(hasProblemIcon(open(SOURCE)));
  }

  private static boolean hasProblemIcon(SequenceDiagramEditing editing) {
    return editing.scene().elements.stream().anyMatch(element ->
      element instanceof classman.diagram.common.render.SceneVectorImage image
        && image.image == classman.diagram.common.render.ProblemIcon.get());
  }

  /** A press on a link selects it, and the mark of the selection is the frame of the link. */
  @Test
  void clickSelectsLink() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    LinkArea area = editing.layout().linkAreas.get(0);

    editing.selectAt(centerOf(editing), TOLERANCE);

    assertNotNull(editing.selectedLink());
    assertEquals(List.of(area.frame), editing.selectionMarks().frames);
    assertTrue(editing.hasSelection());
  }

  /** A press beside the link selects nothing. */
  @Test
  void clickBesideSelectsNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOf(editing), TOLERANCE);

    editing.selectAt(new Point2D.Double(700, 700), TOLERANCE);

    assertNull(editing.selectedLink());
    assertFalse(editing.hasSelection());
  }

  /** A link which lies over a note is drawn above it, so it is the one which a press hits. */
  @Test
  void linkOverNoteIsHitFirst() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open("sequencediagram {\n  " + LIFELINES + "\n  note (a1a1a1a1) at(390, 290) \"over\"\n  "
      + LINK + "\n}");

    editing.selectAt(centerOf(editing), TOLERANCE);

    assertNotNull(editing.selectedLink());
    assertNull(editing.selectedNote());
  }

  /** Dragging a link moves it by the distance, as one operation, and nothing else changes. */
  @Test
  void dragMovesLink() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    Point2D start = centerOf(editing);
    editing.selectAt(start, TOLERANCE);

    editing.startDrag(start, TOLERANCE);
    editing.dragTo(new Point2D.Double(start.getX() + 100, start.getY() + 50));
    editing.endDrag();

    SequenceDiagramModel_V001 model = modelOf(editing);
    assertEquals(500, model.links().get(0).x);
    assertEquals(350, model.links().get(0).y);
    assertEquals(2, model.lifelines().size());
    assertEquals(1, host.reportedCount());
  }

  /** A link doesn't leave the diagram at its left and upper edge. */
  @Test
  void dragStopsAtTopLeftEdge() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    Point2D start = centerOf(editing);
    editing.selectAt(start, TOLERANCE);

    editing.startDrag(start, TOLERANCE);
    editing.dragTo(new Point2D.Double(start.getX() - 1000, start.getY() - 1000));
    editing.endDrag();

    assertEquals(0, modelOf(editing).links().get(0).x);
    assertEquals(0, modelOf(editing).links().get(0).y);
  }

  /** A press which doesn't move the mouse changes nothing. */
  @Test
  void clickWithoutMovingReportsNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    Point2D start = centerOf(editing);
    editing.selectAt(start, TOLERANCE);

    editing.startDrag(start, TOLERANCE);
    editing.endDrag();

    assertEquals(0, host.reportedCount());
  }

  /** Cancelling the drag puts the link back. */
  @Test
  void cancelPutsLinkBack() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    Point2D start = centerOf(editing);
    editing.selectAt(start, TOLERANCE);

    editing.startDrag(start, TOLERANCE);
    editing.dragTo(new Point2D.Double(start.getX() + 100, start.getY() + 50));
    editing.cancelDrag();

    assertEquals(400, editing.model().links().get(0).x);
    assertEquals(0, host.reportedCount());
  }

  /** The arrow keys move the selected link. */
  @Test
  void nudgeMovesLink() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOf(editing), TOLERANCE);

    assertTrue(editing.canNudge(10, -5));
    editing.nudgeSelected(10, -5);

    assertEquals(410, modelOf(editing).links().get(0).x);
    assertEquals(295, modelOf(editing).links().get(0).y);
  }

  /** Delete takes the link with the anchor line which starts at it and leaves the lifeline. */
  @Test
  void deleteTakesLinkAndItsAnchor() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOf(editing), TOLERANCE);

    editing.deleteSelected();

    SequenceDiagramModel_V001 model = modelOf(editing);
    assertEquals(0, model.links().size());
    assertEquals(0, model.anchorLines().size());
    assertEquals(2, model.lifelines().size());
    assertFalse(editing.hasSelection());
  }

  /** While changes are tracked, a link is marked as removed, with its anchor line. */
  @Test
  void trackedDeleteMarksLinkRemoved() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOf(editing), TOLERANCE);

    editing.deleteSelected();

    SequenceDiagramModel_V001 model = modelOf(editing);
    assertEquals(ChangeType_V001.REMOVED, model.links().get(0).change.type);
    assertEquals(ChangeType_V001.REMOVED, model.anchorLines().get(0).change.type);
  }

  /** Opening the diagram which the link leads to asks the host, and changes nothing in the diagram. */
  @Test
  void openAsksTheHost() throws SequenceDiagramParseException {
    host.openableDiagrams.add("bbbbbbbb");
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOf(editing), TOLERANCE);

    assertTrue(editing.linkEditing().canOpenSelectedLink());
    editing.linkEditing().openSelectedLink();

    assertEquals(List.of("bbbbbbbb"), host.openedDiagrams);
    assertEquals(0, host.reportedCount());
  }

  /** A host which can't show the diagram makes no Open. */
  @Test
  void noOpenWithoutHostSupport() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOf(editing), TOLERANCE);

    assertFalse(editing.linkEditing().canOpenSelectedLink());
    editing.linkEditing().openSelectedLink();

    assertTrue(host.openedDiagrams.isEmpty());
  }

  /** The target can be shown in the model if the host has one. */
  @Test
  void targetCanBeShownInTheModel() throws SequenceDiagramParseException {
    host.openableDiagrams.add("bbbbbbbb");
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOf(editing), TOLERANCE);
    assertFalse(editing.linkEditing().canShowSelectedLinkTargetInModel());

    host.canShowInModel = true;
    editing.linkEditing().showSelectedLinkTargetInModel();

    assertEquals(List.of("bbbbbbbb"), host.shownInModel);
  }

  /** A double click on the icon of a link opens what it leads to, and changes nothing in the diagram. */
  @Test
  void doubleClickOnIconOpensTheDiagram() throws SequenceDiagramParseException {
    host.openableDiagrams.add("bbbbbbbb");
    SequenceDiagramEditing editing = open(SOURCE);
    SequencePointerControl control = pointer(editing, link -> { }, at -> { });
    Rectangle2D icon = editing.layout().linkAreas.get(0).hull.get(0);

    control.doubleClicked(new Point2D.Double(icon.getCenterX(), icon.getCenterY()));

    assertEquals(List.of("bbbbbbbb"), host.openedDiagrams);
    assertEquals(0, host.reportedCount());
  }

  /** A double click on the name of a link lets the user change it. */
  @Test
  void doubleClickOnNameRenames() throws SequenceDiagramParseException {
    host.openableDiagrams.add("bbbbbbbb");
    SequenceDiagramEditing editing = open(SOURCE);
    List<LinkModel_V001> renamed = new ArrayList<>();
    SequencePointerControl control = pointer(editing, renamed::add, at -> { });
    Rectangle2D name = editing.layout().linkAreas.get(0).hull.get(1);

    control.doubleClicked(new Point2D.Double(name.getCenterX(), name.getCenterY()));

    assertEquals(1, renamed.size());
    assertTrue(host.openedDiagrams.isEmpty());
  }

  /** The context menu is asked for where the link is, and the link is selected. */
  @Test
  void contextMenuIsAskedForOnALink() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    List<Point2D> asked = new ArrayList<>();
    SequencePointerControl control = pointer(editing, link -> { }, asked::add);

    control.contextMenuRequested(centerOf(editing));

    assertEquals(1, asked.size());
    assertNotNull(editing.selectedLink());
  }
}
