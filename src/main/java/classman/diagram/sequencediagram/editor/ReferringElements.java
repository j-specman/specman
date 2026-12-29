package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.model.v001.shared.AbstractElementModel_V001;

import java.util.ArrayList;
import java.util.List;

/** The elements of a sequence diagram which refer to something which the host keeps: a class as the type of a lifeline,
 * or a stereotype. */
final class ReferringElements {
  private ReferringElements() {
  }

  /** @return the lifelines whose type is the class with the ID, in the order of the diagram */
  static List<AbstractElementModel_V001> lifelinesOfType(SequenceDiagramModel_V001 model, String classId) {
    List<AbstractElementModel_V001> found = new ArrayList<>();
    for (LifelineModel_V001 lifeline : model.lifelines()) {
      if (classId.equals(lifeline.typeId)) {
        found.add(lifeline);
      }
    }
    return found;
  }

  /** @return the lifelines and fragments which have the text as stereotype, in the order of the diagram, the lifelines
   * first */
  static List<AbstractElementModel_V001> withStereotype(SequenceDiagramModel_V001 model, String stereotypeText) {
    List<AbstractElementModel_V001> found = new ArrayList<>();
    for (LifelineModel_V001 lifeline : model.lifelines()) {
      if (stereotypeText.equals(lifeline.stereotype)) {
        found.add(lifeline);
      }
    }
    for (FragmentModel_V001 fragment : model.fragments()) {
      if (stereotypeText.equals(fragment.stereotype)) {
        found.add(fragment);
      }
    }
    return found;
  }
}
