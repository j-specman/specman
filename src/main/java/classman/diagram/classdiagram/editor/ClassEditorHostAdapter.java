package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.render.DiagramRenderer;
import classman.diagram.common.editor.DelegatingEditorHost;
import classman.diagram.common.editor.EditorHost;
import classman.model.v001.shared.Metaclass_V001;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** The host of the class diagram editor: what every editor gets from the general host, plus the renderer and what
 * only the class diagram editor asks the application for. */
public final class ClassEditorHostAdapter extends DelegatingEditorHost implements ClassEditorHost {
  private final DiagramRenderer renderer;
  private final Supplier<List<String>> changeSets;
  private final Supplier<List<String>> stereotypeConfigs;
  private final Function<Metaclass_V001, List<String>> stereotypeConfigsFor;
  private final Function<String, List<String>> tagKeys;

  public ClassEditorHostAdapter(EditorHost base, DiagramRenderer renderer, Supplier<List<String>> changeSets,
      Supplier<List<String>> stereotypeConfigs, Function<Metaclass_V001, List<String>> stereotypeConfigsFor,
      Function<String, List<String>> tagKeys) {
    super(base);
    this.renderer = renderer;
    this.changeSets = changeSets;
    this.stereotypeConfigs = stereotypeConfigs;
    this.stereotypeConfigsFor = stereotypeConfigsFor;
    this.tagKeys = tagKeys;
  }

  @Override
  public DiagramRenderer renderer() {
    return renderer;
  }

  @Override
  public List<String> changeSets() {
    return changeSets.get();
  }

  @Override
  public List<String> stereotypeConfigs() {
    return stereotypeConfigs.get();
  }
@Override
  public List<String> stereotypeConfigsFor(Metaclass_V001 metaclass) {
    return stereotypeConfigsFor.apply(metaclass);
  }

@Override  public List<String> tagKeysOf(String stereotypeConfig) {    return tagKeys.apply(stereotypeConfig);  }
}
