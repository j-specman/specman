package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.AnchorLineArea;
import classman.diagram.sequencediagram.render.DestroyArea;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.NoteArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;

/** What a click selects: the element at a point of the diagram. A note is on top of everything, then come a destroy, a
 * bar, a fragment (before the lifeline, whose line runs below its pentagon), a lifeline, a message (a lifeline is
 * not taken for it, whose line it reaches) and an anchor line. */
final class ElementHits {
  private ElementHits() {
  }

  /** @return the element which the point is on or at most the tolerance away from, null if there is none */
  static AbstractElementModel_V001 at(SequenceDiagramLayout layout, Point2D point, double tolerance) {
    NoteArea note = layout.noteAreaAt(point, tolerance);
    if (note != null) {
      return note.note;
    }
    DestroyArea destroy = layout.destroyAreaAt(point, tolerance);
    if (destroy != null) {
      return destroy.destroy;
    }
    ActivationArea activation = layout.activationAreaAt(point);
    if (activation != null) {
      return activation.activation;
    }
    FragmentArea fragment = FragmentHits.selectableAt(layout, point, tolerance);
    if (fragment != null) {
      return fragment.fragment;
    }
    LifelineArea lifeline = layout.areaAt(point, tolerance);
    if (lifeline != null) {
      return lifeline.lifeline;
    }
    MessageArea message = layout.messageAreaAt(point, tolerance);
    if (message != null) {
      return message.message;
    }
    AnchorLineArea anchorLine = layout.anchorLineAreaAt(point, tolerance);
    return anchorLine != null ? anchorLine.anchorLine : null;
  }
}
