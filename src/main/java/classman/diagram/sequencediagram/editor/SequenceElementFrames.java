package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.shape.ShapeLayout;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.AnchorLineArea;
import classman.diagram.sequencediagram.render.DestroyArea;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.NoteArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** What the elements of a sequence diagram which can be selected take up on the screen: the frame which marks them when
 * several are selected, and which the rubber band has to enclose completely to select them. */
final class SequenceElementFrames {
  /** How far the frame of a line reaches around it, so that it can be seen. */
  private static final double LINE_REACH = 3;

  private SequenceElementFrames() {
  }

  /** @return the frame of the element: the head of a lifeline, the message with its text, the note, the X of a destroy,
   * the bar, the box of a fragment, the route of an anchor line, the frame of a free box. Null if the element can't be selected, or the layout
   * doesn't show it. */
  static Rectangle2D of(SequenceDiagramLayout layout, AbstractElementModel_V001 element) {
    if (element instanceof LifelineModel_V001 lifeline) {
      LifelineArea area = layout.areaOf(lifeline);
      return area != null ? area.head : null;
    }
    if (element instanceof MessageModel_V001 message) {
      MessageArea area = layout.areaOf(message);
      return area != null ? area.frame() : null;
    }
    if (element instanceof SequenceNoteModel_V001 note) {
      NoteArea area = layout.areaOf(note);
      return area != null ? area.frame : null;
    }
    if (element instanceof LinkModel_V001 link) {
      LinkArea area = layout.areaOf(link);
      return area != null ? area.frame : null;
    }
    if (element instanceof DestroyModel_V001 destroy) {
      DestroyArea area = layout.areaOf(destroy);
      return area != null ? area.frame() : null;
    }
    if (element instanceof ActivationModel_V001 activation) {
      ActivationArea area = layout.areaOf(activation);
      return area != null ? area.bar : null;
    }
    if (element instanceof FragmentModel_V001 fragment) {
      FragmentArea area = layout.areaOf(fragment);
      return area != null ? area.box : null;
    }
    if (element instanceof AnchorLineModel_V001 anchorLine) {
      AnchorLineArea area = layout.areaOf(anchorLine);
      return area != null ? routeOf(area) : null;
    }
    if (element instanceof BoxModel_V001 freeBox) {
      ShapeLayout shape = layout.freeBoxOf(freeBox);
      return shape != null ? shape.frame : null;
    }
    return null;
  }

  private static Rectangle2D routeOf(AnchorLineArea area) {
    List<Point2D> points = area.points();
    Rectangle2D.Double route = new Rectangle2D.Double(points.get(0).getX(), points.get(0).getY(), 0, 0);
    for (Point2D point : points) {
      route.add(point);
    }
    route.setRect(route.x - LINE_REACH, route.y - LINE_REACH, route.width + 2 * LINE_REACH,
      route.height + 2 * LINE_REACH);
    return route;
  }

  /** @return the elements which can be selected and which the layout shows, in the order of the diagram */
  static List<AbstractElementModel_V001> selectable(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout) {
    return model.allElements().stream().filter(element -> of(layout, element) != null).toList();
  }

  /** @return the selectable elements whose frame lies completely inside of the area */
  static List<AbstractElementModel_V001> inside(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout,
                                                Rectangle2D area) {
    return selectable(model, layout).stream().filter(element -> area.contains(of(layout, element))).toList();
  }
}
