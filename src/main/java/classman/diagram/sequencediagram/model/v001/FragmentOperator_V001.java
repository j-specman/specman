package classman.diagram.sequencediagram.model.v001;

import java.util.Locale;

/** The operators of a combined fragment, without ref: an interaction use is left out on purpose. GROUP is no operator of
 * the UML: it only draws a frame around events which belong together, as other tools offer it too. */
public enum FragmentOperator_V001 {
    ALT, OPT, LOOP, PAR, BREAK, CRITICAL, NEG, ASSERT, IGNORE, CONSIDER, SEQ, STRICT, GROUP;

    /** The word of the operator in the source. */
    public final String keyword = name().toLowerCase(Locale.ROOT);

    /** @return how many operands a new fragment with this operator starts with: the ones whose cases are told apart have two */
    public int initialOperandCount() {
        return this == ALT || this == PAR ? 2 : 1;
    }

    /** @return true if a fragment with this operator has no cases to tell apart, so the editor gives it one operand only */
    public boolean hasSingleOperand() {
        return this == GROUP;
    }

    /** @return true if a fragment with this operator may be as flat as its header row while it is empty: a group is only a
     * frame, and a band is a use of it, so it needs no room for a bar like the others, which are about what happens in them */
    public boolean mayBeFlat() {
        return this == GROUP;
    }

    /** @return what stands in the pentagon before the text of the fragment: its word. A group names a frame and not a
     * case, so it shows only its text, and its word as long as it has none. */
    public String labelPrefix(String text) {
        return this == GROUP && text != null && !text.isEmpty() ? "" : keyword + " ";
    }

    /** @return the operator with the word, null if there is none */
    public static FragmentOperator_V001 fromKeyword(String keyword) {
        for (FragmentOperator_V001 operator : values()) {
            if (operator.keyword.equals(keyword)) {
                return operator;
            }
        }
        return null;
    }

    /** @return the words of all operators, comma separated, for an error message */
    public static String keywords() {
        StringBuilder words = new StringBuilder();
        for (FragmentOperator_V001 operator : values()) {
            if (words.length() > 0) {
                words.append(", ");
            }
            words.append(operator.keyword);
        }
        return words.toString();
    }
}
