package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.DelegatingEditorHost;
import classman.diagram.common.editor.EditorHost;
import classman.model.v001.shared.Metaclass_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramRenderer;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** The host of the sequence diagram editor: what every editor gets from the general host, plus the renderer and what
 * only the sequence diagram editor asks the application for. */
public final class SequenceEditorHostAdapter extends DelegatingEditorHost implements SequenceEditorHost {
  private final SequenceDiagramRenderer renderer;
  private final Supplier<List<String>> changeSets;
  private final Supplier<List<String>> stereotypeConfigs;
  private final Function<Metaclass_V001, List<String>> stereotypeConfigsFor;
  private final Function<String, List<String>> tagKeys;

  public SequenceEditorHostAdapter(EditorHost base, SequenceDiagramRenderer renderer, Supplier<List<String>> changeSets,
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
  public SequenceDiagramRenderer renderer() {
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
