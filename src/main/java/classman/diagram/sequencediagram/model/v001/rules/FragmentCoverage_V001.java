package classman.diagram.sequencediagram.model.v001.rules;

import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Which lifelines the box of a fragment covers: from the leftmost to the rightmost one it names. */
public final class FragmentCoverage_V001 {
    private FragmentCoverage_V001() {
    }

    /** @return the IDs of the lifelines which the box of the fragment covers, left to right; empty if it names none, or
     * none which exists, in which case it derives what it covers from what it holds and holds anything */
    public static Set<String> of(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment) {
        return of(model.lifelinesLeftToRight().stream().map(lifeline -> lifeline.id).toList(), fragment);
    }

    /** @param leftToRight the IDs of the lifelines of the diagram, left to right */
    static Set<String> of(List<String> leftToRight, FragmentModel_V001 fragment) {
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
