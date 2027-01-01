package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.LinkTargets;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.VectorImage;
import classman.diagram.sketchdiagram.render.SketchDiagramRenderer;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;

/** A host with a simple history of the sources the editor reported, like the history of Specman. */
class RecordingSketchEditorHost implements SketchEditorHost {
  /** The first one is the source the editor was opened with. */
  final List<String> history = new ArrayList<>();
  private int current;
  /** The icons which the host offers, none unless a test puts some in. */
  final Map<String, VectorImage> icons = new java.util.LinkedHashMap<>();
  /** What the host knows about the configurations icons name, nothing unless a test says. */
  StereotypeResolver resolver = StereotypeResolver.NONE;
  /** Which diagrams exist, all of them unless a test says otherwise. */
  LinkTargets linkTargets = LinkTargets.ANY;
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
    return new SketchDiagramRenderer(ChangeColors.NONE, "Can't be drawn", resolver).withLinkTargets(linkTargets);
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

  /** The IDs of the diagrams which the host can open, none unless a test puts some in. */
  final Set<String> openableDiagrams = new LinkedHashSet<>();
  /** The IDs of the diagrams which the editor asked to open. */
  final List<String> openedDiagrams = new ArrayList<>();

  @Override
  public boolean canOpenDiagram(String id) {
    return openableDiagrams.contains(id);
  }

  @Override
  public void openDiagram(String id) {
    openedDiagrams.add(id);
  }

  /** The names of the configurations which the host can show where it keeps them, none unless a test puts some in. */
  final Set<String> showableConfigs = new LinkedHashSet<>();
  /** The names of the configurations which the editor asked to show. */
  final List<String> shownConfigs = new ArrayList<>();

  @Override
  public boolean canShowConfigInModel(String name) {
    return showableConfigs.contains(name);
  }

  @Override
  public void showConfigInModel(String name) {
    shownConfigs.add(name);
  }
}
