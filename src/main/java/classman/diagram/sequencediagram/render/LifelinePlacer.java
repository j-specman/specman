package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.BoxLayout;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;

import java.util.LinkedHashMap;
import java.util.Map;

import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.LIFELINE_GAP;

/** Decides where the lifelines stand: at their position if they have one, else right of the previous one. */
final class LifelinePlacer {

    /** @param heads the heads of the lifelines in source order
     * @return the x of the left side of each head */
    Map<LifelineModel_V001, Double> leftsOf(Map<LifelineModel_V001, ? extends BoxLayout> heads) {
        Map<LifelineModel_V001, Double> lefts = new LinkedHashMap<>();
        double nextFreeLeft = 0;
        for (Map.Entry<LifelineModel_V001, ? extends BoxLayout> head : heads.entrySet()) {
            LifelineModel_V001 lifeline = head.getKey();
            double width = head.getValue().width;
            double left = lifeline.x != null ? lifeline.x - width / 2 : nextFreeLeft;
            lefts.put(lifeline, left);
            nextFreeLeft = left + width + LIFELINE_GAP;
        }
        return lefts;
    }
}
