package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.render.ClassDiagramScene;
import classman.diagram.common.editor.InlineTextSpec;
import classman.diagram.common.editor.shape.GridSnap;
import classman.diagram.common.editor.shape.ShapeHandle;
import classman.diagram.common.editor.shape.ShapeHandles;
import classman.diagram.common.editor.shape.ShapeMoveDrag;
import classman.diagram.common.editor.shape.ShapeTextSpecs;
import classman.diagram.common.model.v001.change.ShapeTextSlots_V001;
import classman.diagram.common.model.v001.change.TextTracking_V001;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.shape.HorizontalAlign_V001;
import classman.diagram.common.model.v001.shape.TextAlignModel_V001;
import classman.diagram.common.model.v001.shape.VerticalAlign_V001;
import classman.diagram.common.render.shape.ShapeLayout;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;

import java.awt.geom.Point2D;
import java.util.List;
import java.util.Objects;

/** What the editor of the class diagram does with the free boxes, the colored areas below the parts of the diagram,
 * apart from the selection and the report of operations, which {@link DiagramEditing} keeps: their handles, the drags
 * which the handles and the box start, putting a new box into the diagram and giving a box its text. */
final class FreeBoxEditing {
  static final int NEW_BOX_WIDTH = 240;
  static final int NEW_BOX_HEIGHT = 160;
  static final int NEW_TEXT_WIDTH = 160;
  private static final String TRANSPARENT = "#00000000";

  private final ClassEditorHost host;

  FreeBoxEditing(ClassEditorHost host) {
    this.host = host;
  }

  /** @return the handle of the box which the point is at most the tolerance away from, null if there is none or the
   * scene doesn't show the box */
  ShapeHandle handleAt(BoxModel_V001 box, ClassDiagramScene scene, Point2D point, double tolerance) {
    ShapeLayout layout = scene.freeBoxOf(box);
    return layout == null ? null : ShapeHandles.at(ShapeHandle.of(box), layout.frame, box.radius, point, tolerance);
  }

  /** @return the points of the handles of the box, the one for the radius if it is asked for, else those for the size */
  List<Point2D> handlePoints(BoxModel_V001 box, ClassDiagramScene scene, boolean isRadius) {
    ShapeLayout layout = scene.freeBoxOf(box);
    return layout == null ? List.of() : ShapeHandles.pointsOf(ShapeHandle.of(box), layout.frame, box.radius,
      handle -> (handle == ShapeHandle.RADIUS) == isRadius);
  }

  /** @return the drag which a press at the point starts on the box: a handle changes the size or the radius, anywhere
   * else the box moves. The diagram has no grid, so sizes are whole numbers. Null if the scene doesn't show the box. */
  Drag dragOf(BoxModel_V001 box, ClassDiagramScene scene, Point2D at, double tolerance) {
    ShapeLayout layout = scene.freeBoxOf(box);
    if (layout == null) {
      return null;
    }
    ShapeHandle handle = handleAt(box, scene, at, tolerance);
    if (handle == null) {
      return new FreeBoxDrag(new ShapeMoveDrag(box, at));
    }
    return new FreeBoxDrag(ShapeHandles.dragOf(handle, box, layout.frame, new GridSnap(null, () -> false),
      host.renderer()::minimumHeightOf, () -> false));
  }

  /** @return the drag which moves the box by the distance to which the mouse is dragged from the origin */
  Drag moveFromOrigin(BoxModel_V001 box) {
    return new FreeBoxDrag(new ShapeMoveDrag(box, new Point2D.Double(0, 0)));
  }

  /** Puts a new box into the diagram, its top left corner at the given point, in the usual size, with its text at the
   * top left. It lies on top of the boxes which are there: it is written after the last of them, or at the start of the
   * elements if there is none, so that the source shows the order. It is marked as added by the change set, if there
   * is one.
   * @return the box */
  BoxModel_V001 putNewBox(ClassDiagramModel_V001 model, int x, int y, String id, String changeSet) {
    BoxModel_V001 box = new BoxModel_V001(x, y, NEW_BOX_WIDTH);
    box.height = NEW_BOX_HEIGHT;
    box.align = new TextAlignModel_V001(HorizontalAlign_V001.LEFT, VerticalAlign_V001.TOP);
    box.id = id;
    if (changeSet != null) {
      box.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
    }
    model.elements.add(indexAfterLastBox(model), box);
    return box;
  }

  /** Puts a new text into the diagram: a box without a height, so that it is as high as its text, whose fill and line are
   * transparent, with its text at the top left. It lies on top of the boxes which are there, like {@link #putNewBox}.
   * @return the box */
  BoxModel_V001 putNewText(ClassDiagramModel_V001 model, int x, int y, String id, String changeSet) {
    BoxModel_V001 box = putNewBox(model, x, y, id, changeSet);
    box.width = NEW_TEXT_WIDTH;
    box.height = null;
    box.style.fill = TRANSPARENT;
    box.style.lineColor = TRANSPARENT;
    return box;
  }

  private int indexAfterLastBox(ClassDiagramModel_V001 model) {
    int index = 0;
    for (int i = 0; i < model.elements.size(); i++) {
      if (model.elements.get(i) instanceof BoxModel_V001) {
        index = i + 1;
      }
    }
    return index;
  }

  /** @return what the text field for the text of the box needs to know */
  InlineTextSpec textSpecOf(AbstractShapeModel_V001 box, ClassDiagramScene scene) {
    ShapeLayout layout = scene.freeBoxOf(box);
    if (layout == null) {
      throw new IllegalArgumentException("The diagram doesn't show the box");
    }
    return ShapeTextSpecs.of(layout);
  }

  /** Gives the box the text; the empty text takes the text away. While changes are tracked, the old text becomes the
   * backup of the change set, unless a change set has added or removed the box itself, which is a change as a whole.
   * @return true if the text is another one now */
  boolean setText(AbstractShapeModel_V001 box, String text, String changeSet) {
    String newText = text.isEmpty() ? null : text;
    if (Objects.equals(box.text, newText)) {
      return false;
    }
    TextTracking_V001.set(ShapeTextSlots_V001.textOf(box), text, changeSet, box.change == null);
    return true;
  }
}
