package classman.diagram.sketchdiagram.model.v001.change;

import classman.diagram.common.model.v001.change.AbstractSourceRewriter_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramSerializer_V001;

/** Changes the model of a sketch diagram source and writes it back, for the operations which the host does on a source
 * without the editor. */
public class SketchSourceRewriter_V001 extends AbstractSourceRewriter_V001<SketchDiagramModel_V001> {
    private final SketchDiagramParser_V001 parser = new SketchDiagramParser_V001();
    private final SketchDiagramSerializer_V001 serializer = new SketchDiagramSerializer_V001();

    @Override
    protected SketchDiagramModel_V001 parseOrNull(String source) {
        try {
            return parser.parse(source);
        }
        catch (SketchDiagramParseException e) {
            return null;
        }
    }

    @Override
    protected String serialize(SketchDiagramModel_V001 model) {
        return serializer.serialize(model);
    }
}
