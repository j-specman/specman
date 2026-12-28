package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.common.model.v001.change.AbstractStereotypeReferences_V001;
import classman.diagram.common.model.v001.change.StereotypeBearer_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.model.v001.shared.Metaclass_V001;

import java.util.ArrayList;
import java.util.List;

/** The configurations of the host which the stereotypes of the lifelines and fragments of a sequence diagram refer to. */
public class SequenceStereotypeReferences_V001 extends AbstractStereotypeReferences_V001<SequenceDiagramModel_V001> {

  public SequenceStereotypeReferences_V001() {
    super(new SequenceSourceRewriter_V001());
  }

  @Override
  protected List<StereotypeBearer_V001> bearersIn(SequenceDiagramModel_V001 model) {
    List<StereotypeBearer_V001> bearers = new ArrayList<>();
    model.lifelines().forEach(lifeline -> bearers.add(
      new StereotypeBearer_V001(Metaclass_V001.LIFELINE, lifeline.name, SequenceTextSlots_V001.stereotypeSlotOf(lifeline),
        lifeline.taggedValues)));
    model.fragments().forEach(fragment -> bearers.add(
      new StereotypeBearer_V001(Metaclass_V001.COMBINED_FRAGMENT, "fragment", nameOf(fragment), SequenceTextSlots_V001.stereotypeSlotOf(fragment))));
    return bearers;
  }

  /** A fragment is known by its text, a fragment without one by its operator. */
  private static String nameOf(FragmentModel_V001 fragment) {
    return fragment.text != null && !fragment.text.isEmpty() ? fragment.text : fragment.operator.keyword;
  }

  @Override
  public String elementWord() {
    return "lifeline";
  }
}
