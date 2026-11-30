package classman.sequencediagram.render;

import classman.common.render.FixedTextMeasurer;
import classman.common.render.SceneLine;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;
import classman.sequencediagram.model.v001.change.SequenceChangeResolver_V001;
import classman.sequencediagram.model.v001.change.SequenceElementDeleter_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceDestroyTest {
  private static final String THREE_LIFELINES =
      "lifeline A (11111111)\nlifeline B (22222222)\nlifeline C (33333333)\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramSerializer_V001 serializer = new SequenceDiagramSerializer_V001();
  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());

  private SequenceDiagramModel_V001 parse(String elements) throws SequenceDiagramParseException {
    return parser.parse("sequencediagram {\n" + elements + "\n}");
  }

  private static List<SceneLine> diagonals(SequenceDiagramLayout layout) {
    return layout.scene.elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
        .filter(line -> line.x1 != line.x2 && line.y1 != line.y2).toList();
  }

  /** A destroy has an ID, a change mark and the lifeline, and is written again as it was read. */
  @Test
  void parsedAndWritten() throws Exception {
    String source = THREE_LIFELINES + "destroy (dddddd01) change(added, yellow) 22222222";

    SequenceDiagramModel_V001 model = parse(source);

    assertEquals("22222222", model.destroys().get(0).lifelineId);
    assertEquals("dddddd01", model.destroys().get(0).id);
    assertTrue(serializer.serialize(model).contains("  destroy (dddddd01) change(added, yellow) 22222222\n"));
  }

  /** The destroy takes a row of its own, with the X on the lifeline, which ends there. */
  @Test
  void crossOnTheLifeline() throws Exception {
    SequenceDiagramLayout layout = layouter.laidOut(parse(THREE_LIFELINES
        + "message 11111111 -> 33333333\ndestroy 22222222\nmessage 11111111 -> 33333333"));

    double crossY = (diagonals(layout).get(0).y1 + diagonals(layout).get(0).y2) / 2;
    assertEquals(2, diagonals(layout).size());
    assertEquals(crossY, layout.lifelineAreas.get(1).lineBottom, 0.001);
    assertTrue(crossY > layout.messageAreas.get(0).arrowY);
    assertTrue(crossY < layout.messageAreas.get(1).arrowY);
  }

  /** Nothing may touch a lifeline after its destroy. */
  @Test
  void messageAfterDestroy() throws Exception {
    assertThrows(IllegalArgumentException.class, () -> layouter.laidOut(parse(THREE_LIFELINES
        + "destroy 22222222\nmessage 11111111 -> 22222222")));
    assertThrows(IllegalArgumentException.class, () -> layouter.laidOut(parse(THREE_LIFELINES
        + "destroy 22222222\ndestroy 22222222")));
  }

  /** Rejecting an added lifeline takes its destroy along, accepting a removed destroy removes only it. */
  @Test
  void goesWithItsLifeline() throws Exception {
    SequenceDiagramModel_V001 rejected = parse("lifeline A (11111111) change(added, yellow)\n"
        + "lifeline B (22222222)\ndestroy 11111111\ndestroy 22222222");
    new SequenceChangeResolver_V001().reject(rejected, "yellow");
    assertEquals(1, rejected.destroys().size());

    SequenceDiagramModel_V001 accepted = parse(THREE_LIFELINES + "destroy change(removed, yellow) 22222222");
    new SequenceChangeResolver_V001().accept(accepted, "yellow");
    assertEquals(0, accepted.destroys().size());
    assertEquals(3, accepted.lifelines().size());
  }

  /** Deleting a lifeline in the editor takes its destroy along. */
  @Test
  void deletedWithItsLifeline() throws Exception {
    SequenceDiagramModel_V001 model = parse(THREE_LIFELINES + "destroy 22222222");

    new SequenceElementDeleter_V001().delete(model, model.lifelines().get(1));

    assertEquals(0, model.destroys().size());
  }
}
