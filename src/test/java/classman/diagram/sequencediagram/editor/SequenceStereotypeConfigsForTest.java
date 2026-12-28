package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.Metaclass_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The menus of a lifeline and of a fragment ask the host for the configurations which apply to the metaclass of the
 * element: Lifeline, CombinedFragment. */
class SequenceStereotypeConfigsForTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222) at(240)\n"
    + "  fragment (fffffff1) y=150 alt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=120 { }\n  }\n}";

  @Test
  void lifelineAndFragmentAskForTheirMetaclass() throws Exception {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
    host.stereotypeConfigs = List.of("Entity");
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    assertEquals(List.of("Entity"), editing.stereotypeConfigsFor(editing.model().lifelines().get(0)));
    assertEquals(List.of("Entity"), editing.stereotypeConfigsFor(editing.model().fragments().get(0)));

    assertEquals(List.of(Metaclass_V001.LIFELINE, Metaclass_V001.COMBINED_FRAGMENT), host.askedMetaclasses);
  }
}
