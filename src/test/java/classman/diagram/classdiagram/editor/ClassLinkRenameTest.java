package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.common.editor.InlineTextSpec;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.model.v001.LinkModel_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The name under the icon of a link is typed into a field which lies over it, and the rename is one operation. */
class ClassLinkRenameTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "classdiagram {\n"
    + "  link (c1c1c1c1) at(300, 300) <<sequencediagram>> \"classman://#bbbbbbbb,Konto eroeffnen\"\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();

  private DiagramEditing selectedLinkEditing(String source) throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(source, host);
    Rectangle2D frame = editing.scene().linkAreas.get(0).frame;
    editing.selectAt(new Point2D.Double(frame.getCenterX(), frame.getCenterY()), 4);
    return editing;
  }

  private static String nameOf(DiagramEditing editing) throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source()).links().get(0).name;
  }

  /** The field starts with the shown name and lies over the name, below the icon. */
  @Test
  void fieldLiesOverName() throws ClassDiagramParseException {
    DiagramEditing editing = selectedLinkEditing(SOURCE);
    LinkArea area = editing.scene().linkAreas.get(0);

    InlineTextSpec spec = editing.linkEditing().nameSpecOf(editing.selectedLink());

    assertEquals("Konto eroeffnen", spec.content);
    assertTrue(area.hull.get(1).contains(spec.textArea));
    assertTrue(spec.singleLine);
    assertTrue(spec.centered);
  }

  /** A typed name is the name of the link, as one operation. */
  @Test
  void typedNameIsTheName() throws ClassDiagramParseException {
    DiagramEditing editing = selectedLinkEditing(SOURCE);

    editing.linkEditing().setName(editing.selectedLink(), "Mein Name");

    assertEquals("Mein Name", nameOf(editing));
    assertEquals(1, host.reportedSources.size());
    assertTrue(editing.canUndo());
  }

  /** The name which the diagram has gives back the link without a name, and typing what is shown changes nothing. */
  @Test
  void nameOfDiagramTakesNameAway() throws ClassDiagramParseException {
    DiagramEditing editing = selectedLinkEditing(SOURCE.replace("\"\n}", "\" \"Mein Name\"\n}"));

    editing.linkEditing().setName(editing.selectedLink(), "Konto eroeffnen");

    assertNull(nameOf(editing));

    editing.linkEditing().setName(editing.selectedLink(), "Konto eroeffnen");

    assertEquals(1, host.reportedSources.size());
  }

  /** While changes are tracked, a link which a change set has removed keeps its name. */
  @Test
  void removedLinkIsNotRenamed() throws ClassDiagramParseException {
    DiagramEditing editing = selectedLinkEditing(
      SOURCE.replace("at(300, 300)", "change(removed, yellow) at(300, 300)"));

    assertFalse(editing.linkEditing().canRenameSelectedLink());
    editing.linkEditing().setName(editing.selectedLink(), "Mein Name");

    assertNull(nameOf(editing));
  }

  private final List<LinkModel_V001> renamed = new ArrayList<>();

  private PointerControl control(DiagramEditing editing) {
    return new PointerControl(editing, () -> { }, text -> { }, freeBox -> { }, renamed::add, at -> { }, pixels -> pixels);
  }

  /** A double click on the name of a link lets the user change the name, it doesn't open the diagram. */
  @Test
  void doubleClickOnNameRenames() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    Rectangle2D name = editing.scene().linkAreas.get(0).hull.get(1);

    control(editing).doubleClicked(new Point2D.Double(name.getCenterX(), name.getCenterY()));

    assertEquals(List.of(editing.selectedLink()), renamed);
    assertTrue(host.openedDiagrams.isEmpty());
  }

  /** A double click on the icon of a link opens the diagram, it doesn't change the name. */
  @Test
  void doubleClickOnIconOpens() throws ClassDiagramParseException {
    host.openableDiagrams.add("bbbbbbbb");
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    Rectangle2D icon = editing.scene().linkAreas.get(0).hull.get(0);

    control(editing).doubleClicked(new Point2D.Double(icon.getCenterX(), icon.getCenterY()));

    assertEquals(List.of("bbbbbbbb"), host.openedDiagrams);
    assertTrue(renamed.isEmpty());
  }
}
