package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.common.model.v001.change.AbstractStereotypeReferences_V001;
import classman.diagram.common.model.v001.change.StereotypeBearer_V001;
import classman.model.v001.shared.Metaclass_V001;

import java.util.List;

/** The configurations of the host which the stereotypes of the classes, interfaces and enums of a class diagram refer
 * to. */
public class StereotypeReferences_V001 extends AbstractStereotypeReferences_V001<ClassDiagramModel_V001> {

  public StereotypeReferences_V001() {
    super(new SourceRewriter_V001());
  }

  @Override
  protected List<StereotypeBearer_V001> bearersIn(ClassDiagramModel_V001 model) {
    return model.classes().stream()
      .map(box -> new StereotypeBearer_V001(Metaclass_V001.of(box.kind), box.name, TextSlots_V001.stereotypeSlotOf(box)))
      .toList();
  }

  @Override
  public String elementWord() {
    return "class";
  }
}
