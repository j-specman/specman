package classman.diagram.common.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.LinkArea;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What every kind of diagram editor does with the selected link is done once: open, show in the model, rename. */
class LinkEditingTest {
  private static final Point2D ON_ICON = new Point2D.Double(30, 20);
  private static final Point2D ON_NAME = new Point2D.Double(30, 60);

  private final List<String> opened = new ArrayList<>();
  private final List<String> shown = new ArrayList<>();
  private boolean canShow = true;
  private boolean canOpen = true;
  private int published;
  private LinkModel_V001 selected = new LinkModel_V001(10, 10, "classman://#bbbbbbbb,Konto");

  private final EditorHost host = new EditorHost() {
    @Override public void sourceChanged(String source) { }
    @Override public String source() { return ""; }
    @Override public void undo() { }
    @Override public void redo() { }
    @Override public String trackedChangeSet() { return null; }
    @Override public String currentChangeSet() { return null; }
    @Override public void trackChanges(boolean enabled) { }
    @Override public void chooseChangeSet(String name) { }
    @Override public Locale locale() { return Locale.ENGLISH; }
    @Override public boolean confirmDelete(Set<String> ids) { return true; }
    @Override public boolean canShowInModel() { return canShow; }
    @Override public void showInModel(String id) { shown.add(id); }
    @Override public boolean canOpenDiagram(String id) { return canOpen; }
    @Override public void openDiagram(String id) { opened.add(id); }
  };

  private final LinkEditing linkEditing = new LinkEditing(host, () -> selected, this::areaOf, () -> null,
    () -> published++);

  private LinkArea areaOf(LinkModel_V001 link) {
    return new LinkArea(link, new Rectangle2D.Double(10, 10, 80, 70),
      List.of(new Rectangle2D.Double(20, 10, 32, 32), new Rectangle2D.Double(10, 42, 80, 38)));
  }

  /** Opening asks the host for the diagram of the link, and only if the host can show it. */
  @Test
  void openingAsksTheHost() {
    linkEditing.openSelectedLink();
    canOpen = false;
    linkEditing.openSelectedLink();

    assertEquals(List.of("bbbbbbbb"), opened);
    assertFalse(linkEditing.canOpenSelectedLink());
  }

  /** Without a selected link there is nothing to open, show or rename. */
  @Test
  void noLinkNoActions() {
    selected = null;

    assertFalse(linkEditing.canOpenSelectedLink());
    assertFalse(linkEditing.canShowSelectedLinkTargetInModel());
    assertFalse(linkEditing.canRenameSelectedLink());
    assertFalse(linkEditing.isOnNameOfSelectedLink(ON_NAME));
  }

  /** Showing in the model needs a host which has a model, and a diagram which can be opened. */
  @Test
  void showingNeedsAModel() {
    linkEditing.showSelectedLinkTargetInModel();
    canShow = false;
    linkEditing.showSelectedLinkTargetInModel();

    assertEquals(List.of("bbbbbbbb"), shown);
    assertFalse(linkEditing.canShowSelectedLinkTargetInModel());
  }

  /** A click on the name renames, one on the icon opens. */
  @Test
  void doubleClickOnNameRenamesOnIconOpens() {
    List<LinkModel_V001> renamed = new ArrayList<>();

    linkEditing.doubleClickedSelectedLink(ON_NAME, renamed::add);
    linkEditing.doubleClickedSelectedLink(ON_ICON, renamed::add);

    assertEquals(List.of(selected), renamed);
    assertEquals(List.of("bbbbbbbb"), opened);
  }

  /** A link which a change set has removed keeps its name; a double click on the name opens it instead. */
  @Test
  void removedLinkIsNotRenamed() {
    selected.change = new ChangeModel_V001(ChangeType_V001.REMOVED, "yellow");
    List<LinkModel_V001> renamed = new ArrayList<>();

    linkEditing.doubleClickedSelectedLink(ON_NAME, renamed::add);
    linkEditing.renameSelectedLink(renamed::add);
    linkEditing.setName(selected, "Mein Name");

    assertTrue(renamed.isEmpty());
    assertEquals(List.of("bbbbbbbb"), opened);
    assertEquals(0, published);
    assertNull(selected.name);
  }

  /** A new name is one operation, the same name again is none. */
  @Test
  void nameIsSetOnceIfChanged() {
    linkEditing.setName(selected, "Mein Name");
    linkEditing.setName(selected, "Mein Name");

    assertEquals("Mein Name", selected.name);
    assertEquals(1, published);
  }

  /** The field of the name lies over the name of the link, below the icon. */
  @Test
  void nameFieldLiesOverTheName() {
    InlineTextSpec spec = linkEditing.nameSpecOf(selected);

    assertEquals("Konto", spec.content);
    assertTrue(new Rectangle2D.Double(10, 42, 80, 38).contains(spec.textArea));
  }

  /** The start of a line from a link can't be dragged. */
  @Test
  void lineFromLinkHasNoStartHandle() {
    List<String> handles = List.of("start", "bend", "end");

    assertEquals(List.of("bend", "end"), LinkEditing.draggableHandles(handles, true));
    assertEquals(handles, LinkEditing.draggableHandles(handles, false));
    assertEquals(-1, LinkEditing.draggableHandleIndex(0, true));
    assertEquals(0, LinkEditing.draggableHandleIndex(0, false));
    assertEquals(2, LinkEditing.draggableHandleIndex(2, true));
  }

  /** Dropped diagrams get links below each other, the last one is given back. */
  @Test
  void droppedDiagramsStackBelowEachOther() {
    List<LinkModel_V001> put = new ArrayList<>();

    LinkModel_V001 last = LinkPlacement.linksTo(List.of(new HostDiagram("a", "A", "classdiagram"),
      new HostDiagram("b", "B", "sketchdiagram")), 40, 100, put::add);

    assertEquals(2, put.size());
    assertEquals(100, put.get(0).y);
    assertEquals(100 + LinkPlacement.DROP_STEP, put.get(1).y);
    assertEquals(last, put.get(1));
    assertNull(LinkPlacement.linksTo(List.of(), 0, 0, put::add));
  }
}
