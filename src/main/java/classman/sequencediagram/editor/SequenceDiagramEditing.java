package classman.sequencediagram.editor;

import classman.common.editor.AbstractDiagramEditing;
import classman.common.editor.ElementIds;
import classman.common.editor.ResizeSide;
import classman.common.editor.SelectionMarks;
import classman.common.model.v001.ChangeModel_V001;
import classman.common.model.v001.ChangeType_V001;
import classman.common.render.Scene;
import classman.common.model.v001.AbstractElementModel_V001;
import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.change.MessageTextChanger_V001;
import classman.sequencediagram.model.v001.change.SequenceElementDeleter_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;
import classman.sequencediagram.render.LifelineArea;
import classman.sequencediagram.render.MessageArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The operations of the sequence diagram editor on the diagram, without any window. Each operation writes the new
 * source and reports it to the host. The host keeps the history: undo and redo are forwarded to it, but only for the
 * sources which this editing reported itself, so they never reach back to what happened before the editor was opened. */
public class SequenceDiagramEditing extends AbstractDiagramEditing<SequenceDiagramParseException> {
  private static final double DEFAULT_LINE_TOLERANCE = 4;
  private final SequenceEditorHost host;
  private final SequenceDiagramSerializer_V001 serializer = new SequenceDiagramSerializer_V001();
  private SequenceDiagramModel_V001 model;
  private SequenceDiagramLayout layout;
  private LifelineModel_V001 selected;
  private MessageModel_V001 selectedMessage;
  private final ElementIds ids = new ElementIds(new SecureRandom());
  private LifelineGesture drag;
  private MessageKind_V001 armedMessageKind;
  private MessageDrawing drawing;
  private final MessageTextChanger_V001 textChanger = new MessageTextChanger_V001();
  private final SequenceElementDeleter_V001 deleter = new SequenceElementDeleter_V001();
  private MessageModel_V001 pendingMessage;
  private final List<LifelineModel_V001> lifelinesGivenId = new ArrayList<>();

  /** @throws SequenceDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram refers to a lifeline which it doesn't have */
  public SequenceDiagramEditing(String source, SequenceEditorHost host) throws SequenceDiagramParseException {
    super(host);
    this.host = host;
    open(source);
  }

  @Override
  protected void load(String newSource) throws SequenceDiagramParseException {
    model = new SequenceDiagramParser_V001().parse(newSource);
    layout = host.renderer().laidOut(model);
    selected = null;
    selectedMessage = null;
    drag = null;
    armedMessageKind = null;
    drawing = null;
    pendingMessage = null;
    lifelinesGivenId.clear();
  }

  /** @return the name which the diagram has in its source, null if it has none. The editor doesn't change it. */
  public String diagramName() { return model.name; }

  /** @return the picture of the diagram as it is now */
  public Scene scene() { return layout.scene; }

  /** Selects the lifeline whose head is at the point of the diagram, or whose line is at most the tolerance away, or
   * else the message whose text is there or whose arrow is at most the tolerance away, or nothing if there is none.
   * Only one thing is selected at a time. */
  public void selectAt(Point2D point, double tolerance) {
    LifelineArea hit = layout.areaAt(point, tolerance);
    selected = hit != null ? hit.lifeline : null;
    MessageArea messageHit = hit == null ? layout.messageAreaAt(point, tolerance) : null;
    selectedMessage = messageHit != null ? messageHit.message : null;
  }

  /** Selects the lifeline or message at the point, or nothing if there is none. */
  public void selectAt(Point2D point) {
    selectAt(point, DEFAULT_LINE_TOLERANCE);
  }

  public void deselect() {
    selected = null;
    selectedMessage = null;
  }

  public boolean hasSelection() { return selected != null || selectedMessage != null; }

  public LifelineModel_V001 selectedLifeline() { return selected; }

  public MessageModel_V001 selectedMessage() { return selectedMessage; }

  /** @return the head of the selected lifeline, null if none is selected */
  public Rectangle2D selectedArea() {
    return selected != null ? layout.areaOf(selected).head : null;
  }

  /** @return what the canvas shows to mark the selection: a frame around the head of the selected lifeline, or around
   * the text and the arrow of the selected message, and while a message is drawn the line of the message and a frame
   * around the lifeline it would end at */
  public SelectionMarks selectionMarks() {
    if (drawing != null) {
      return SelectionMarks.drawing(drawing.frames(), drawing.line());
    }
    if (selected != null) {
      return SelectionMarks.framing(List.of(selectedArea()));
    }
    return selectedMessage != null
      ? SelectionMarks.framing(List.of(layout.areaOf(selectedMessage).frame()))
      : SelectionMarks.none();
  }

  // ---- deleting ----

  /** Deletes the selected lifeline with the messages which start or end at it, or the selected message, as one
   * operation, and selects nothing afterwards. While changes are tracked, what the change set has added is removed and
   * the rest is marked as removed, so that the deletion can be rejected. Nothing happens if nothing is selected. */
  public void deleteSelected() {
    AbstractElementModel_V001 element = selected != null ? selected : selectedMessage;
    if (element == null) {
      return;
    }
    String changeSet = host.trackedChangeSet();
    if (changeSet != null) {
      if (element.id == null) {
        element.id = ids.newIdNotIn(takenIds());
      }
      deleter.delete(model, element, changeSet);
    }
    else {
      deleter.delete(model, element);
    }
    deselect();
    publish();
  }

  // ---- moving a lifeline ----

  /** Starts to drag, from the point where the mouse was pressed: a side of a head, if the point is at most the
   * tolerance away from it, which makes that lifeline the selected one, else the selected lifeline, if there is one.
   * Nothing is dragged if the user only clicks. */
  public void startDrag(Point2D at, double tolerance) {
    LifelineEdge edge = resizeEdgeAt(at, tolerance);
    if (edge != null) {
      selected = edge.lifeline;
      selectedMessage = null;
      drag = new LifelineResize(edge.lifeline, edge.side, layout, minimumWidthOf(edge.lifeline),
        new LifelinePositionFreezer(layout, model.lifelines()));
    }
    else {
      drag = selected != null
        ? new LifelineDrag(selected, at.getX(), layout, new LifelinePositionFreezer(layout, model.lifelines()))
        : null;
    }
  }

  /** Starts to drag the selected lifeline, if there is one, from the point where the mouse was pressed. */
  public void startDrag(Point2D at) {
    startDrag(at, DEFAULT_LINE_TOLERANCE);
  }

  /** @return the side of a head which the point is at, where dragging changes its width: at most the tolerance away
   * from the left or right side, along the height of the head. The head which is drawn on top wins. Null if the point is
   * at none. */
  LifelineEdge resizeEdgeAt(Point2D point, double tolerance) {
    List<LifelineArea> areas = layout.lifelineAreas;
    for (int i = areas.size() - 1; i >= 0; i--) {
      Rectangle2D head = areas.get(i).head;
      if (point.getY() < head.getMinY() || point.getY() > head.getMaxY()) {
        continue;
      }
      double toLeft = Math.abs(point.getX() - head.getMinX());
      double toRight = Math.abs(point.getX() - head.getMaxX());
      if (Math.min(toLeft, toRight) <= tolerance) {
        return new LifelineEdge(areas.get(i).lifeline, toLeft < toRight ? ResizeSide.LEFT : ResizeSide.RIGHT);
      }
    }
    return null;
  }

  /** @return the width below which the head can't be made: what the layout makes of it with the least width */
  private double minimumWidthOf(LifelineModel_V001 lifeline) {
    Integer widthBefore = lifeline.width;
    lifeline.width = 1;
    double minimum = host.renderer().laidOut(model).areaOf(lifeline).head.getWidth();
    lifeline.width = widthBefore;
    return minimum;
  }

  /** Shows the dragged lifeline, or the message which is drawn, where the mouse is. Nothing is reported to the host
   * until the drag ends. */
  public void dragTo(Point2D at) {
    if (drawing != null) {
      drawing.to(at, layout);
    }
    else if (drag != null) {
      drag.to(at);
      layout = host.renderer().laidOut(model);
    }
  }

  /** Leaves the dragged lifeline where it is. If it has moved, that is one operation. A lifeline which would end up
   * with its head closer than 12 units to the head of another one (or over it) is put back where it was: nothing is
   * reported then, so the history doesn't get an entry. A message which is drawn and ends at a lifeline becomes the
   * pending message, see {@link #hasPendingMessage()}. */
  public void endDrag() {
    if (drawing != null) {
      endDrawing();
      return;
    }
    LifelineGesture ended = drag;
    drag = null;
    if (ended == null || !ended.hasMoved()) {
      return;
    }
    if (layout.isTooCloseToAnother(ended.lifeline())) {
      ended.cancel();
      layout = host.renderer().laidOut(model);
      return;
    }
    publish();
  }

  /** Puts the dragged lifeline back where it was before the drag, or stops the message which is drawn.
   * @return false if there was no drag which had moved something, and no message was drawn */
  public boolean cancelDrag() {
    if (drawing != null) {
      drawing = null;
      return true;
    }
    LifelineGesture cancelled = drag;
    drag = null;
    if (cancelled == null || !cancelled.hasMoved()) {
      return false;
    }
    cancelled.cancel();
    layout = host.renderer().laidOut(model);
    return true;
  }

  // ---- adding a message ----

  /** Arms the tool for the kind of message, or puts it away if it is armed already. */
  public void toggleMessageTool(MessageKind_V001 kind) {
    armedMessageKind = armedMessageKind == kind ? null : kind;
    deselect();
  }

  public boolean isMessageToolArmed() { return armedMessageKind != null; }

  /** @return the kind of message which the armed tool draws, null if no tool is armed */
  public MessageKind_V001 armedMessageKind() { return armedMessageKind; }

  public void disarmTool() { armedMessageKind = null; }

  /** Starts to draw a message at the lifeline whose head is at the point, or whose line is at most the tolerance away.
   * Nothing is drawn if there is none. Drag to the lifeline the message is to end at. */
  public void startDrawing(Point2D at, double tolerance) {
    LifelineArea hit = layout.areaAt(at, tolerance);
    drawing = hit != null && armedMessageKind != null ? new MessageDrawing(armedMessageKind, hit, at, tolerance) : null;
  }

  /** The message which is drawn and ends at a lifeline is added to the diagram, without a text and not yet reported to
   * the host: it is pending until its text is typed, see {@link #hasPendingMessage()}. */
  private void endDrawing() {
    MessageDrawing ended = drawing;
    drawing = null;
    if (ended.target() == null) {
      return;
    }
    giveIdIfMissing(ended.from());
    giveIdIfMissing(ended.target());
    pendingMessage = new MessageModel_V001(ended.kind(), ended.from().id, ended.target().id);
    pendingMessage.id = ids.newIdNotIn(takenIds());
    model.elements.add(pendingMessage);
    layout = host.renderer().laidOut(model);
  }

  /** @return true if a message has been drawn from one lifeline to another and waits for its text: the caller lets the
   * user type it, and then completes the message or cancels it */
  public boolean hasPendingMessage() { return pendingMessage != null; }

  /** @return where the pending message and the place for its text are, null if there is none */
  public MessageArea pendingMessageArea() {
    return pendingMessage != null ? layout.areaOf(pendingMessage) : null;
  }

  /** Reports the pending message with the text which the user typed, as one operation, and puts the tool away. An empty
   * text is no message: it is dropped, see {@link #cancelPendingMessage()}. Changes which are tracked mark the message
   * as added. */
  public void completeMessage(String text) {
    if (text == null || text.isBlank()) {
      cancelPendingMessage();
      return;
    }
    MessageModel_V001 completed = pendingMessage;
    pendingMessage = null;
    lifelinesGivenId.clear();
    armedMessageKind = null;
    completed.text = text;
    String changeSet = host.trackedChangeSet();
    if (changeSet != null) {
      completed.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
    }
    publish();
  }

  /** Takes the pending message out of the diagram again, with the IDs which its lifelines got for it: the user didn't
   * want it after all. Nothing was reported to the host, so the history has no entry. */
  public void cancelPendingMessage() {
    if (pendingMessage != null) {
      model.elements.remove(pendingMessage);
      lifelinesGivenId.forEach(lifeline -> lifeline.id = null);
      layout = host.renderer().laidOut(model);
    }
    pendingMessage = null;
    lifelinesGivenId.clear();
    armedMessageKind = null;
  }

  // ---- the text of a message ----

  /** @return the message whose text is at the point of the diagram, or whose arrow is at most the tolerance away, null
   * if there is none */
  public MessageArea editableMessageAt(Point2D point, double tolerance) {
    return layout.messageAreaAt(point, tolerance);
  }

  /** @return the text of the message, empty if it has none */
  public String textOf(MessageModel_V001 message) {
    return message.text != null ? message.text : "";
  }

  /** @return the pale color of the change set which tracks changes, for the background of a text field, null if changes
   * are not tracked */
  public Color trackedFieldColor() {
    String changeSet = host.trackedChangeSet();
    return changeSet != null ? Color.decode(host.renderer().paleColorOf(changeSet)) : null;
  }

  /** Gives the message the text, as one operation. The empty text removes it. While changes are tracked, the text gets
   * the mark of the change set, unless the message is added or removed. Nothing happens if the text is the same. */
  public void setMessageText(MessageModel_V001 message, String newText) {
    if (newText.equals(textOf(message))) {
      return;
    }
    String changeSet = host.trackedChangeSet();
    if (changeSet != null) {
      textChanger.setText(message, newText, changeSet);
    }
    else {
      textChanger.setText(message, newText);
    }
    publish();
  }

  private void giveIdIfMissing(LifelineModel_V001 lifeline) {
    if (lifeline.id == null) {
      lifeline.id = ids.newIdNotIn(takenIds());
      lifelinesGivenId.add(lifeline);
    }
  }

  private Set<String> takenIds() {
    Set<String> taken = new HashSet<>();
    if (model.id != null) {
      taken.add(model.id);
    }
    model.elements.forEach(element -> {
      if (element.id != null) {
        taken.add(element.id);
      }
    });
    return taken;
  }

  private void publish() {
    String newSource = serializer.serialize(model);
    layout = host.renderer().laidOut(model);
    report(newSource);
  }
}
