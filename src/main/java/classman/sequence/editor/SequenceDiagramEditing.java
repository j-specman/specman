package classman.sequence.editor;

import classman.editor.SelectionMarks;
import classman.render.Scene;
import classman.sequence.model.v001.LifelineModel_V001;
import classman.sequence.model.v001.SequenceDiagramModel_V001;
import classman.sequence.model.v001.io.SequenceDiagramParseException;
import classman.sequence.model.v001.io.SequenceDiagramParser_V001;
import classman.sequence.model.v001.io.SequenceDiagramSerializer_V001;
import classman.sequence.render.LifelineArea;
import classman.sequence.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** The operations of the sequence diagram editor on the diagram, without any window. Each operation writes the new
 * source and reports it to the host. The host keeps the history: undo and redo are forwarded to it, but only for the
 * sources which this editing reported itself, so they never reach back to what happened before the editor was opened. */
public class SequenceDiagramEditing {
  private static final double DEFAULT_LINE_TOLERANCE = 4;
  private final SequenceEditorHost host;
  private final SequenceDiagramSerializer_V001 serializer = new SequenceDiagramSerializer_V001();
  private SequenceDiagramModel_V001 model;
  private SequenceDiagramLayout layout;
  private String source;
  private LifelineModel_V001 selected;
  private LifelineDrag drag;
  private int undoableSteps;
  private int redoableSteps;

  /** @throws SequenceDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram refers to a lifeline which it doesn't have */
  public SequenceDiagramEditing(String source, SequenceEditorHost host) throws SequenceDiagramParseException {
    this.host = host;
    load(source);
  }

  private void load(String newSource) throws SequenceDiagramParseException {
    model = new SequenceDiagramParser_V001().parse(newSource);
    layout = host.renderer().laidOut(model);
    source = newSource;
    selected = null;
    drag = null;
  }

  public String source() { return source; }

  /** @return the name which the diagram has in its source, null if it has none. The editor doesn't change it. */
  public String diagramName() { return model.name; }

  /** @return the picture of the diagram as it is now */
  public Scene scene() { return layout.scene; }

  public boolean canUndo() { return undoableSteps > 0; }

  public boolean canRedo() { return redoableSteps > 0; }

  /** Takes back the last operation, if there is one of this editing. */
  public void undo() {
    if (canUndo()) {
      host.undo();
      undoableSteps--;
      redoableSteps++;
      reloadFromHost();
    }
  }

  /** Does again the operation which was taken back last, if nothing was done since. */
  public void redo() {
    if (canRedo()) {
      host.redo();
      redoableSteps--;
      undoableSteps++;
      reloadFromHost();
    }
  }

  private void reloadFromHost() {
    try {
      load(host.source());
    }
    catch (SequenceDiagramParseException e) {
      throw new IllegalStateException("The host holds a source which the editor wrote and can't read", e);
    }
  }

  /** Selects the lifeline whose head is at the point of the diagram, or whose line is at most the tolerance away, or
   * nothing if there is none. */
  public void selectAt(Point2D point, double tolerance) {
    LifelineArea hit = layout.areaAt(point, tolerance);
    selected = hit != null ? hit.lifeline : null;
  }

  /** Selects the lifeline at the point, or nothing if there is none. */
  public void selectAt(Point2D point) {
    selectAt(point, DEFAULT_LINE_TOLERANCE);
  }

  public void deselect() { selected = null; }

  public boolean hasSelection() { return selected != null; }

  public LifelineModel_V001 selectedLifeline() { return selected; }

  /** @return the head of the selected lifeline, null if none is selected */
  public Rectangle2D selectedArea() {
    return selected != null ? layout.areaOf(selected).head : null;
  }

  /** @return what the canvas shows to mark the selection: a frame around the head of the selected lifeline */
  public SelectionMarks selectionMarks() {
    return selected != null ? SelectionMarks.framing(List.of(selectedArea())) : SelectionMarks.none();
  }

  /** Starts to drag, from the point where the mouse was pressed: the selected lifeline, if there is one. Nothing is
   * dragged if the user only clicks. */
  public void startDrag(Point2D at) {
    drag = selected != null
      ? new LifelineDrag(selected, at.getX(), layout, new LifelinePositionFreezer(layout, model.lifelines()))
      : null;
  }

  /** Shows the dragged lifeline where the mouse is. Nothing is reported to the host until the drag ends. */
  public void dragTo(Point2D at) {
    if (drag != null) {
      drag.to(at);
      layout = host.renderer().laidOut(model);
    }
  }

  /** Leaves the dragged lifeline where it is. If it has moved, that is one operation. A lifeline which would end up
   * with its head closer than 12 units to the head of another one (or over it) is put back where it was: nothing is
   * reported then, so the history doesn't get an entry. */
  public void endDrag() {
    LifelineDrag ended = drag;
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

  /** Puts the dragged lifeline back where it was before the drag.
   * @return false if there was no drag which had moved something */
  public boolean cancelDrag() {
    LifelineDrag cancelled = drag;
    drag = null;
    if (cancelled == null || !cancelled.hasMoved()) {
      return false;
    }
    cancelled.cancel();
    layout = host.renderer().laidOut(model);
    return true;
  }

  private void publish() {
    String newSource = serializer.serialize(model);
    layout = host.renderer().laidOut(model);
    if (!newSource.equals(source)) {
      undoableSteps++;
      redoableSteps = 0;
    }
    source = newSource;
    host.sourceChanged(source);
  }
}
