package classman.diagram.sequencediagram.model.v001;

import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SequenceFragmentModelTest {
  private static final String NESTED = "sequencediagram (d0000000) {\n"
      + "lifeline A (11111111)\nlifeline B (22222222)\n"
      + "fragment (fffffff1) alt {\n"
      + "  operand (0f000001) { message (aaaaaaa1) 11111111 -> 22222222 \"one\"\n"
      + "    fragment (fffffff2) opt { operand (0f000002) { destroy (ddddddd1) 22222222 } } }\n"
      + "}\n"
      + "note (bbbbbbb1) \"after\"\n}";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();

  /** Every element is visited depth first: a fragment, its operands, what stands inside of them, then what follows. */
  @Test
  void allElementsDepthFirst() throws Exception {
    SequenceDiagramModel_V001 model = parser.parse(NESTED);

    assertEquals(List.of("11111111", "22222222", "fffffff1", "0f000001", "aaaaaaa1", "fffffff2", "0f000002", "ddddddd1",
        "bbbbbbb1"), model.allElements().stream().map(element -> element.id).toList());
  }

  /** The IDs inside of fragments are taken too, so that a new element never gets one of them. */
  @Test
  void usedIdsInsideOfFragments() throws Exception {
    SequenceDiagramModel_V001 model = parser.parse(NESTED);

    assertEquals(Set.of("d0000000", "11111111", "22222222", "fffffff1", "0f000001", "aaaaaaa1", "fffffff2", "0f000002",
        "ddddddd1", "bbbbbbb1"), model.usedIds());
  }

  /** The lifelines inside are the ends of the messages and the destroys, also in nested fragments, each once. */
  @Test
  void lifelineIdsInside() throws Exception {
    SequenceDiagramModel_V001 model = parser.parse(NESTED);

    assertEquals(List.of("11111111", "22222222"), List.copyOf(model.fragments().get(0).lifelineIdsInside()));
    assertEquals(List.of("22222222"), List.copyOf(model.fragments().get(1).lifelineIdsInside()));
  }

  /** The timeline holds the messages and destroys only, the fragments are the structure around them. */
  @Test
  void timelineWithoutFragments() throws Exception {
    SequenceDiagramModel_V001 model = parser.parse(NESTED);

    assertEquals(List.of("aaaaaaa1", "ddddddd1"), model.timeline().stream().map(event -> event.id).toList());
  }
}
