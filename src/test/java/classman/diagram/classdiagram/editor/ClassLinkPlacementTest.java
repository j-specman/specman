package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.common.editor.HostDiagram;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A diagram which is dropped onto a class diagram becomes a link to it, where it was dropped. */
class ClassLinkPlacementTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "classdiagram {\n  class Book (04de91aa) at(10, 20)\n}";
  private static final HostDiagram ACCOUNTS = new HostDiagram("bbbbbbbb", "Konto eroeffnen", "sequencediagram");
  private static final HostDiagram OVERVIEW = new HostDiagram("cccccccc", "Uebersicht", "classdiagram");

  private final RecordingEditorHost host = new RecordingEditorHost();

  private static ClassDiagramModel_V001 modelOf(DiagramEditing editing) throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source());
  }

  /** The link is where the diagram was dropped, leads to it, has the kind of it as stereotype, and is selected. */
  @Test
  void linkStandsWhereItWasDropped() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.putLinks(List.of(ACCOUNTS), 120, 80);

    LinkModel_V001 link = modelOf(editing).links().get(0);
    assertEquals(120, link.x);
    assertEquals(80, link.y);
    assertEquals("classman://#bbbbbbbb,Konto eroeffnen", link.url);
    assertEquals("sequencediagram", link.stereotype);
    assertNotNull(link.id);
    assertNull(link.change);
    assertEquals(link.id, editing.selectedLink().id);
  }

  /** Dropping is one operation, and the class stays as it is. */
  @Test
  void oneOperation() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.putLinks(List.of(ACCOUNTS), 120, 80);

    assertEquals(1, host.reportedSources.size());
    assertEquals(1, modelOf(editing).classes().size());
  }

  /** Several diagrams become several links, one below the other, each with an ID of its own. */
  @Test
  void severalDiagramsBecomeSeveralLinks() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.putLinks(List.of(ACCOUNTS, OVERVIEW), 120, 80);

    List<LinkModel_V001> links = modelOf(editing).links();
    assertEquals(2, links.size());
    assertEquals(120, links.get(1).x);
    assertTrue(links.get(1).y > links.get(0).y);
    assertTrue(!links.get(0).id.equals(links.get(1).id));
    assertEquals(1, host.reportedSources.size());
  }

  /** While changes are tracked, the link is marked as added by the change set. */
  @Test
  void trackedLinkIsAdded() throws ClassDiagramParseException {
    host.trackedChangeSet = "yellow";
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.putLinks(List.of(ACCOUNTS), 120, 80);

    LinkModel_V001 link = modelOf(editing).links().get(0);
    assertEquals(ChangeType_V001.ADDED, link.change.type);
    assertEquals("yellow", link.change.changeSet);
  }

  /** Nothing dropped, nothing changes. */
  @Test
  void nothingDroppedChangesNothing() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.putLinks(List.of(), 120, 80);

    assertTrue(host.reportedSources.isEmpty());
  }

  /** The place is not left of or above the diagram. */
  @Test
  void placeIsInsideTheDiagram() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.putLinks(List.of(ACCOUNTS), -30, -5);

    LinkModel_V001 link = modelOf(editing).links().get(0);
    assertEquals(0, link.x);
    assertEquals(0, link.y);
  }
}
