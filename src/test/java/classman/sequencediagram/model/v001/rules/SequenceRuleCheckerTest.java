package classman.sequencediagram.model.v001.rules;

import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceRuleCheckerTest {
  private static final String LIFELINES = """
      lifeline A (aaaaaaaa) at(100)
      lifeline B (bbbbbbbb) at(300)
      lifeline C (cccccccc) at(500)
      """;

  private final SequenceRuleChecker_V001 checker = new SequenceRuleChecker_V001();

  private static SequenceDiagramModel_V001 parse(String body) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse("sequencediagram {\n" + LIFELINES + body + "\n}");
  }

  private List<SequenceRule_V001> rulesOf(SequenceDiagramModel_V001 model) {
    return checker.check(model).stream().map(violation -> violation.rule).toList();
  }

  private List<SequenceRule_V001> rulesOf(String body) throws SequenceDiagramParseException {
    return rulesOf(parse(body));
  }

  /** A diagram which keeps all rules has no violation, with a call, its return, and a fragment around a message. */
  @Test
  void cleanDiagram() throws SequenceDiagramParseException {
    assertEquals(List.of(), rulesOf("""
        message (11111111) aaaaaaaa -> bbbbbbbb "call" arrives(a0000001)
        return (22222222) bbbbbbbb -> aaaaaaaa "ok" leaves(a0000001)
        activation (a0000001) bbbbbbbb from 11111111 to 22222222
        fragment alt covers aaaaaaaa bbbbbbbb { operand { message aaaaaaaa -> bbbbbbbb } }
        """));
  }

  /** A return, create or delete can't go from a lifeline to itself; the parser refuses it, so the model is changed. */
  @Test
  void selfMessageOfWrongKind() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parse("message (11111111) aaaaaaaa -> aaaaaaaa");
    model.messages().get(0).kind = MessageKind_V001.RETURN;

    assertEquals(List.of(SequenceRule_V001.SELF_MESSAGE_KIND), rulesOf(model));
  }

  /** A named activation must exist, stand on the lifeline of that end, and the end must be able to have one. */
  @Test
  void namedActivations() throws SequenceDiagramParseException {
    assertEquals(List.of(SequenceRule_V001.ACTIVATION_UNKNOWN),
        rulesOf("message (11111111) aaaaaaaa -> bbbbbbbb arrives(a0000009)"));
    assertEquals(List.of(SequenceRule_V001.ACTIVATION_ON_OTHER_LIFELINE), rulesOf("""
        message (11111111) aaaaaaaa -> bbbbbbbb arrives(a0000001)
        activation (a0000001) cccccccc from 11111111
        """));
    assertEquals(List.of(SequenceRule_V001.ACTIVATION_AT_END_WITHOUT_ACTIVATION),
        rulesOf("message (11111111) aaaaaaaa -> lost arrives(a0000001)"));
  }

  /** A create must be the first message which touches its lifeline. */
  @Test
  void createNotFirst() throws SequenceDiagramParseException {
    assertEquals(List.of(SequenceRule_V001.CREATE_NOT_FIRST), rulesOf("""
        message aaaaaaaa -> bbbbbbbb
        create (11111111) aaaaaaaa -> bbbbbbbb
        """));
  }

  /** Nothing may touch a lifeline after a delete or destroy has ended it. */
  @Test
  void touchAfterEnd() throws SequenceDiagramParseException {
    assertEquals(List.of(SequenceRule_V001.TOUCH_AFTER_END, SequenceRule_V001.TOUCH_AFTER_END), rulesOf("""
        delete aaaaaaaa -> bbbbbbbb
        message aaaaaaaa -> bbbbbbbb
        destroy bbbbbbbb
        """));
  }

  /** A message which hangs at an activation after the return which ends it breaks the rule. */
  @Test
  void messageAfterReturn() throws SequenceDiagramParseException {
    assertEquals(List.of(SequenceRule_V001.MESSAGE_AFTER_RETURN), rulesOf("""
        message (11111111) aaaaaaaa -> bbbbbbbb arrives(a0000001)
        return (22222222) bbbbbbbb -> aaaaaaaa leaves(a0000001)
        message (33333333) bbbbbbbb -> cccccccc leaves(a0000001)
        activation (a0000001) bbbbbbbb from 11111111 to 22222222
        """));
  }

  /** An activation has at most one outgoing return. */
  @Test
  void secondReturn() throws SequenceDiagramParseException {
    assertEquals(List.of(SequenceRule_V001.SECOND_RETURN), rulesOf("""
        message (11111111) aaaaaaaa -> bbbbbbbb arrives(a0000001)
        return (22222222) bbbbbbbb -> aaaaaaaa leaves(a0000001)
        return (33333333) bbbbbbbb -> cccccccc leaves(a0000001)
        activation (a0000001) bbbbbbbb from 11111111 to 33333333
        """));
  }

  /** An event inside of a fragment must touch covered lifelines only; the ones between the named ones are covered. */
  @Test
  void lifelineOutsideOfFragment() throws SequenceDiagramParseException {
    assertEquals(List.of(SequenceRule_V001.LIFELINE_OUTSIDE_OF_FRAGMENT), rulesOf("""
        fragment alt covers aaaaaaaa bbbbbbbb { operand { message (11111111) aaaaaaaa -> cccccccc } }
        """));
    assertEquals(List.of(), rulesOf("""
        fragment alt covers aaaaaaaa cccccccc { operand { message aaaaaaaa -> bbbbbbbb } }
        """));
  }

  /** A destroy inside of a fragment counts like a message, and a lost message only its lifeline. */
  @Test
  void destroyAndLostInsideOfFragment() throws SequenceDiagramParseException {
    assertEquals(List.of(SequenceRule_V001.LIFELINE_OUTSIDE_OF_FRAGMENT), rulesOf("""
        fragment alt covers aaaaaaaa bbbbbbbb { operand { destroy cccccccc } }
        """));
    assertEquals(List.of(), rulesOf("""
        fragment alt covers aaaaaaaa { operand { message aaaaaaaa -> lost } }
        """));
  }

  /** A fragment inside of another one covers only lifelines of the outer one. */
  @Test
  void innerFragmentOutside() throws SequenceDiagramParseException {
    assertEquals(List.of(SequenceRule_V001.INNER_FRAGMENT_OUTSIDE), rulesOf("""
        fragment alt covers aaaaaaaa bbbbbbbb {
            operand { fragment opt covers bbbbbbbb cccccccc { operand { } } }
        }
        """));
  }

  /** A fragment which names no lifelines derives them and can't break the rule itself. */
  @Test
  void fragmentWithoutCoversHoldsAnything() throws SequenceDiagramParseException {
    assertEquals(List.of(), rulesOf("""
        fragment alt { operand { message aaaaaaaa -> cccccccc } }
        """));
  }

  /** The covered lifelines must exist; a fragment must have an operand. */
  @Test
  void fragmentMistakes() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parse("fragment alt covers aaaaaaaa dddddddd { operand { } }");
    model.fragments().get(0).operands.clear();

    assertEquals(List.of(SequenceRule_V001.FRAGMENT_WITHOUT_OPERAND, SequenceRule_V001.COVERED_LIFELINE_UNKNOWN),
        rulesOf(model));
  }

  /** The integrity check reports only what keeps a diagram from being laid out. */
  @Test
  void integrityOnly() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parse("""
        message (11111111) aaaaaaaa -> bbbbbbbb arrives(a0000001)
        return (22222222) bbbbbbbb -> aaaaaaaa leaves(a0000001)
        return (33333333) bbbbbbbb -> aaaaaaaa leaves(a0000001)
        activation (a0000001) bbbbbbbb from 11111111 to 22222222
        """);

    assertEquals(List.of(SequenceRule_V001.SECOND_RETURN, SequenceRule_V001.MESSAGE_AFTER_RETURN), rulesOf(model));
    assertTrue(checker.checkIntegrity(model).isEmpty());
  }

  /** Lifelines with a position stand there, the others right of the one before them in the source. */
  @Test
  void lifelinesLeftToRight() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse("""
        sequencediagram {
            lifeline A (aaaaaaaa) at(500)
            lifeline B (bbbbbbbb) at(100)
            lifeline C (cccccccc)
            lifeline D (dddddddd) at(300)
        }
        """);

    assertEquals(List.of("bbbbbbbb", "cccccccc", "dddddddd", "aaaaaaaa"),
        model.lifelinesLeftToRight().stream().map(lifeline -> lifeline.id).toList());
  }
}
