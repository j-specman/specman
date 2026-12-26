package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.rules.RuleViolation_V001;
import classman.diagram.sequencediagram.model.v001.rules.SequenceRuleChecker_V001;

import java.util.HashSet;
import java.util.Set;

/** The rules which a diagram breaks, in words, so that a gesture can tell whether it has made the diagram worse: what it
 * breaks after the gesture must have been broken before. */
final class RuleViolations {
  private final SequenceRuleChecker_V001 checker = new SequenceRuleChecker_V001();

  /** @return the descriptions of the rules the model breaks now */
  Set<String> of(SequenceDiagramModel_V001 model) {
    Set<String> described = new HashSet<>();
    for (RuleViolation_V001 violation : checker.check(model)) {
      described.add(violation.toString());
    }
    return described;
  }
}
