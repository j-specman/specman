package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceFragmentChangeTest {
  private static final String SOURCE = """
      sequencediagram {
          lifeline A (aaaaaaaa)
          lifeline B (bbbbbbbb)
          message (11111111) aaaaaaaa -> bbbbbbbb "before"
          fragment (fffffff1) @FM@ alt covers aaaaaaaa bbbbbbbb {
              operand (0f000001) @OM@ "ok" {
                  message (22222222) aaaaaaaa -> bbbbbbbb "inside"
                  fragment (fffffff2) opt {
                      operand (0f000002) { message (33333333) bbbbbbbb -> aaaaaaaa "nested" }
                  }
              }
              operand (0f000003) "else" { message (44444444) aaaaaaaa -> bbbbbbbb "other" }
          }
          message (55555555) aaaaaaaa -> bbbbbbbb "after"
          activation (66666666) bbbbbbbb from 22222222 to 33333333
      }
      """;

  private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();
  private final SequenceElementDeleter_V001 deleter = new SequenceElementDeleter_V001();

  private static SequenceDiagramModel_V001 parse(String fragmentMark, String operandMark)
      throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(SOURCE.replace("@FM@", fragmentMark)
        .replace("@OM@", operandMark));
  }

  private static List<String> messageIds(SequenceDiagramModel_V001 model) {
    return model.messages().stream().map(message -> message.id).toList();
  }

  private static List<String> guards(SequenceDiagramModel_V001 model) {
    return model.operands().stream().map(operand -> operand.guard).toList();
  }

  private static OperandModel_V001 operand(SequenceDiagramModel_V001 model, String id) {
    return model.operands().stream().filter(operand -> id.equals(operand.id)).findFirst().orElseThrow();
  }

  /** A removed fragment goes with everything inside of it, also with the activations of those messages. */
  @Test
  void removedFragmentAccepted() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parse("change(removed, blue)", "");

    resolver.accept(model, "blue");

    assertEquals(List.of("11111111", "55555555"), messageIds(model));
    assertTrue(model.fragments().isEmpty());
    assertTrue(model.activations().isEmpty());
  }

  /** Rejecting a removed fragment keeps all of it and takes the mark away. */
  @Test
  void removedFragmentRejected() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parse("change(removed, blue)", "");

    resolver.reject(model, "blue");

    assertEquals(5, model.messages().size());
    assertEquals(2, model.fragments().size());
    assertNull(model.fragments().get(0).change);
  }

  /** An added fragment which is rejected goes with everything inside of it. */
  @Test
  void addedFragmentRejected() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parse("change(added, blue)", "");

    resolver.reject(model, "blue");

    assertEquals(List.of("11111111", "55555555"), messageIds(model));
    assertTrue(model.fragments().isEmpty());
  }

  /** An added fragment which is accepted stays with its content and loses the mark. */
  @Test
  void addedFragmentAccepted() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parse("change(added, blue)", "");

    resolver.accept(model, "blue");

    assertEquals(5, model.messages().size());
    assertNull(model.fragments().get(0).change);
  }

  /** Marks of another change set stay, also inside of a fragment. */
  @Test
  void otherChangeSetUntouched() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parse("", "change(removed, pink)");

    resolver.accept(model, "blue");

    assertEquals(5, model.messages().size());
    assertEquals("pink", operand(model, "0f000001").change.changeSet);
  }

  /** A removed operand goes with its content, the other operands stay. */
  @Test
  void removedOperandAccepted() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parse("", "change(removed, blue)");

    resolver.accept(model, "blue");

    assertEquals(List.of("11111111", "44444444", "55555555"), messageIds(model));
    assertEquals(List.of("0f000003"), model.fragments().get(0).operands.stream().map(o -> o.id).toList());
    assertTrue(model.activations().isEmpty());
  }

  /** A fragment can't stay without an operand. */
  @Test
  void fragmentWithoutOperands() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(SOURCE.replace("@FM@", "")
        .replace("@OM@", "change(removed, blue)").replace("operand (0f000003)",
            "operand (0f000003) change(removed, blue)"));

    resolver.accept(model, "blue");

    assertTrue(model.fragments().isEmpty());
    assertEquals(List.of("11111111", "55555555"), messageIds(model));
  }

  /** A lifeline which goes leaves the covers of a fragment, the fragment stays. */
  @Test
  void lifelineLeavesCovers() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(SOURCE.replace("@FM@", "")
        .replace("@OM@", "").replace("lifeline B (bbbbbbbb)", "lifeline B (bbbbbbbb) change(added, blue)"));

    resolver.reject(model, "blue");

    FragmentModel_V001 fragment = model.fragments().get(0);
    assertEquals(List.of("aaaaaaaa"), fragment.coveredLifelineIds);
    assertEquals(2, fragment.operands.size());
    assertTrue(model.messages().isEmpty());
  }

  /** A fragment which spans only the lifeline which goes goes with it, one which spans others too stays, emptied. */
  @Test
  void fragmentOfOnlyTheLifelineGoes() throws SequenceDiagramParseException {
    String source = """
        sequencediagram {
            lifeline A (aaaaaaaa)
            lifeline B (bbbbbbbb) change(added, blue)
            fragment (fffffff1) alt covers bbbbbbbb { operand { } }
            fragment (fffffff2) opt covers aaaaaaaa bbbbbbbb { operand { } }
            fragment (fffffff3) loop { operand { message (11111111) aaaaaaaa -> bbbbbbbb } }
        }
        """;
    SequenceDiagramModel_V001 rejected = new SequenceDiagramParser_V001().parse(source);
    SequenceDiagramModel_V001 deleted = new SequenceDiagramParser_V001().parse(source);

    resolver.reject(rejected, "blue");
    deleter.delete(deleted, deleted.lifelineWithId("bbbbbbbb"));

    assertEquals(List.of("fffffff2", "fffffff3"), rejected.fragments().stream().map(f -> f.id).toList());
    assertEquals(List.of("fffffff2", "fffffff3"), deleted.fragments().stream().map(f -> f.id).toList());
  }

  /** A guard is a text with a backup: accepting keeps the new one, rejecting brings the old one back. */
  @Test
  void guardChange() throws SequenceDiagramParseException {
    String source = """
        sequencediagram {
            fragment alt {
                operand (0f000001) "new" was(blue, "old") { }
                operand (0f000002) "" was(blue, "gone") { }
                operand (0f000003) "added" was(blue, "") { }
            }
        }
        """;
    SequenceDiagramModel_V001 accepted = new SequenceDiagramParser_V001().parse(source);
    SequenceDiagramModel_V001 rejected = new SequenceDiagramParser_V001().parse(source);

    resolver.accept(accepted, "blue");
    resolver.reject(rejected, "blue");

    assertEquals(Arrays.asList("new", null, "added"), guards(accepted));
    assertEquals(Arrays.asList("old", "gone", null), guards(rejected));
    assertNull(accepted.operands().get(0).guardChange);
  }

  /** Renaming a change set reaches fragments, operands, their guards and the messages inside. */
  @Test
  void renamedChangeSet() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(SOURCE.replace("@FM@", "change(added, blue)")
        .replace("@OM@ \"ok\"", "change(added, blue) \"x\" was(blue, \"y\")").replace("@OM@", ""));
    MessageModel_V001 inside = model.messages().get(1);
    inside.change = new ChangeModel_V001(ChangeType_V001.ADDED, "blue");

    new SequenceChangeSetRenamer_V001().rename(model, "blue", "red");

    OperandModel_V001 operand = operand(model, "0f000001");
    assertEquals("red", model.fragments().get(0).change.changeSet);
    assertEquals("red", operand.change.changeSet);
    assertEquals("red", operand.guardChange.changeSet);
    assertEquals("red", inside.change.changeSet);
  }

  /** Without tracking, a fragment goes with everything inside of it. */
  @Test
  void deletedFragment() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parse("", "");

    deleter.delete(model, model.fragments().get(0));

    assertEquals(List.of("11111111", "55555555"), messageIds(model));
    assertTrue(model.activations().isEmpty());
  }

  /** With tracking, what goes is marked, and what the change set has added goes right away. */
  @Test
  void deletedFragmentTracked() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(SOURCE.replace("@FM@", "")
        .replace("@OM@", "").replace("message (33333333)", "message (33333333) change(added, pink)"));

    deleter.delete(model, model.fragments().get(0), "pink");

    assertEquals(List.of("11111111", "22222222", "44444444", "55555555"), messageIds(model));
    assertTrue(model.fragments().get(0).isRemoved());
    assertTrue(operand(model, "0f000001").isRemoved());
    assertTrue(model.messages().get(1).isRemoved());
    assertTrue(model.fragments().get(1).isRemoved());
    assertFalse(model.messages().get(0).isRemoved());
  }

  /** The last operand which goes takes the fragment, an operand with siblings doesn't. */
  @Test
  void deletedOperandTracked() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parse("", "");

    deleter.delete(model, operand(model, "0f000001"), "pink");

    assertFalse(model.fragments().get(0).isRemoved());
    assertTrue(model.messages().get(1).isRemoved());

    deleter.delete(model, operand(model, "0f000003"), "pink");

    assertTrue(model.fragments().get(0).isRemoved());
  }
}
