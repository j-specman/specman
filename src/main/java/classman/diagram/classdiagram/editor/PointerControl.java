package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.shape.ShapeHandle;
import classman.diagram.classdiagram.model.v001.AbstractBoxModel_V001;
import classman.diagram.common.editor.ResizeEdge;
import classman.diagram.common.editor.ResizeSide;
import classman.diagram.common.editor.PointerListener;
import classman.diagram.classdiagram.render.SceneTextArea;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;

import java.awt.Cursor;
import java.awt.geom.Point2D;
import java.util.function.Consumer;
import java.util.function.DoubleUnaryOperator;

/** What the mouse does in the editor: a press selects the box or relation below it, dragging moves the selected box
 * or a handle of the relation, a double click on one of its texts lets the user change the text, and the context menu
 * of a class lets the user add parts to it. A class changes its width where the mouse is at its left or right side,
 * which the cursor shows. Distances which the user judges on the screen are given in pixels and
 * turned into units of the diagram, so they feel the same at every zoom. */
class PointerControl implements PointerListener {
  static final double HIT_PIXELS = 4;
  private static final double SNAP_PIXELS = 6;

  private final DiagramEditing editing;
  private final Runnable showDiagram;
  private final Consumer<SceneTextArea> editText;
  private final Consumer<BoxModel_V001> editFreeBoxText;
  private final Consumer<LinkModel_V001> editLinkName;
  private final Consumer<Point2D> showContextMenu;
  private final DoubleUnaryOperator toDiagramLength;

  /** @param showDiagram shows the diagram and the selection as the editing has them now
   * @param editText lets the user change a text of the diagram
   * @param editFreeBoxText lets the user change the text of a free box
   * @param editLinkName lets the user change the name of a link
   * @param showContextMenu shows the menu of the selected class or note at the point of the diagram
   * @param toDiagramLength turns a length in pixels of the screen into a length in units of the diagram */
  PointerControl(DiagramEditing editing, Runnable showDiagram, Consumer<SceneTextArea> editText,
                 Consumer<BoxModel_V001> editFreeBoxText, Consumer<LinkModel_V001> editLinkName,
                 Consumer<Point2D> showContextMenu, DoubleUnaryOperator toDiagramLength) {
    this.editing = editing;
    this.showDiagram = showDiagram;
    this.editText = editText;
    this.editFreeBoxText = editFreeBoxText;
    this.editLinkName = editLinkName;
    this.showContextMenu = showContextMenu;
    this.toDiagramLength = toDiagramLength;
  }

  /** The cursor shows what a press would do: it draws a relation while the tool for relations is armed, it changes
   * the width at the left or right side of a class or note, except where a handle of the selected relation is: a drag there
   * moves the handle. */
  @Override
  public Cursor cursorAt(Point2D at) {
    if (editing.isFormatPainterArmed()) {
      return Cursor.getPredefinedCursor(Cursor.HAND_CURSOR);
    }
    if (editing.isToolArmed()) {
      return Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR);
    }
    double tolerance = toDiagramLength.applyAsDouble(HIT_PIXELS);
    ShapeHandle freeBoxHandle = editing.freeBoxHandleAt(at, tolerance);
    if (freeBoxHandle != null) {
      return Cursor.getPredefinedCursor(freeBoxHandle.cursor);
    }
    ResizeEdge<AbstractBoxModel_V001> edge = editing.resizeTargetAt(at, tolerance);
    if (edge == null) {
      return Cursor.getDefaultCursor();
    }
    return Cursor.getPredefinedCursor(edge.side == ResizeSide.LEFT ? Cursor.W_RESIZE_CURSOR : Cursor.E_RESIZE_CURSOR);
  }

  /** A press selects what is below it. Dragging moves a handle of the selected relation if the press was on one,
   * a side of a class changes its width, otherwise the selected box is moved. While a tool is armed, a
   * press on a class (or a note, for the anchor) starts a connection instead, which is drawn by dragging to a class, and
   * nothing is selected. A press while the format painter is armed gives the element below it the style which was
   * picked up. */
  @Override
  public void pressed(Point2D at) {
    double tolerance = toDiagramLength.applyAsDouble(HIT_PIXELS);
    if (editing.isFormatPainterArmed()) {
      editing.paintFormatAt(at, tolerance);
      showDiagram.run();
      return;
    }
    if (editing.isToolArmed()) {
      editing.startDrawing(at, tolerance);
      showDiagram.run();
      return;
    }
    editing.selectAt(at, tolerance);
    editing.startDrag(at, tolerance);
    editing.startRubberBand(at);
    showDiagram.run();
  }

  /** A press with Ctrl on a box adds it to the selected boxes, or takes it out if it is among them. A press on empty
   * space starts a rectangle which adds the boxes in it to the selection. Nothing else is selected this way, so a
   * press on a relation does nothing. While a tool or the format painter is armed, Ctrl makes no difference. */
  @Override
  public void pressedWithCtrl(Point2D at) {
    if (editing.isFormatPainterArmed() || editing.isToolArmed()) {
      pressed(at);
      return;
    }
    editing.pressWithCtrl(at, toDiagramLength.applyAsDouble(HIT_PIXELS));
    showDiagram.run();
  }

  @Override
  public void dragged(Point2D at) {
    editing.dragTo(at, toDiagramLength.applyAsDouble(SNAP_PIXELS));
    showDiagram.run();
  }

  /** With the tool for a text on, the release puts the text, which got the width the mouse was pulled open to, and
   * starts the typing into it. */
  @Override
  public void released(Point2D at) {
    editing.endDrag();
    showDiagram.run();
    BoxModel_V001 placedText = editing.takePlacedFreeText();
    if (placedText != null) {
      editFreeBoxText.accept(placedText);
    }
  }

  /** A double click on a waypoint of the selected relation deletes it, one on its line elsewhere adds a waypoint. A
   * double click on a text of the box it selects, or on a text of a relation, lets the user change the text. One on the
   * icon of a link opens what it leads to, one on its name lets the user change the name. Nothing of this happens while a
   * tool is armed. */
  @Override
  public void doubleClicked(Point2D at) {
    if (editing.isToolArmed()) {
      return;
    }
    double tolerance = toDiagramLength.applyAsDouble(HIT_PIXELS);
    if (editing.deleteWaypointAt(at, tolerance) || editing.insertWaypointAt(at, tolerance)) {
      showDiagram.run();
      return;
    }
    editing.selectAt(at, tolerance);
    showDiagram.run();
    if (editing.selectedLink() != null) {
      if (editing.isOnNameOfSelectedLink(at) && editing.canRenameSelectedLink()) {
        editLinkName.accept(editing.selectedLink());
      }
      else {
        editing.openSelectedLink();
      }
      return;
    }
    BoxModel_V001 freeBox = editing.selectedFreeBox();
    if (freeBox != null) {
      if (editing.freeBoxHandleAt(at, tolerance) == null) {
        editFreeBoxText.accept(freeBox);
      }
      return;
    }
    SceneTextArea text = editing.editableTextAt(at);
    if (text != null) {
      editText.accept(text);
    }
  }

  /** The context menu selects what is below the point, like a press, and is shown if that is a class, a note, a free
   * box or a link, an end
   * handle of the selected relation (the press doesn't select anything else there), a text which can be moved, or the
   * free area of the diagram, which has the menu of the diagram. Nothing else has a menu yet, and nothing happens while a
   * tool is armed. */
  @Override
  public void contextMenuRequested(Point2D at) {
    if (editing.isToolArmed()) {
      return;
    }
    editing.selectAt(at, toDiagramLength.applyAsDouble(HIT_PIXELS));
    showDiagram.run();
    boolean onEndHandle = editing.endHandleAt(at, toDiagramLength.applyAsDouble(HIT_PIXELS)) != null;
    boolean onMovableText = editing.movableTextAt(at) != null;
    boolean onFreeArea = !editing.hasSelection();
    if (editing.selectedClass() != null || editing.selectedNote() != null || editing.selectedFreeBox() != null
        || editing.selectedLink() != null || onEndHandle || onMovableText || onFreeArea) {
      showContextMenu.accept(at);
    }
  }
}
