package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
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

  /** The stereotype of a fragment goes through the same resolution as the one of a lifeline. */
  @Test
  void fragmentStereotypeIsResolved() throws SequenceDiagramParseException {
    String source = """
        sequencediagram {
            lifeline A (aaaaaaaa)
            fragment alt <<Entity>> (a1a1a1a1) change(added, blue) { operand { } }
            fragment alt <<Entity>> (b1b1b1b1) change(removed, blue) { operand { } }
            fragment alt <<Table>> was(blue, Entity) { operand { } }
        }
        """;
    SequenceDiagramModel_V001 accepted = new SequenceDiagramParser_V001().parse(source);
    SequenceDiagramModel_V001 rejected = new SequenceDiagramParser_V001().parse(source);

    resolver.accept(accepted, "blue");
    resolver.reject(rejected, "blue");

    assertEquals("Entity", accepted.fragments().get(0).stereotype);
    assertNull(accepted.fragments().get(0).stereotypeElementChange);
    assertNull(accepted.fragments().get(1).stereotype);
    assertNull(accepted.fragments().get(1).stereotypeId);
    assertEquals("Table", accepted.fragments().get(2).stereotype);
    assertNull(rejected.fragments().get(0).stereotype);
    assertEquals("Entity", rejected.fragments().get(1).stereotype);
    assertEquals("Entity", rejected.fragments().get(2).stereotype);
  }

  /** Renaming a change set renames the marks of the stereotype of a fragment too. */
  @Test
  void fragmentMarkIsRenamed() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(
      "sequencediagram { lifeline A (aaaaaaaa) fragment alt <<Entity>> change(added, blue) { operand { } } }");

    new SequenceChangeSetRenamer_V001().rename(model, "blue", "green");

    assertEquals("green", model.fragments().get(0).stereotypeElementChange.changeSet);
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
