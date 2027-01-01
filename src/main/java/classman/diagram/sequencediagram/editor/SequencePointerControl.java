package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.PointerListener;
import classman.diagram.common.editor.ProhibitionCursor;
import classman.diagram.common.editor.ResizeSide;
import classman.diagram.common.editor.shape.ShapeHandle;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.NoteArea;

import java.awt.Cursor;
import java.awt.geom.Point2D;
import java.util.function.Consumer;
import java.util.function.DoubleUnaryOperator;

/** What the mouse does in the sequence diagram editor: a press selects the lifeline below it, dragging moves it
 * sideways. While the tool for messages is armed, a press on a lifeline starts a message, which is drawn by dragging to
 * another lifeline. Distances which the user judges on the screen are given in pixels and turned into units of the
 * diagram, so they feel the same at every zoom. */
class SequencePointerControl implements PointerListener {
  static final double HIT_PIXELS = 4;

  private final SequenceDiagramEditing editing;
  private final Runnable showDiagram;
  private final Runnable messageDrawn;
  private final Consumer<MessageArea> editMessage;
  private final Consumer<NoteArea> editNote;
  private final Consumer<LifelineModel_V001> editLifelineName;
  private final Consumer<LifelineModel_V001> editLifelineType;
  private final Consumer<LifelineModel_V001> editStereotype;
  private final Consumer<TaggedValueModel_V001> editTaggedValue;
  private final Consumer<FragmentTextTarget> editFragmentText;
  private final Consumer<BoxModel_V001> editFreeBox;
  private final Consumer<LinkModel_V001> editLinkName;
  private final Consumer<Point2D> showContextMenu;
  private final DoubleUnaryOperator toDiagramLength;

  /** @param showDiagram shows the diagram and the selection as the editing has them now
   * @param messageDrawn is run when the user has drawn a message from one lifeline to another, so that it can ask for
   * its text (which is typed at once)
   * @param editMessage lets the user change the text of a message
   * @param editNote lets the user change the text of a note
   * @param editLifelineName lets the user change the name of a lifeline
   * @param editLifelineType lets the user change the type of a lifeline
   * @param editStereotype lets the user type the stereotype of a lifeline
   * @param editTaggedValue lets the user change a tagged value of the selected lifeline
   * @param editFragmentText lets the user change the guard of an operand or the free text of a fragment
   * @param editFreeBox lets the user change the text of a free box
   * @param editLinkName lets the user change the name of a link
   * @param showContextMenu shows the menu of the selected note or lifeline, or of the end handle of the selected anchor line,
   * at the point of the diagram
   * @param toDiagramLength turns a length in pixels of the screen into a length in units of the diagram */
  SequencePointerControl(SequenceDiagramEditing editing, Runnable showDiagram, Runnable messageDrawn,
                         Consumer<MessageArea> editMessage, Consumer<NoteArea> editNote,
                         Consumer<LifelineModel_V001> editLifelineName,
                         Consumer<LifelineModel_V001> editLifelineType,
                         Consumer<LifelineModel_V001> editStereotype,
                         Consumer<TaggedValueModel_V001> editTaggedValue,
                         Consumer<FragmentTextTarget> editFragmentText,
                         Consumer<BoxModel_V001> editFreeBox, Consumer<LinkModel_V001> editLinkName,
                         Consumer<Point2D> showContextMenu,
                         DoubleUnaryOperator toDiagramLength) {
    this.editing = editing;
    this.showDiagram = showDiagram;
    this.messageDrawn = messageDrawn;
    this.editMessage = editMessage;
    this.editNote = editNote;
    this.editLifelineName = editLifelineName;
    this.editLifelineType = editLifelineType;
    this.editStereotype = editStereotype;
    this.editTaggedValue = editTaggedValue;
    this.editFragmentText = editFragmentText;
    this.editFreeBox = editFreeBox;
    this.editLinkName = editLinkName;
    this.showContextMenu = showContextMenu;
    this.toDiagramLength = toDiagramLength;
  }

  /** The cursor is a hand while the format painter is armed, a cross while another tool is armed, and shows the change
   * of the width at the left or right side of a head or a note, but not on a handle of the selected anchor line, which
   * is dragged instead. */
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
    if (editing.isOnActivationEnd(at, tolerance)) {
      return Cursor.getPredefinedCursor(Cursor.S_RESIZE_CURSOR);
    }
    if (editing.isOnOpenEndOfSelectedMessage(at, tolerance) || editing.isOnEndOfSelectedMessage(at, tolerance)) {
      return Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR);
    }
    ResizeSide side = editing.resizeSideAt(at, tolerance);
    if (side == null && editing.isOnDividerOfFragment(at, tolerance)) {
      return Cursor.getPredefinedCursor(Cursor.S_RESIZE_CURSOR);
    }
    if (side == null && editing.isOnPentagonOfSelectedFragment(at)) {
      return Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR);
    }
    if (side == null) {
      return Cursor.getDefaultCursor();
    }
    return Cursor.getPredefinedCursor(side == ResizeSide.LEFT ? Cursor.W_RESIZE_CURSOR : Cursor.E_RESIZE_CURSOR);
  }

  @Override
  public Cursor cursorWhileDragged(Point2D at) {
    return editing.isDropForbidden() ? ProhibitionCursor.get() : null;
  }

  /** While the tool for messages is armed, the lifeline which a press would start a message at is marked, so that the
   * user sees whether the mouse has caught one. */
  @Override
  public void hovered(Point2D at) {
    if (editing.hoverAt(at, toDiagramLength.applyAsDouble(HIT_PIXELS))) {
      showDiagram.run();
    }
  }

  /** A press selects what is below it. Dragging moves the selected lifeline, or changes the width of a head if the
   * press was at its left or right side. While the tool for messages is armed, a
   * press on a lifeline starts a message instead, and nothing is selected. A press while the format painter is armed
   * gives the note below it the style which was picked up. */
  @Override
  public void pressed(Point2D at) {
    double tolerance = toDiagramLength.applyAsDouble(HIT_PIXELS);
    if (editing.isFormatPainterArmed()) {
      editing.paintFormatAt(at, tolerance);
    }
    else if (editing.isToolArmed()) {
      editing.startDrawing(at, tolerance);
    }
    else {
      editing.selectAt(at, tolerance);
      editing.startDrag(at, tolerance);
      editing.startRubberBand(at);
    }
    showDiagram.run();
  }

  /** A press with Ctrl on an element adds it to the selected elements, or takes it out if it is among them. A press on
   * empty space starts a rectangle which adds the elements in it to the selection. While a tool or the format painter
   * is armed, Ctrl makes no difference. */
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
    editing.dragTo(at);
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
      editFreeBox.accept(placedText);
    }
    if (editing.hasPendingMessage()) {
      messageDrawn.run();
    }
  }

  /** A double click on a waypoint of the selected anchor line deletes it, one on the line itself puts a new waypoint
   * there. A double click on the icon of a link opens what it leads to, one on its name lets the user change the name.
   * A double click on a note lets the user change its text, one on the text of a message, or on its arrow, the text of
   * the message, and so does one on the free text stereotype or on a tagged value of the selected lifeline, and one on the
   * name or the type of a lifeline. Anywhere else it only selects, and nothing
   * happens while the tool is armed. */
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
    if (editing.linkAt(at) != null) {
      editing.selectAt(at, tolerance);
      showDiagram.run();
      if (editing.isOnNameOfSelectedLink(at) && editing.canRenameSelectedLink()) {
        editLinkName.accept(editing.selectedLink());
      }
      else {
        editing.openSelectedLink();
      }
      return;
    }
    NoteArea note = editing.editableNoteAt(at, tolerance);
    if (note != null) {
      editNote.accept(note);
      return;
    }
    LifelineModel_V001 stereotypeOwner = editing.editableStereotypeAt(at);
    if (stereotypeOwner != null) {
      editStereotype.accept(stereotypeOwner);
      return;
    }
    TaggedValueModel_V001 taggedValue = editing.editableTaggedValueAt(at);
    if (taggedValue != null) {
      editTaggedValue.accept(taggedValue);
      return;
    }
    MessageArea message = editing.editableMessageAt(at, tolerance);
    if (message != null) {
      editMessage.accept(message);
      return;
    }
    LifelineModel_V001 named = editing.editableLifelineNameAt(at);
    if (named != null) {
      editing.selectAt(at, tolerance);
      showDiagram.run();
      editLifelineName.accept(named);
      return;
    }
    LifelineModel_V001 typed = editing.editableTypeAt(at);
    if (typed != null) {
      editing.selectAt(at, tolerance);
      showDiagram.run();
      editLifelineType.accept(typed);
      return;
    }
    FragmentTextTarget fragmentText = editing.editableFragmentTextAt(at);
    if (fragmentText != null) {
      editing.selectAt(at, tolerance);
      showDiagram.run();
      editFragmentText.accept(fragmentText);
      return;
    }
    editing.selectAt(at, tolerance);
    showDiagram.run();
    BoxModel_V001 freeBox = editing.selectedFreeBox();
    if (freeBox != null && editing.freeBoxHandleAt(at, tolerance) == null) {
      editFreeBox.accept(freeBox);
    }
  }

  /** The context menu selects what is below the point, like a press, and is shown if that is a note, a lifeline, a
   * fragment or a free box, the text of the selected message, or a handle at
   * an end of the selected anchor line (the press doesn't select anything else there). Nothing else has a menu yet, and
   * nothing happens while the tool for messages is armed. */
  @Override
  public void contextMenuRequested(Point2D at) {
    if (editing.isToolArmed()) {
      return;
    }
    double tolerance = toDiagramLength.applyAsDouble(HIT_PIXELS);
    editing.selectAt(at, tolerance);
    showDiagram.run();
    if (editing.selectedLifeline() != null || editing.selectedNote() != null || editing.selectedLink() != null
        || editing.selectedFragment() != null || editing.selectedFreeBox() != null
        || editing.movableMessageTextAt(at) != null || editing.endHandleAt(at, tolerance) != null
        || !editing.hasSelection() && editing.canShowDiagramInModel()) {
      showContextMenu.accept(at);
    }
  }
}
