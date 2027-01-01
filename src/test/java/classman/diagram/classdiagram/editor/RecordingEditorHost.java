package classman.diagram.classdiagram.editor;

import classman.model.v001.shared.Metaclass_V001;
import classman.diagram.classdiagram.render.DiagramRenderer;
import classman.diagram.common.render.LinkTargets;
import classman.diagram.common.render.StereotypeLook;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** A host which remembers the sources the editor reported. It has no history: undo and redo are tested with
 * Specman's own, see ClassmanEditorSessionTest. */
class RecordingEditorHost implements ClassEditorHost {
  final List<String> reportedSources = new ArrayList<>();
  String trackedChangeSet;
  String currentChangeSet = "yellow";
  final FixedChangeColors changeColors = new FixedChangeColors();
  /** The configurations of the host which stereotypes can refer to, by name. */
  final Map<String, StereotypeLook> stereotypeLooks = new LinkedHashMap<>();
  /** The tag keys of the configurations, by the name of the configuration. */
  final Map<String, List<String>> tagKeys = new LinkedHashMap<>();
  /** The metaclass which a configuration applies to, by its name. A configuration which is not in it applies to Element. */
  final Map<String, Metaclass_V001> appliesTo = new LinkedHashMap<>();

  /** Whether the host offers to show elements in its model, which a host without one doesn't. */
  boolean canShowInModel;
  /** The IDs of the elements which the editor asked to show in the model, in order. */
  final List<String> shownInModel = new ArrayList<>();
  /** The IDs of the diagrams which the host can open. */
  final Set<String> openableDiagrams = new HashSet<>();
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

  @Override
  public void sourceChanged(String source) {
    reportedSources.add(source);
  }

  @Override
  public String source() {
    return reportedSources.get(reportedSources.size() - 1);
  }

  @Override
  public void undo() {
    throw new UnsupportedOperationException();
  }

  @Override
  public void redo() {
    throw new UnsupportedOperationException();
  }

  /** Which diagrams exist, all of them unless a test says otherwise. */
  LinkTargets linkTargets = LinkTargets.ANY;

  @Override
  public DiagramRenderer renderer() {
    return new DiagramRenderer(changeColors, stereotypeLooks::get, "Can't be drawn").withLinkTargets(linkTargets);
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
    return List.copyOf(changeColors.strongColors.keySet());
  }

  @Override
  public List<String> stereotypeConfigs() {
    return List.copyOf(stereotypeLooks.keySet());
  }

  @Override
  public List<String> stereotypeConfigsFor(Metaclass_V001 metaclass) {
    return stereotypeLooks.keySet().stream()
      .filter(name -> appliesTo.getOrDefault(name, Metaclass_V001.ELEMENT).covers(metaclass)).toList();
  }

  @Override
  public List<String> tagKeysOf(String stereotypeConfig) {
    return tagKeys.getOrDefault(stereotypeConfig, List.of());
  }

  @Override
  public Locale locale() {
    return Locale.ENGLISH;
  }
}
