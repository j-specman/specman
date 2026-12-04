package classman.sequencediagram.model.v001;

import java.util.Locale;

/** The operators of a combined fragment, without ref: an interaction use is left out on purpose. */
public enum FragmentOperator_V001 {
    ALT, OPT, LOOP, PAR, BREAK, CRITICAL, NEG, ASSERT, IGNORE, CONSIDER, SEQ, STRICT;

    /** The word of the operator in the source. */
    public final String keyword = name().toLowerCase(Locale.ROOT);

    /** @return how many operands a new fragment with this operator starts with: the ones whose cases are told apart have two */
    public int initialOperandCount() {
        return this == ALT || this == PAR ? 2 : 1;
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
