package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SequenceTaggedValueResolutionTest {
  private static final String MARKED = """
      sequencediagram {
          lifeline A (aaaaaaaa) {NEW=1 change(added, blue), GONE=2 change(removed, blue), KEY2 was(blue, KEY1)=x, V=new was(blue, old), N=1 was(blue)}
          lifeline B (bbbbbbbb) {OTHER=1 change(added, pink)}
      }
      """;

  private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();

  private static SequenceDiagramModel_V001 marked() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(MARKED);
  }

  private static List<String> keys(LifelineModel_V001 lifeline) {
    return lifeline.taggedValues.stream().map(tag -> tag.key).toList();
  }

  /** Accepting keeps an added tag, drops a removed one and keeps the new key and value. */
  @Test
  void accepted() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.accept(model, "blue");

    LifelineModel_V001 a = model.lifelines().get(0);
    assertEquals(List.of("NEW", "KEY2", "V", "N"), keys(a));
    assertNull(a.taggedValues.get(0).change);
    assertNull(a.taggedValues.get(1).keyChange);
    assertEquals("new", a.taggedValues.get(2).value);
    assertNull(a.taggedValues.get(2).valueChange);
    assertEquals("1", a.taggedValues.get(3).value);
  }

  /** Rejecting drops an added tag, keeps a removed one, brings the old key and value back, and a value which had
   * none before is gone. */
  @Test
  void rejected() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.reject(model, "blue");

    LifelineModel_V001 a = model.lifelines().get(0);
    assertEquals(List.of("GONE", "KEY1", "V", "N"), keys(a));
    assertNull(a.taggedValues.get(0).change);
    assertEquals("old", a.taggedValues.get(2).value);
    assertNull(a.taggedValues.get(3).value);
  }

  /** The marks of other change sets stay as they are. */
  @Test
  void otherChangeSetsStay() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.accept(model, "blue");

    TaggedValueModel_V001 other = model.lifelines().get(1).taggedValues.get(0);
    assertEquals(ChangeType_V001.ADDED, other.change.type);
    assertEquals("pink", other.change.changeSet);
  }

  /** Renaming a change set renames the marks of the tags, of the tag and of its key and value. */
  @Test
  void renamed() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    new SequenceChangeSetRenamer_V001().rename(model, "blue", "green");

    LifelineModel_V001 a = model.lifelines().get(0);
    assertEquals("green", a.taggedValues.get(0).change.changeSet);
    assertEquals("green", a.taggedValues.get(2).keyChange.changeSet);
    assertEquals("green", a.taggedValues.get(3).valueChange.changeSet);
    assertEquals("pink", model.lifelines().get(1).taggedValues.get(0).change.changeSet);
  }
}
