package classman.diagram.sketchdiagram.model.v001;

import classman.model.v001.shared.AbstractElementModel_V001;

import java.util.ArrayList;
import java.util.List;

/** Elements which belong together and move together. Groups can be nested. */
public class GroupModel_V001 extends AbstractElementModel_V001 {
    /** The members in the order in which they are drawn. */
    public final List<AbstractElementModel_V001> members = new ArrayList<>();
}
