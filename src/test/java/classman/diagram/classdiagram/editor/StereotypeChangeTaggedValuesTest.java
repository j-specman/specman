package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.render.SceneTextArea;
import classman.diagram.common.render.StereotypeLook;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.TaggedValueModel_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** A class which gets another stereotype loses the tagged values which only the stereotype it had defined a key for: those
 * whose key is one of the keys of the former stereotype, and not one of the keys of the new one. Tagged values with a key of
 * their own stay, and so do those whose key the new stereotype has too. */
class StereotypeChangeTaggedValuesTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "classdiagram {\n  class A (11111111) at(10, 60) <<:Entity>> "
    + "{TABLENAME=kunde, OWNER=x, color=red}\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();
  private DiagramEditing editing;

  private void open(String source) throws ClassDiagramParseException {
    host.stereotypeLooks.put("Entity", new StereotypeLook("Entity", null));
    host.stereotypeLooks.put("Boundary", new StereotypeLook("Boundary", null));
    host.stereotypeLooks.put("Plain", new StereotypeLook("Plain", null));
    host.tagKeys.put("Entity", List.of("TABLENAME", "OWNER"));
    host.tagKeys.put("Boundary", List.of("OWNER", "URL"));
    editing = new DiagramEditing(source, host);
    Rectangle2D area = editing.scene().elementAreas.get(0).area;
    editing.selectAt(new Point2D.Double(area.getCenterX(), area.getMaxY() - 2));
  }

  private ClassModel_V001 box() {
    return editing.selectedClass();
  }

  private List<String> keys() {
    return box().taggedValues.stream().map(tag -> tag.key).toList();
  }

  /** The key which the new stereotype has too stays, the one which only the former had goes, a free key stays. */
  @Test
  void keysOnlyOfTheFormerStereotypeGo() throws Exception {
    open(SOURCE);

    editing.setStereotypeConfig(box(), "Boundary");

    assertEquals(List.of("OWNER", "color"), keys());
  }

  @Test
  void removingTheStereotypeTakesAllKeysOfIt() throws Exception {
    open(SOURCE);

    editing.removeStereotype(box());

    assertEquals(List.of("color"), keys());
  }

  /** A free text stereotype has no keys, so the keys of the former one go. */
  @Test
  void freeTextStereotypeTakesTheKeysOfTheFormerOneToo() throws Exception {
    open(SOURCE);
    SceneTextArea row = editing.stereotypeRowForFreeText(box());

    editing.setText(row, "Whatever");

    assertEquals(List.of("color"), keys());
  }

  /** The same stereotype again changes nothing. */
  @Test
  void sameStereotypeKeepsEverything() throws Exception {
    open(SOURCE);

    editing.setStereotypeConfig(box(), "Entity");

    assertEquals(List.of("TABLENAME", "OWNER", "color"), keys());
  }

  /** A class without a stereotype which refers to a configuration has no keys which could go. */
  @Test
  void classWithoutConfigLosesNothing() throws Exception {
    open("classdiagram {\n  class A (11111111) at(10, 60) {TABLENAME=kunde, color=red}\n}");

    editing.setStereotypeConfig(box(), "Boundary");

    assertEquals(List.of("TABLENAME", "color"), keys());
  }

  /** While changes are tracked a tagged value which goes is marked as removed and stays, as any deletion does. */
  @Test
  void trackedChangesMarkTheRemovedOnes() throws Exception {
    open(SOURCE);
    host.trackChanges(true);

    editing.setStereotypeConfig(box(), "Boundary");

    TaggedValueModel_V001 tablename = box().taggedValues.get(0);
    assertEquals("TABLENAME", tablename.key);
    assertNotNull(tablename.change);
    assertEquals(ChangeType_V001.REMOVED, tablename.change.type);
    assertNull(box().taggedValues.get(1).change);
    assertNull(box().taggedValues.get(2).change);
  }

  /** The change is one report to the host, so it is one step for undo. */
  @Test
  void oneReportForTheWholeChange() throws Exception {
    open(SOURCE);
    int before = host.reportedSources.size();

    editing.setStereotypeConfig(box(), "Boundary");

    assertEquals(before + 1, host.reportedSources.size());
  }

  /** A tagged value which a change set has removed already stays as it is. */
  @Test
  void alreadyRemovedOnesStayMarked() throws Exception {
    open("classdiagram {\n  class A (11111111) at(10, 60) <<:Entity>> {TABLENAME=kunde change(removed, yellow), color=red}\n}");

    editing.setStereotypeConfig(box(), "Boundary");

    assertEquals(List.of("TABLENAME", "color"), keys());
    assertEquals(ChangeType_V001.REMOVED, box().taggedValues.get(0).change.type);
  }
}
