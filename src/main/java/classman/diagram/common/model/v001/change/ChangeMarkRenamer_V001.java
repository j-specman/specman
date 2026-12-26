package classman.diagram.common.model.v001.change;

import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;

/** Gives a single mark the change set name of another one, if it belongs to the change set to be renamed. */
public class ChangeMarkRenamer_V001 {

    public static ChangeModel_V001 renamed(ChangeModel_V001 mark, String from, String to) {
        return mark != null && mark.changeSet.equals(from) ? new ChangeModel_V001(mark.type, to) : mark;
    }

    public static TextChangeModel_V001 renamed(TextChangeModel_V001 mark, String from, String to) {
        return mark != null && mark.changeSet.equals(from) ? new TextChangeModel_V001(to, mark.backup) : mark;
    }
}
