package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.common.model.v001.change.AbstractSourceRewriter_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;

/** Changes the model of a sequence diagram source and writes it back, for the operations which the host does on a
 * source without the editor. */
public class SequenceSourceRewriter_V001 extends AbstractSourceRewriter_V001<SequenceDiagramModel_V001> {
  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramSerializer_V001 serializer = new SequenceDiagramSerializer_V001();

  @Override
  protected SequenceDiagramModel_V001 parseOrNull(String source) {
    try {
      return parser.parse(source);
    }
    catch (SequenceDiagramParseException e) {
      return null;
    }
  }

  @Override
  protected String serialize(SequenceDiagramModel_V001 model) {
    return serializer.serialize(model);
  }
}
