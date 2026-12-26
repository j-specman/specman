package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SequenceChangeResolutionTest {
  private static final String MARKED = """
      sequencediagram {
          lifeline A was(blue, Alpha) (aaaaaaaa) at(100) : "New type" was(blue, "Old type") type(0a0b0c0d)
          lifeline B (bbbbbbbb) change(added, blue)
          lifeline C (cccccccc) change(removed, blue)
          lifeline D (dddddddd) change(added, pink)
          message (11111111) aaaaaaaa -> bbbbbbbb "to B"
          message (22222222) change(removed, blue) aaaaaaaa -> bbbbbbbb "gone"
          message (33333333) bbbbbbbb -> cccccccc "to C"
          message (44444444) aaaaaaaa -> dddddddd "to D" was(blue, "to Dee")
          message (55555555) change(removed, blue) aaaaaaaa -> cccccccc "kept"
      }
      """;

  private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();

  private static SequenceDiagramModel_V001 marked() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(MARKED);
  }

  private static List<String> names(SequenceDiagramModel_V001 model) {
    return model.lifelines().stream().map(lifeline -> lifeline.name).toList();
  }

  private static List<String> messageIds(SequenceDiagramModel_V001 model) {
    return model.messages().stream().map(message -> message.id).toList();
  }

  /** Accepting keeps what was added, drops what was removed and the messages which hang on it, and keeps new texts. */
  @Test
  void accepted() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.accept(model, "blue");

    assertEquals(List.of("A", "B", "D"), names(model));
    assertEquals(List.of("11111111", "44444444"), messageIds(model));
    LifelineModel_V001 a = model.lifelines().get(0);
    assertNull(a.nameChange);
    assertEquals("New type", a.type);
    assertNull(a.typeChange);
    assertEquals("0a0b0c0d", a.typeId);
    assertNull(model.lifelines().get(1).change);
    MessageModel_V001 toD = model.messages().get(1);
    assertEquals("to D", toD.text);
    assertNull(toD.textChange);
  }

  /** Rejecting drops what was added and the messages which hang on it, keeps what was removed (the message which
   * was removed stays with its lifeline), brings old texts back. */
  @Test
  void rejected() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.reject(model, "blue");

    assertEquals(List.of("Alpha", "C", "D"), names(model));
    assertEquals(List.of("44444444", "55555555"), messageIds(model));
    LifelineModel_V001 a = model.lifelines().get(0);
    assertEquals("Old type", a.type);
    assertNull(a.typeChange);
    assertNull(model.lifelines().get(1).change);
    assertNull(model.messages().get(1).change);
    assertEquals("to Dee", model.messages().get(0).text);
  }

  /** The marks of other change sets stay as they are. */
  @Test
  void otherChangeSetsStay() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.accept(model, "blue");

    LifelineModel_V001 d = model.lifelines().get(2);
    assertEquals(ChangeType_V001.ADDED, d.change.type);
    assertEquals("pink", d.change.changeSet);
  }

  /** A type which had none before goes away when the change is rejected, and its reference to a class goes with it. */
  @Test
  void rejectedNewTypeLosesItsReference() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse("""
        sequencediagram {
            lifeline A (aaaaaaaa) : Person was(blue) type(0a0b0c0d)
        }
        """);

    resolver.reject(model, "blue");

    assertNull(model.lifelines().get(0).type);
    assertNull(model.lifelines().get(0).typeId);
  }

  /** A removed text which is accepted is gone: the message stays without text. */
  @Test
  void acceptedRemovedTextLeavesNoText() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse("""
        sequencediagram {
            lifeline A (aaaaaaaa)
            lifeline B (bbbbbbbb)
            message aaaaaaaa -> bbbbbbbb "" was(blue, old)
        }
        """);

    resolver.accept(model, "blue");

    assertNull(model.messages().get(0).text);
    assertNull(model.messages().get(0).textChange);
  }
}
