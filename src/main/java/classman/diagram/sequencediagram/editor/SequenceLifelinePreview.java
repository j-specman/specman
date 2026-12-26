package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;
import classman.diagram.common.render.Scene;
import classman.diagram.sequencediagram.model.v001.LifelineKind_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramRenderer;

/** The diagram which the style dialog of a lifeline shows: one lifeline, or actor, with a type. With a change set it is
 * added, which gives it the frame, and its type is changed. */
final class SequenceLifelinePreview {

  private SequenceLifelinePreview() {
  }

  /** @param kind a box or the figure of an actor, as the lifeline which the style is for
   * @param stereotype the stereotype of the lifeline which the style is for, null if it has none
   * @return the picture of the lifeline in the style. With a change set it has the frame of an added lifeline, and its
   * type is marked, which a real diagram shows together as well. */
  static Scene scene(SequenceDiagramRenderer renderer, ElementStyleModel_V001 style, String changeSet,
                     LifelineKind_V001 kind, String stereotype) {
    return renderer.layout(of(style, changeSet, kind, stereotype));
  }

  /** @return a diagram with the lifeline Portal, which has a copy of the style and the stereotype. Name and type are the
   * same in every language, so the preview needs no texts of its own. */
  private static SequenceDiagramModel_V001 of(ElementStyleModel_V001 style, String changeSet, LifelineKind_V001 kind,
                                              String stereotype) {
    LifelineModel_V001 lifeline = new LifelineModel_V001("Portal");
    lifeline.kind = kind;
    lifeline.style = style.copy();
    lifeline.stereotype = stereotype;
    lifeline.type = "Service";
    if (changeSet != null) {
      lifeline.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
      lifeline.typeChange = new TextChangeModel_V001(changeSet, "Store");
    }
    SequenceDiagramModel_V001 diagram = new SequenceDiagramModel_V001(null);
    diagram.elements.add(lifeline);
    return diagram;
  }
}
