package classman.diagram.sequencediagram.model.v001;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Model of a combined fragment: a box around events of some lifelines, divided into operands. The box is derived from
 * the covered lifelines and the operands; only the covered lifelines, the top and the heights are stored. Its y is the
 * y of its top, as for a message.
 */
public class FragmentModel_V001 extends EventModel_V001 {
    public FragmentOperator_V001 operator;
    /** Shown with the operator, for loop the repeat counts. Null if there is none. */
    public String text;
    /** The IDs of the lifelines the box spans, in the order of the source. Empty if the source doesn't name them: the
     * layout derives them from the events inside. */
    public final List<String> coveredLifelineIds = new ArrayList<>();
    /** How far the left side of the box stands left of the middle of the leftmost covered lifeline, in pixels. Null if the
     * layout decides. The layout never lets the side stand inside of what the box has to enclose. Moving a side is no
     * change which a change set tracks. */
    public Integer leftReach;
    /** How far the right side of the box stands right of the middle of the rightmost covered lifeline, see
     * {@link #leftReach}. */
    public Integer rightReach;
    /** At least one, from top to bottom. */
    public final List<OperandModel_V001> operands = new ArrayList<>();
    /** The look of the fragment: the background of the pentagon and of the operands which no change set marks, the color of
     * its texts and lines, the font of all its texts. Never null, the standard look is a style without any part. */
    public ElementStyleModel_V001 style = new ElementStyleModel_V001();
    /** The text between the angle brackets without them, null if there is no stereotype. A text which begins with a
     * colon refers to a configuration of the host. It replaces the word of the operator in the pentagon. */
    public String stereotype;
    /** Null if no change set changed the stereotype. */
    public TextChangeModel_V001 stereotypeChange;
    /** Null if the stereotype has no ID, or there is no stereotype. */
    public String stereotypeId;
    /** Null if no change set added or removed the stereotype. A removed stereotype keeps its text and is shown struck
     * through. */
    public ChangeModel_V001 stereotypeElementChange;

    public FragmentModel_V001(FragmentOperator_V001 operator) {
        this.operator = operator;
    }

    /** @return true if the fragment spans lifelines, and all of them are among the given ones: the covered ones, or the
     * ones the events inside touch if the source doesn't name any. A fragment can't stay without a lifeline. */
    public boolean spansOnly(Collection<String> lifelineIds) {
        Collection<String> spanned = coveredLifelineIds.isEmpty() ? lifelineIdsInside() : coveredLifelineIds;
        return !spanned.isEmpty() && lifelineIds.containsAll(spanned);
    }

    /** @return everything inside of the fragment: each operand followed by its contents, depth first */
    public List<AbstractElementModel_V001> contents() {
        List<AbstractElementModel_V001> contents = new ArrayList<>();
        for (OperandModel_V001 operand : operands) {
            contents.add(operand);
            contents.addAll(operand.contents());
        }
        return contents;
    }

    /** @return the IDs of the lifelines which the events inside touch, nested fragments included, in the order of the
     * source: the ends of the messages (not the dots of a lost or found one), the lifelines of destroys, and the ones a
     * nested fragment names itself */
    public Set<String> lifelineIdsInside() {
        Set<String> ids = new LinkedHashSet<>();
        for (OperandModel_V001 operand : operands) {
            for (EventModel_V001 event : operand.events) {
                addLifelineIds(event, ids);
            }
        }
        return ids;
    }

    private static void addLifelineIds(EventModel_V001 event, Set<String> ids) {
        if (event instanceof MessageModel_V001 message) {
            if (message.fromId != null) {
                ids.add(message.fromId);
            }
            if (message.toId != null) {
                ids.add(message.toId);
            }
        } else if (event instanceof DestroyModel_V001 destroy) {
            ids.add(destroy.lifelineId);
        } else if (event instanceof FragmentModel_V001 inner) {
            ids.addAll(inner.coveredLifelineIds);
            ids.addAll(inner.lifelineIdsInside());
        }
    }
}
