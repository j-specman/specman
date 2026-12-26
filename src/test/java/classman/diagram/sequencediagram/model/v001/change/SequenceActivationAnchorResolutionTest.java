package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SequenceActivationAnchorResolutionTest {
  private static final String LIFELINES = """
      lifeline A (aaaaaaaa)
      lifeline B (bbbbbbbb)
      """;
  private static final String BAR = """
      message (11111111) aaaaaaaa -> bbbbbbbb
      return (22222222) bbbbbbbb -> aaaaaaaa
      activation (cccccccc) bbbbbbbb from 11111111 to 22222222
      note (33333333) "n"
      anchor (a0000001) 33333333 -- cccccccc
      """;

  private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();
  private final SequenceElementDeleter_V001 deleter = new SequenceElementDeleter_V001();

  private static SequenceDiagramModel_V001 diagram(String lifelines, String elements)
      throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse("sequencediagram {\n" + lifelines + elements + "}\n");
  }

  private static AbstractElementModel_V001 element(SequenceDiagramModel_V001 model, String id) {
    return model.elements.stream().filter(element -> id.equals(element.id)).findFirst().orElseThrow();
  }

  private static List<String> lineIds(SequenceDiagramModel_V001 model) {
    return model.anchorLines().stream().map(line -> line.id).toList();
  }

  /** Without tracking, an activation goes with the lines which lead to it. */
  @Test
  void deletedActivationTakesItsLines() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram(LIFELINES, BAR);

    deleter.delete(model, element(model, "cccccccc"));

    assertEquals(List.of(), lineIds(model));
  }

  /** Tracked, the lines of a deleted activation are marked as removed with it. */
  @Test
  void trackedActivationMarksItsLines() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram(LIFELINES, BAR);

    deleter.delete(model, element(model, "cccccccc"), "blue");

    assertEquals("blue", element(model, "a0000001").change.changeSet);
    assertEquals("blue", element(model, "cccccccc").change.changeSet);
  }

  /** Accepting the removal of an activation takes its lines along. */
  @Test
  void acceptedRemovedActivationTakesItsLines() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram(LIFELINES, BAR.replace("activation (cccccccc)",
      "activation (cccccccc) change(removed, blue)"));

    resolver.accept(model, "blue");

    assertEquals(List.of(), lineIds(model));
  }

  /** A bar can't stay without the message which starts it if no other message hangs at it: when that message goes,
   * the lines to the bar go too. */
  @Test
  void rejectedStartingMessageTakesTheLinesOfItsBar() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram(LIFELINES, """
        message (11111111) change(added, blue) aaaaaaaa -> bbbbbbbb
        activation (cccccccc) bbbbbbbb from 11111111
        note (33333333) "n"
        anchor (a0000001) 33333333 -- cccccccc
        """);

    resolver.reject(model, "blue");

    assertEquals(List.of(), lineIds(model));
  }

  /** A bar goes with its lifeline, and so do the lines which lead to it. */
  @Test
  void rejectedLifelineTakesTheLinesOfItsBars() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram(LIFELINES.replace("lifeline B (bbbbbbbb)",
      "lifeline B (bbbbbbbb) change(added, blue)"), BAR);

    resolver.reject(model, "blue");

    assertEquals(List.of(), lineIds(model));
  }
}
