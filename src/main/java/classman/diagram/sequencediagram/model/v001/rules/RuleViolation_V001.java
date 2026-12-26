package classman.diagram.sequencediagram.model.v001.rules;

/** One place where a diagram breaks a rule. */
public class RuleViolation_V001 {
    public final SequenceRule_V001 rule;
    /** The ID of the element which breaks the rule, null if it has none. */
    public final String elementId;
    /** What is wrong, for an error message. */
    public final String message;

    public RuleViolation_V001(SequenceRule_V001 rule, String elementId, String message) {
        this.rule = rule;
        this.elementId = elementId;
        this.message = message;
    }

    @Override
    public String toString() {
        return rule + (elementId == null ? "" : " at " + elementId) + ": " + message;
    }
}
