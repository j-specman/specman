package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.HostDiagram;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A diagram which is dropped onto a sketch diagram becomes a link to it, where it was dropped, on the grid. */
class SketchLinkPlacementTest {
  private static final String SOURCE = "sketchdiagram (a1b2c3d4) {\n    settings { grid=10 }\n"
    + "    box (b0b0b0b1) at(0, 0) size(100, 60) \"Box\"\n}";
  private static final HostDiagram ACCOUNTS = new HostDiagram("bbbbbbbb", "Konto eroeffnen", "sequencediagram");
  private static final HostDiagram OVERVIEW = new HostDiagram("cccccccc", "Uebersicht", "classdiagram");

  private final RecordingSketchEditorHost host = new RecordingSketchEditorHost(SOURCE);

  private SketchDiagramEditing open(String source) throws SketchDiagramParseException {
    return new SketchDiagramEditing(source, host, new Random(1));
  }

  private SketchDiagramModel_V001 written() throws SketchDiagramParseException {
    return new SketchDiagramParser_V001().parse(host.source());
  }

  /** The link is near where the diagram was dropped, on the grid, leads to the diagram, has the kind of it as stereotype
   * and is selected. */
  @Test
  void linkStandsWhereItWasDropped() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);

    editing.putLinks(List.of(ACCOUNTS), 123, 84);

    LinkModel_V001 link = written().links().get(0);
    assertEquals(120, link.x);
    assertEquals(80, link.y);
    assertEquals("classman://#bbbbbbbb,Konto eroeffnen", link.url);
    assertEquals("sequencediagram", link.stereotype);
    assertNotNull(link.id);
    assertNull(link.change);
    assertEquals(link.id, editing.selectedLink().id);
  }

  /** Dropping is one operation, and the box stays as it is. */
  @Test
  void oneOperation() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);

    editing.putLinks(List.of(ACCOUNTS), 120, 80);

    assertEquals(1, host.reportedCount());
    assertEquals(2, written().elements.size());
  }

  /** Several diagrams become several links, one below the other, each with an ID of its own. */
  @Test
  void severalDiagramsBecomeSeveralLinks() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);

    editing.putLinks(List.of(ACCOUNTS, OVERVIEW), 120, 80);

    List<LinkModel_V001> links = written().links();
    assertEquals(2, links.size());
    assertEquals(120, links.get(1).x);
    assertTrue(links.get(1).y > links.get(0).y);
    assertTrue(!links.get(0).id.equals(links.get(1).id));
    assertEquals(1, host.reportedCount());
    assertEquals(links.get(1).id, editing.selectedLink().id);
  }

  /** While changes are tracked, the link is marked as added by the change set. */
  @Test
  void trackedLinkIsAdded() throws SketchDiagramParseException {
    host.trackedChangeSet = "yellow";
    SketchDiagramEditing editing = open(SOURCE);

    editing.putLinks(List.of(ACCOUNTS), 120, 80);

    assertEquals(ChangeType_V001.ADDED, written().links().get(0).change.type);
  }

  /** A sketch has no edge: a point left of the origin puts the link there. */
  @Test
  void linkMayStandLeftOfTheOrigin() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);

    editing.putLinks(List.of(ACCOUNTS), -30, -40);

    assertEquals(-30, written().links().get(0).x);
    assertEquals(-40, written().links().get(0).y);
  }

  /** An empty diagram gets the usual grid with its first element, like with a box. */
  @Test
  void emptyDiagramGetsAGrid() throws SketchDiagramParseException {
    host.history.set(0, "sketchdiagram (a1b2c3d4) {\n}");
    SketchDiagramEditing editing = open(host.source());

    editing.putLinks(List.of(ACCOUNTS), 13, 13);

    assertEquals(SketchDiagramEditing.DEFAULT_GRID, written().settings.grid);
    assertEquals(16, written().links().get(0).x);
  }

  /** No diagrams, no change. */
  @Test
  void nothingDroppedChangesNothing() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);

    editing.putLinks(List.of(), 120, 80);

    assertEquals(0, host.reportedCount());
  }

  /** The new link can be undone. */
  @Test
  void undoTakesTheLinkAway() throws SketchDiagramParseException {
    SketchDiagramEditing editing = open(SOURCE);
    editing.putLinks(List.of(ACCOUNTS), 120, 80);

    editing.undo();

    assertTrue(written().links().isEmpty());
  }
}
