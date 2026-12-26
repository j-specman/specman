package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.common.model.v001.change.AbstractSourceRewriter_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramSerializer_V001;

/** Changes the model of a class diagram source and writes it back, for the operations which the host does on a source
 * without the editor. */
public class SourceRewriter_V001 extends AbstractSourceRewriter_V001<ClassDiagramModel_V001> {
  private final ClassDiagramParser_V001 parser = new ClassDiagramParser_V001();
  private final ClassDiagramSerializer_V001 serializer = new ClassDiagramSerializer_V001();

  @Override
  protected ClassDiagramModel_V001 parseOrNull(String source) {
    try {
      return parser.parse(source);
    }
    catch (ClassDiagramParseException e) {
      return null;
    }
  }

  @Override
  protected String serialize(ClassDiagramModel_V001 model) {
    return serializer.serialize(model);
  }
}
