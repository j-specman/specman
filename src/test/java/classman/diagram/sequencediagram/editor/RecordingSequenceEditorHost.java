package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.Metaclass_V001;
import classman.diagram.common.editor.HostClass;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.LinkTargets;
import classman.diagram.sequencediagram.render.SequenceDiagramRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A host with a simple history of the sources the editor reported, like the history of Specman. */
class RecordingSequenceEditorHost implements SequenceEditorHost {
  /** The change set the editor writes the marks of, null if changes are not tracked. */
  String trackedChangeSet;
  String currentChangeSet = "yellow";
  /** The names of the change sets which the host knows. */
  List<String> changeSets = List.of();
  /** The names of the configurations which a stereotype can refer to. */
  List<String> stereotypeConfigs = List.of();
  /** The classes which the host keeps outside of the diagram. */
  List<HostClass> classes = List.of();
  /** The metaclasses which the host was asked the configurations for, in the order of the questions. */
  final List<Metaclass_V001> askedMetaclasses = new java.util.ArrayList<>();
  /** The tag keys of the configurations, by the name of the configuration. */
  final java.util.Map<String, List<String>> tagKeys = new java.util.LinkedHashMap<>();
  /** The first one is the source the editor was opened with. */
  final List<String> history = new ArrayList<>();
  private int current;
  /** Whether the host offers to show elements in its model, which a host without one doesn't. */
  boolean canShowInModel;
  /** The IDs of the elements which the editor asked to show in the model, in order. */
  final List<String> shownInModel = new ArrayList<>();
  /** The IDs of the diagrams which the host can open. */
  final java.util.Set<String> openableDiagrams = new java.util.HashSet<>();
  /** The IDs of the diagrams which the editor asked to open, in order. */
  final List<String> openedDiagrams = new ArrayList<>();

  @Override
  public boolean canOpenDiagram(String id) {
    return openableDiagrams.contains(id);
  }

  @Override
  public void openDiagram(String id) {
    openedDiagrams.add(id);
  }

  @Override
  public boolean canShowInModel() {
    return canShowInModel;
  }

  @Override
  public void showInModel(String id) {
    shownInModel.add(id);
  }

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

  /** Which diagrams exist, all of them unless a test says otherwise. */
  LinkTargets linkTargets = LinkTargets.ANY;

  @Override
  public SequenceDiagramRenderer renderer() {
    return new SequenceDiagramRenderer(ChangeColors.NONE, "Can't be drawn").withLinkTargets(linkTargets);
  }

  @Override
  public String trackedChangeSet() {
    return trackedChangeSet;
  }

  @Override
  public String currentChangeSet() {
    return currentChangeSet;
  }

  @Override
  public void trackChanges(boolean enabled) {
    trackedChangeSet = enabled ? currentChangeSet : null;
  }

  @Override
  public void chooseChangeSet(String name) {
    currentChangeSet = name;
    if (trackedChangeSet != null) {
      trackedChangeSet = name;
    }
  }

  @Override
  public List<String> changeSets() {
    return changeSets;
  }

  @Override
  public List<String> stereotypeConfigs() {
    return stereotypeConfigs;
  }
@Override
  public List<String> stereotypeConfigsFor(Metaclass_V001 metaclass) {
    askedMetaclasses.add(metaclass);
    return stereotypeConfigs;
  }

@Override  public List<String> tagKeysOf(String stereotypeConfig) {    return tagKeys.getOrDefault(stereotypeConfig, List.of());  }

  @Override
  public List<HostClass> classes() {
    return classes;
  }

  @Override
  public Locale locale() {
    return Locale.ENGLISH;
  }
}
