package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.common.model.v001.change.StereotypeChanger_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LifelineStereotypeChangeTest {
  private final StereotypeChanger_V001 stereotypes = new StereotypeChanger_V001();

  private void setStereotype(LifelineModel_V001 lifeline, String text, String changeSet) {
    stereotypes.set(SequenceTextSlots_V001.stereotypeSlotOf(lifeline), text, changeSet);
  }

  private void setStereotype(LifelineModel_V001 lifeline, String text) {
    setStereotype(lifeline, text, null);
  }

  /** A stereotype which a change set puts on a lifeline is marked as added, a later text is no change of its own. */
  @Test
  void addedWhileTracked() {
    LifelineModel_V001 lifeline = new LifelineModel_V001("Portal");

    setStereotype(lifeline, "Boundary", "blue");
    setStereotype(lifeline, "Control", "blue");

    assertEquals("Control", lifeline.stereotype);
    assertEquals(ChangeType_V001.ADDED, lifeline.stereotypeElementChange.type);
    assertNull(lifeline.stereotypeChange);
  }

  /** The text of an existing stereotype which a change set changes keeps the old text as backup. */
  @Test
  void changedWhileTracked() {
    LifelineModel_V001 lifeline = new LifelineModel_V001("Portal");
    lifeline.stereotype = "Boundary";

    setStereotype(lifeline, "Control", "blue");

    assertEquals("Control", lifeline.stereotype);
    assertEquals("Boundary", lifeline.stereotypeChange.backup);
    assertNull(lifeline.stereotypeElementChange);
  }

  /** A removed stereotype stays struck through, and is gone for good when the change set has added it. */
  @Test
  void removedWhileTracked() {
    LifelineModel_V001 lifeline = new LifelineModel_V001("Portal");
    lifeline.stereotype = "Boundary";
    LifelineModel_V001 added = new LifelineModel_V001("Backend");
    setStereotype(added, "Entity", "blue");

    setStereotype(lifeline, "", "blue");
    setStereotype(added, "", "blue");

    assertEquals("Boundary", lifeline.stereotype);
    assertEquals(ChangeType_V001.REMOVED, lifeline.stereotypeElementChange.type);
    assertNull(added.stereotype);
    assertNull(added.stereotypeElementChange);
  }

  /** Without tracking, the stereotype is simply replaced or taken away together with its ID. */
  @Test
  void changedAndRemovedPlain() {
    LifelineModel_V001 lifeline = new LifelineModel_V001("Portal");
    lifeline.stereotype = "Boundary";
    lifeline.stereotypeId = "e3a1d7c2";

    setStereotype(lifeline, "Control");
    assertEquals("Control", lifeline.stereotype);
    assertNull(lifeline.stereotypeChange);

    setStereotype(lifeline, "");
    assertNull(lifeline.stereotype);
    assertNull(lifeline.stereotypeId);
  }
}
