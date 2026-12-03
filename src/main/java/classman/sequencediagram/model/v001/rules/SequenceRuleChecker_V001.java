package classman.sequencediagram.model.v001.rules;

import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.ArrayList;
import java.util.List;

/**
 * Checks a sequence diagram against its rules, as one pure function of the model, nothing is changed. The integrity rules
 * ({@link SequenceRule_V001#isIntegrity}) say whether the diagram can be laid out at all; the others are the basic rules
 * of the editor specification: order at the lifelines, returns, fragments. The editor checks a diagram which a gesture
 * would produce and refuses the gesture if it breaks one; a file which breaks them is still shown.
 */
public class SequenceRuleChecker_V001 {

    /** @return every violation of every rule, empty if the diagram keeps all of them */
    public List<RuleViolation_V001> check(SequenceDiagramModel_V001 model) {
        List<RuleViolation_V001> violations = new ArrayList<>();
        MessageRules_V001.check(model, violations);
        LifelineOrderRules_V001.check(model, violations);
        ReturnRules_V001.check(model, violations);
        FragmentRules_V001.check(model, violations);
        return violations;
    }

    /** @return the violations of the integrity rules only, which is what the layout needs to know */
    public List<RuleViolation_V001> checkIntegrity(SequenceDiagramModel_V001 model) {
        return check(model).stream().filter(violation -> violation.rule.isIntegrity).toList();
    }
}
