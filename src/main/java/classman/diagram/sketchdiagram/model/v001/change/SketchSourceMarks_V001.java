package classman.diagram.sketchdiagram.model.v001.change;

import classman.diagram.common.model.v001.change.AbstractSourceMarks_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;

/** Accepts, rejects and renames the change marks, change(...) and was(...), in the source text of a sketch diagram. */
public class SketchSourceMarks_V001 extends AbstractSourceMarks_V001<SketchDiagramModel_V001> {
    private final SketchChangeResolver_V001 resolver = new SketchChangeResolver_V001();
    private final SketchChangeSetRenamer_V001 renamer = new SketchChangeSetRenamer_V001();

    public SketchSourceMarks_V001() {
        super(new SketchSourceRewriter_V001());
    }

    @Override
    protected void accept(SketchDiagramModel_V001 model, String changeSet) {
        resolver.accept(model, changeSet);
    }

    @Override
    protected void reject(SketchDiagramModel_V001 model, String changeSet) {
        resolver.reject(model, changeSet);
    }

    @Override
    protected void rename(SketchDiagramModel_V001 model, String from, String to) {
        renamer.rename(model, from, to);
    }
}
