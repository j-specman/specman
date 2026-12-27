package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** A lifeline which gets another stereotype loses the tagged values which only the stereotype it had defined a key for,
 * as a class does: those whose key is one of the keys of the former stereotype and not one of the keys of the new one. */
class SequenceStereotypeChangeTaggedValuesTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100) <<:Entity>> {TABLENAME=kunde, OWNER=x, color=red}\n"
    + "  lifeline B (22222222) at(240)\n}";

  private RecordingSequenceEditorHost host;
  private SequenceDiagramEditing editing;

  private void open() throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(SOURCE);
    host.stereotypeConfigs = List.of("Entity", "Boundary");
    host.tagKeys.put("Entity", List.of("TABLENAME", "OWNER"));
    host.tagKeys.put("Boundary", List.of("OWNER", "URL"));
    editing = new SequenceDiagramEditing(SOURCE, host);
  }

  private LifelineModel_V001 lifeline() {
    return editing.model().lifelines().get(0);
  }

  private List<String> keys() {
    return lifeline().taggedValues.stream().map(tag -> tag.key).toList();
  }

  @Test
  void keysOnlyOfTheFormerStereotypeGo() throws Exception {
    open();

    editing.setStereotypeConfig(lifeline(), "Boundary");

    assertEquals(List.of("OWNER", "color"), keys());
  }

  @Test
  void removingTheStereotypeTakesAllKeysOfIt() throws Exception {
    open();

    editing.removeStereotype(lifeline());

    assertEquals(List.of("color"), keys());
  }

  @Test
  void freeTextStereotypeTakesTheKeysOfTheFormerOneToo() throws Exception {
    open();

    editing.setStereotypeText(lifeline(), "Whatever");

    assertEquals(List.of("color"), keys());
  }

  @Test
  void sameStereotypeKeepsEverything() throws Exception {
    open();

    editing.setStereotypeConfig(lifeline(), "Entity");

    assertEquals(List.of("TABLENAME", "OWNER", "color"), keys());
  }

  @Test
  void trackedChangesMarkTheRemovedOnes() throws Exception {
    open();
    host.trackedChangeSet = "yellow";

    editing.setStereotypeConfig(lifeline(), "Boundary");

    assertEquals("TABLENAME", lifeline().taggedValues.get(0).key);
    assertNotNull(lifeline().taggedValues.get(0).change);
    assertEquals(ChangeType_V001.REMOVED, lifeline().taggedValues.get(0).change.type);
    assertNull(lifeline().taggedValues.get(1).change);
    assertNull(lifeline().taggedValues.get(2).change);
  }

  /** A lifeline without a tagged value, and a fragment, are changed as before. */
  @Test
  void lifelineWithoutTaggedValuesIsUnaffected() throws Exception {
    open();
    LifelineModel_V001 other = editing.model().lifelines().get(1);

    editing.setStereotypeConfig(other, "Boundary");

    assertEquals("Boundary", editing.stereotypeConfigOf(other));
    assertEquals(1, host.reportedCount());
  }
}
