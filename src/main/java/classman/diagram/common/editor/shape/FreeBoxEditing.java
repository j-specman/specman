package classman.diagram.common.editor.shape;

import classman.diagram.common.editor.InlineTextSpec;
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
import java.util.function.ToDoubleFunction;

/** What an editor does with the free boxes, the colored areas below the parts of a class or sequence diagram, apart
 * from the selection and the report of operations, which the editor of the diagram keeps: their handles, the drags
 * which the handles and the box start, putting a new box into the diagram and giving a box its text. The editor tells
 * where the box is drawn, it is the same for both kinds of diagram. */
public final class FreeBoxEditing {
  public static final int NEW_BOX_WIDTH = 240;
  public static final int NEW_BOX_HEIGHT = 160;
  public static final int NEW_TEXT_WIDTH = 160;
  private static final String TRANSPARENT = "#00000000";
  private static final GridSnap NO_GRID = new GridSnap(null, () -> false);

  private final ToDoubleFunction<AbstractShapeModel_V001> minimumHeightOf;

  /** @param minimumHeightOf tells the height which the text of a box needs at its width, the least which the editor
   * lets the box be made */
  public FreeBoxEditing(ToDoubleFunction<AbstractShapeModel_V001> minimumHeightOf) {
    this.minimumHeightOf = minimumHeightOf;
  }

  /** @param layout where the box is drawn, null if the diagram doesn't show it
   * @return the handle of the box which the point is at most the tolerance away from, null if there is none */
  public ShapeHandle handleAt(BoxModel_V001 box, ShapeLayout layout, Point2D point, double tolerance) {
    return layout == null ? null : ShapeHandles.at(ShapeHandle.of(box), layout.frame, box.radius, point, tolerance);
  }

  /** @param layout where the box is drawn, null if the diagram doesn't show it
   * @return the points of the handles of the box, the one for the radius if it is asked for, else those for the size */
  public List<Point2D> handlePoints(BoxModel_V001 box, ShapeLayout layout, boolean isRadius) {
    return layout == null ? List.of() : ShapeHandles.pointsOf(ShapeHandle.of(box), layout.frame, box.radius,
      handle -> (handle == ShapeHandle.RADIUS) == isRadius);
  }

  /** @param layout where the box is drawn
   * @return the drag which a press at the point starts on the box: a handle changes the size or the radius, anywhere
   * else the box moves. The diagram has no grid, so sizes are whole numbers. Null if the diagram doesn't show the box. */
  public ShapeDrag dragOf(BoxModel_V001 box, ShapeLayout layout, Point2D at, double tolerance) {
    if (layout == null) {
      return null;
    }
    ShapeHandle handle = handleAt(box, layout, at, tolerance);
    if (handle == null) {
      return new ShapeMoveDrag(box, at);
    }
    return ShapeHandles.dragOf(handle, box, layout.frame, NO_GRID, minimumHeightOf,
      () -> false);
  }

  /** @return the drag which moves the box by the distance to which the mouse is dragged from the origin */
  public ShapeDrag moveFromOrigin(BoxModel_V001 box) {
    return new ShapeMoveDrag(box, new Point2D.Double(0, 0));
  }

  /** Puts a new box into the elements of the diagram, its top left corner at the given point, in the usual size, with
   * its text at the top left. It lies on top of the boxes which are there: it is written after the last of them, or at
   * the start of the elements if there is none, so that the source shows the order. It is marked as added by the change
   * set, if there is one.
   * @return the box */
  public BoxModel_V001 putNewBox(List<? super BoxModel_V001> elements, int x, int y, String id, String changeSet) {
    BoxModel_V001 box = newBox(x, y, id, changeSet);
    insert(elements, box);
    return box;
  }

  /** Puts a new text into the elements of the diagram: a box without a height, so that it is as high as its text, whose
   * fill and line are transparent, with its text at the top left. It lies on top of the boxes which are there, like
   * {@link #putNewBox}.
   * @return the box */
  public BoxModel_V001 putNewText(List<? super BoxModel_V001> elements, int x, int y, String id, String changeSet) {
    BoxModel_V001 box = newText(x, y, id, changeSet);
    insert(elements, box);
    return box;
  }

  /** @return a new box in the usual size, marked as added by the change set if there is one, which is not part of any
   * diagram yet, see {@link #insert} */
  public BoxModel_V001 newBox(int x, int y, String id, String changeSet) {
    BoxModel_V001 box = new BoxModel_V001(x, y, NEW_BOX_WIDTH);
    box.height = NEW_BOX_HEIGHT;
    box.align = new TextAlignModel_V001(HorizontalAlign_V001.LEFT, VerticalAlign_V001.TOP);
    box.id = id;
    if (changeSet != null) {
      box.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
    }
    return box;
  }

  /** @return a new text without a frame, see {@link #putNewText}, which is not part of any diagram yet */
  public BoxModel_V001 newText(int x, int y, String id, String changeSet) {
    BoxModel_V001 box = newBox(x, y, id, changeSet);
    box.width = NEW_TEXT_WIDTH;
    box.height = null;
    box.style.fill = TRANSPARENT;
    box.style.lineColor = TRANSPARENT;
    return box;
  }

  /** Puts the box into the elements of the diagram, on top of the boxes which are there. */
  public void insert(List<? super BoxModel_V001> elements, BoxModel_V001 box) {
    elements.add(indexAfterLastBox(elements), box);
  }

  /** Prepares a new box or text for the mouse to pull open, with its top left corner at the given point. Nothing is put
   * into the diagram yet, see {@link FreeBoxPlacement}. A text keeps its usual height unless the mouse makes it higher
   * than its text needs. The diagram has no grid, so sizes are whole numbers. */
  public FreeBoxPlacement startPlacement(FreeBoxTool tool, int x, int y, String id, String changeSet) {
    if (tool == FreeBoxTool.TEXT) {
      BoxModel_V001 text = newText(x, y, id, changeSet);
      return new FreeBoxPlacement(tool, text, new TextFieldPlacementDrag(text, NO_GRID, minimumHeightOf), this);
    }
    BoxModel_V001 box = newBox(x, y, id, changeSet);
    return new FreeBoxPlacement(tool, box, new BoxPlacementDrag(box, NO_GRID, minimumHeightOf), this);
  }

  private static int indexAfterLastBox(List<? super BoxModel_V001> elements) {
    int index = 0;
    for (int i = 0; i < elements.size(); i++) {
      if (elements.get(i) instanceof BoxModel_V001) {
        index = i + 1;
      }
    }
    return index;
  }

  /** @param layout where the box is drawn
   * @return what the text field for the text of the box needs to know */
  public InlineTextSpec textSpecOf(ShapeLayout layout) {
    if (layout == null) {
      throw new IllegalArgumentException("The diagram doesn't show the box");
    }
    return ShapeTextSpecs.of(layout);
  }

  /** Gives the box the text; the empty text takes the text away. While changes are tracked, the old text becomes the
   * backup of the change set, unless a change set has added or removed the box itself, which is a change as a whole.
   * @return true if the text is another one now */
  public boolean setText(AbstractShapeModel_V001 box, String text, String changeSet) {
    String newText = text.isEmpty() ? null : text;
    if (Objects.equals(box.text, newText)) {
      return false;
    }
    TextTracking_V001.set(ShapeTextSlots_V001.textOf(box), text, changeSet, box.change == null);
    return true;
  }
}
