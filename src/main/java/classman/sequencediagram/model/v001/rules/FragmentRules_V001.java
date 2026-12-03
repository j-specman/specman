package classman.sequencediagram.model.v001.rules;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sequencediagram.model.v001.DestroyModel_V001;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The rules for fragments: a fragment has an operand, covers lifelines which exist, and holds only messages and destroys
 * which touch covered lifelines (the lifelines between the named ones are covered, the box is a rectangle), and only
 * fragments which cover covered lifelines. A fragment which names no lifelines derives them from what it holds, so it
 * can't break these rules itself, and holds anything. That a message lies wholly inside one operand holds by the nesting
 * of the model.
 */
final class FragmentRules_V001 {
    private final List<String> leftToRight = new ArrayList<>();
    private final List<RuleViolation_V001> violations;

    private FragmentRules_V001(SequenceDiagramModel_V001 model, List<RuleViolation_V001> violations) {
        this.violations = violations;
        model.lifelinesLeftToRight().forEach(lifeline -> leftToRight.add(lifeline.id));
    }

    static void check(SequenceDiagramModel_V001 model, List<RuleViolation_V001> violations) {
        new FragmentRules_V001(model, violations).checkLevel(model.elements, List.of());
    }

    /** @param enclosing the fragments around the level, innermost last */
    private void checkLevel(List<? extends AbstractElementModel_V001> level, List<FragmentModel_V001> enclosing) {
        for (AbstractElementModel_V001 element : level) {
            if (element instanceof FragmentModel_V001 fragment) {
                checkFragment(fragment, enclosing);
            } else if (element instanceof MessageModel_V001 || element instanceof DestroyModel_V001) {
                checkEvent(element, enclosing);
            }
        }
    }

    private void checkFragment(FragmentModel_V001 fragment, List<FragmentModel_V001> enclosing) {
        if (fragment.operands.isEmpty()) {
            violations.add(new RuleViolation_V001(SequenceRule_V001.FRAGMENT_WITHOUT_OPERAND, fragment.id,
                "A " + fragment.operator.keyword + " fragment needs at least one operand"));
        }
        for (String lifelineId : fragment.coveredLifelineIds) {
            if (!leftToRight.contains(lifelineId)) {
                violations.add(new RuleViolation_V001(SequenceRule_V001.COVERED_LIFELINE_UNKNOWN, fragment.id,
                    "The diagram has no lifeline with the ID " + lifelineId + ", a fragment covers it"));
            }
        }
        checkInsideOfEnclosing(fragment, enclosing);
        List<FragmentModel_V001> inside = new ArrayList<>(enclosing);
        inside.add(fragment);
        for (OperandModel_V001 operand : fragment.operands) {
            checkLevel(operand.events, inside);
        }
    }

    private void checkInsideOfEnclosing(FragmentModel_V001 fragment, List<FragmentModel_V001> enclosing) {
        Set<String> covered = coverageOf(fragment);
        for (FragmentModel_V001 outer : enclosing) {
            Set<String> outerCovered = coverageOf(outer);
            if (!outerCovered.isEmpty() && !outerCovered.containsAll(covered)) {
                violations.add(new RuleViolation_V001(SequenceRule_V001.INNER_FRAGMENT_OUTSIDE, fragment.id,
                    "A " + fragment.operator.keyword + " fragment inside of a " + outer.operator.keyword
                        + " fragment covers a lifeline which the outer one doesn't cover"));
                return;
            }
        }
    }

    private void checkEvent(AbstractElementModel_V001 event, List<FragmentModel_V001> enclosing) {
        List<String> touched = new ArrayList<>();
        if (event instanceof MessageModel_V001 message) {
            addIfPresent(touched, message.fromId);
            addIfPresent(touched, message.toId);
        } else {
            addIfPresent(touched, ((DestroyModel_V001) event).lifelineId);
        }
        for (FragmentModel_V001 fragment : enclosing) {
            Set<String> covered = coverageOf(fragment);
            if (!covered.isEmpty() && !covered.containsAll(touched)) {
                violations.add(new RuleViolation_V001(SequenceRule_V001.LIFELINE_OUTSIDE_OF_FRAGMENT, event.id,
                    "A message or destroy inside of a " + fragment.operator.keyword
                        + " fragment touches a lifeline which the fragment doesn't cover"));
                return;
            }
        }
    }

    private static void addIfPresent(List<String> ids, String id) {
        if (id != null) {
            ids.add(id);
        }
    }

    /** The IDs of the lifelines which the box of the fragment covers: from the leftmost to the rightmost named one. Empty
     * if it names none, or none which exists. */
    private Set<String> coverageOf(FragmentModel_V001 fragment) {
        int first = Integer.MAX_VALUE;
        int last = -1;
        for (String id : fragment.coveredLifelineIds) {
            int index = leftToRight.indexOf(id);
            if (index >= 0) {
                first = Math.min(first, index);
                last = Math.max(last, index);
            }
        }
        return new LinkedHashSet<>(last < 0 ? List.of() : leftToRight.subList(first, last + 1));
    }
}
