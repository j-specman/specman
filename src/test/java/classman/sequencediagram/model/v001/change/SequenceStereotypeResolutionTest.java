package classman.sequencediagram.model.v001.change;

import classman.common.model.v001.ChangeType_V001;
import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SequenceStereotypeResolutionTest {
  private static final String MARKED = """
      sequencediagram {
          lifeline A (aaaaaaaa) <<Entity>> (a1a1a1a1) change(added, blue)
          lifeline B (bbbbbbbb) <<Entity>> (b1b1b1b1) change(removed, blue)
          lifeline C (cccccccc) <<Table>> was(blue, Entity)
          lifeline D (dddddddd) <<Entity>> change(added, pink)
          lifeline E (eeeeeeee) <<Entity>> was(blue)
      }
      """;

  private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();

  private static SequenceDiagramModel_V001 marked() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(MARKED);
  }

  private static LifelineModel_V001 lifeline(SequenceDiagramModel_V001 model, int index) {
    return model.lifelines().get(index);
  }

  /** Accepting keeps an added stereotype and a new text, takes a removed one away with its ID. */
  @Test
  void accepted() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.accept(model, "blue");

    assertEquals("Entity", lifeline(model, 0).stereotype);
    assertNull(lifeline(model, 0).stereotypeElementChange);
    assertEquals("a1a1a1a1", lifeline(model, 0).stereotypeId);
    assertNull(lifeline(model, 1).stereotype);
    assertNull(lifeline(model, 1).stereotypeId);
    assertNull(lifeline(model, 1).stereotypeElementChange);
    assertEquals("Table", lifeline(model, 2).stereotype);
    assertNull(lifeline(model, 2).stereotypeChange);
    assertEquals("Entity", lifeline(model, 4).stereotype);
  }

  /** Rejecting takes an added stereotype away, keeps a removed one, brings the old text back, and a text without a
   * backup is no stereotype. */
  @Test
  void rejected() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.reject(model, "blue");

    assertNull(lifeline(model, 0).stereotype);
    assertNull(lifeline(model, 0).stereotypeId);
    assertEquals("Entity", lifeline(model, 1).stereotype);
    assertNull(lifeline(model, 1).stereotypeElementChange);
    assertEquals("Entity", lifeline(model, 2).stereotype);
    assertNull(lifeline(model, 2).stereotypeChange);
    assertNull(lifeline(model, 4).stereotype);
  }

  /** The marks of other change sets stay as they are. */
  @Test
  void otherChangeSetsStay() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.accept(model, "blue");

    assertEquals(ChangeType_V001.ADDED, lifeline(model, 3).stereotypeElementChange.type);
    assertEquals("pink", lifeline(model, 3).stereotypeElementChange.changeSet);
  }

  /** Renaming a change set renames the marks of the stereotypes, of the element and of the text. */
  @Test
  void renamed() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    new SequenceChangeSetRenamer_V001().rename(model, "blue", "green");

    assertEquals("green", lifeline(model, 0).stereotypeElementChange.changeSet);
    assertEquals("green", lifeline(model, 2).stereotypeChange.changeSet);
    assertEquals("pink", lifeline(model, 3).stereotypeElementChange.changeSet);
  }
}
