package classman.sequencediagram.model.v001.change;

import classman.common.model.v001.change.AbstractStereotypeReferences_V001;
import classman.common.model.v001.change.StereotypeBearer_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.List;

/** The configurations of the host which the stereotypes of the lifelines of a sequence diagram refer to. */
public class SequenceStereotypeReferences_V001 extends AbstractStereotypeReferences_V001<SequenceDiagramModel_V001> {

  public SequenceStereotypeReferences_V001() {
    super(new SequenceSourceRewriter_V001());
  }

  @Override
  protected List<StereotypeBearer_V001> bearersIn(SequenceDiagramModel_V001 model) {
    return model.lifelines().stream()
      .map(lifeline -> new StereotypeBearer_V001(lifeline.name, SequenceTextSlots_V001.stereotypeSlotOf(lifeline)))
      .toList();
  }

  @Override
  public String elementWord() {
    return "lifeline";
  }
}
