package classman.sketchdiagram.model.v001.change;

import classman.common.model.v001.change.AbstractStereotypeReferences_V001;
import classman.common.model.v001.change.StereotypeBearer_V001;
import classman.sketchdiagram.model.v001.SketchDiagramModel_V001;

import java.util.List;

/** A sketch diagram has no stereotypes, so it refers to no configuration of the host. */
public class SketchStereotypeReferences_V001 extends AbstractStereotypeReferences_V001<SketchDiagramModel_V001> {

    public SketchStereotypeReferences_V001() {
        super(new SketchSourceRewriter_V001());
    }

    @Override
    protected List<StereotypeBearer_V001> bearersIn(SketchDiagramModel_V001 model) {
        return List.of();
    }

    @Override
    public String elementWord() {
        return "element";
    }
}
