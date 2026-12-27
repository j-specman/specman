package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.render.DiagramRenderer;
import classman.diagram.common.render.StereotypeLook;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

  @Override
  public DiagramRenderer renderer() {
    return new DiagramRenderer(changeColors, stereotypeLooks::get, "Can't be drawn");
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
  public List<String> tagKeysOf(String stereotypeConfig) {
    return tagKeys.getOrDefault(stereotypeConfig, List.of());
  }

  @Override
  public Locale locale() {
    return Locale.ENGLISH;
  }
}
