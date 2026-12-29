package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.VectorImage;
import classman.diagram.sketchdiagram.render.SketchDiagramRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Locale;

/** A host with a simple history of the sources the editor reported, like the history of Specman. */
class RecordingSketchEditorHost implements SketchEditorHost {
  /** The first one is the source the editor was opened with. */
  final List<String> history = new ArrayList<>();
  private int current;
  /** The icons which the host offers, none unless a test puts some in. */
  final Map<String, VectorImage> icons = new java.util.LinkedHashMap<>();
  /** What the host knows about the configurations icons name, nothing unless a test says. */
  StereotypeResolver resolver = StereotypeResolver.NONE;
  /** The change set whose marks the editor writes, null if the host does not track changes. */
  String trackedChangeSet;

  RecordingSketchEditorHost(String openedWith) {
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
  public SketchDiagramRenderer renderer() {
    return new SketchDiagramRenderer(ChangeColors.NONE, "Can't be drawn", resolver);
  }

  @Override
  public Map<String, VectorImage> icons() {
    return icons;
  }

  @Override
  public List<String> changeSets() {
    return List.of();
  }

  @Override
  public String trackedChangeSet() {
    return trackedChangeSet;
  }

  @Override
  public String currentChangeSet() {
    return "yellow";
  }

  @Override
  public void trackChanges(boolean enabled) {
    trackedChangeSet = enabled ? currentChangeSet() : null;
  }

  @Override
  public void chooseChangeSet(String name) {
  }

  @Override
  public Locale locale() {
    return Locale.ENGLISH;
  }
}
