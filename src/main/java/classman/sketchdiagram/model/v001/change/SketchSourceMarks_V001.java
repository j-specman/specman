package classman.sketchdiagram.model.v001.change;

import classman.common.model.v001.change.AbstractSourceMarks_V001;
import classman.sketchdiagram.model.v001.SketchDiagramModel_V001;

/** Accepts, rejects and renames the change marks, change(...) and was(...), in the source text of a sketch diagram.
 * It doesn't resolve any mark yet: a source keeps its marks whatever the host does with the change set. */
public class SketchSourceMarks_V001 extends AbstractSourceMarks_V001<SketchDiagramModel_V001> {

    public SketchSourceMarks_V001() {
        super(new SketchSourceRewriter_V001());
    }

    @Override
    protected void accept(SketchDiagramModel_V001 model, String changeSet) {
    }

    @Override
    protected void reject(SketchDiagramModel_V001 model, String changeSet) {
    }

    @Override
    protected void rename(SketchDiagramModel_V001 model, String from, String to) {
    }
}
