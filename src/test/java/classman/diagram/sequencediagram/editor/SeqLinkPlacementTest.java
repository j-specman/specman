package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.HostDiagram;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A diagram which is dropped onto a sequence diagram becomes a link to it, where it was dropped. */
class SeqLinkPlacementTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n  lifeline A (11111111) at(100)\n}";
  private static final HostDiagram ACCOUNTS = new HostDiagram("bbbbbbbb", "Konto eroeffnen", "sequencediagram");
  private static final HostDiagram OVERVIEW = new HostDiagram("cccccccc", "Uebersicht", "classdiagram");

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private static SequenceDiagramModel_V001 modelOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  /** The link is where the diagram was dropped, leads to it, has the kind of it as stereotype, and is selected. */
  @Test
  void linkStandsWhereItWasDropped() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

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

  /** Dropping is one operation, and the lifeline stays as it is. */
  @Test
  void oneOperation() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.putLinks(List.of(ACCOUNTS), 120, 80);

    assertEquals(1, host.reportedCount());
    assertEquals(1, modelOf(editing).lifelines().size());
  }

  /** Several diagrams become several links, one below the other, each with an ID of its own. */
  @Test
  void severalDiagramsBecomeSeveralLinks() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.putLinks(List.of(ACCOUNTS, OVERVIEW), 120, 80);

    List<LinkModel_V001> links = modelOf(editing).links();
    assertEquals(2, links.size());
    assertEquals(120, links.get(1).x);
    assertTrue(links.get(1).y > links.get(0).y);
    assertTrue(!links.get(0).id.equals(links.get(1).id));
    assertEquals(1, host.reportedCount());
    assertEquals(links.get(1).id, editing.selectedLink().id);
  }

  /** While changes are tracked, the link is marked as added by the change set. */
  @Test
  void trackedLinkIsAdded() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.putLinks(List.of(ACCOUNTS), 120, 80);

    assertEquals(ChangeType_V001.ADDED, modelOf(editing).links().get(0).change.type);
  }

  /** A point left of or above the diagram puts the link at its edge. */
  @Test
  void linkStaysInsideTheDiagram() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.putLinks(List.of(ACCOUNTS), -30, -40);

    assertEquals(0, modelOf(editing).links().get(0).x);
    assertEquals(0, modelOf(editing).links().get(0).y);
  }

  /** No diagrams, no change. */
  @Test
  void nothingDroppedChangesNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.putLinks(List.of(), 120, 80);

    assertEquals(0, host.reportedCount());
  }

  /** The new link can be undone. */
  @Test
  void undoTakesTheLinkAway() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.putLinks(List.of(ACCOUNTS), 120, 80);

    editing.undo();

    assertEquals(SOURCE, editing.source());
  }
}
