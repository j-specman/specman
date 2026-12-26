package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class SequenceSourceMarksTest {
  private static final String MARKED = """
      sequencediagram {
          lifeline A was(blue, Alpha) (aaaaaaaa) : T was(blue, S)
          lifeline B (bbbbbbbb) change(added, blue)
          message change(added, blue) aaaaaaaa -> bbbbbbbb "go" was(blue, old)
      }
      """;

  private final SequenceSourceMarks_V001 marks = new SequenceSourceMarks_V001();

  /** Renaming gives all element marks and text marks of the change set the new name. */
  @Test
  void renamed() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(marks.renamed(MARKED, "blue", "pink"));

    assertEquals("pink", model.lifelines().get(0).nameChange.changeSet);
    assertEquals("pink", model.lifelines().get(0).typeChange.changeSet);
    assertEquals("pink", model.lifelines().get(1).change.changeSet);
    assertEquals("pink", model.messages().get(0).change.changeSet);
    assertEquals("pink", model.messages().get(0).textChange.changeSet);
    assertEquals("old", model.messages().get(0).textChange.backup);
  }

  /** A source without marks of the change set stays as it is, with its formatting, and so does one which can't be read. */
  @Test
  void untouchedSources() {
    String plain = "sequencediagram   {  lifeline A (aaaaaaaa)  }";
    String broken = "sequencediagram { lifeline }";

    assertSame(plain, marks.accepted(plain, "blue"));
    assertSame(broken, marks.rejected(broken, "blue"));
    assertSame(plain, marks.renamed(plain, "blue", "pink"));
  }

  /** The source which is written after accepting has no marks of the change set any more. */
  @Test
  void acceptedSource() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(marks.accepted(MARKED, "blue"));

    assertEquals(2, model.lifelines().size());
    assertNull(model.lifelines().get(1).change);
    assertEquals("A", model.lifelines().get(0).name);
  }
}
