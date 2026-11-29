package classman.sequencediagram.editor;

import classman.classdiagram.render.ChangeColors;
import classman.sequencediagram.render.SequenceDiagramRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A host with a simple history of the sources the editor reported, like the history of Specman. */
class RecordingSequenceEditorHost implements SequenceEditorHost {
  /** The change set the editor writes the marks of, null if changes are not tracked. */
  String trackedChangeSet;
  /** The first one is the source the editor was opened with. */
  final List<String> history = new ArrayList<>();
  private int current;

  RecordingSequenceEditorHost(String openedWith) {
    history.add(openedWith);
  }

  /** @return how many sources the editor has reported and which are still in the history */
  int reportedCount() {
    return current;
  }

  @Override
  public void sourceChanged(String source) {
    while (history.size() > current + 1) {
      history.remove(history.size() - 1);
    }
    history.add(source);
    current++;
  }

  @Override
  public String source() {
    return history.get(current);
  }

  @Override
  public void undo() {
    current--;
  }

  @Override
  public void redo() {
    current++;
  }

  @Override
  public SequenceDiagramRenderer renderer() {
    return new SequenceDiagramRenderer(ChangeColors.NONE, "Can't be drawn");
  }

  @Override
  public String trackedChangeSet() {
    return trackedChangeSet;
  }

  @Override
  public Locale locale() {
    return Locale.ENGLISH;
  }
}
