package specman.editarea.image.classman;

import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.PaletteChangeColors;
import classman.diagram.kind.ClassmanServices;
import specman.ChangeSet;
import specman.metatag.generic.config.MetaTagConfig;

import java.util.List;

import static specman.Specman.editor;
import static specman.i18n.Messages.i18n;

/** What Specman tells Classman: its change sets with their colors, its meta tag configurations, and its language. The
 * stereotypes are the meta tag configurations unless the diagram has a profile of its own, like one out of a model file. */
final class SpecmanClassmanServices implements ClassmanServices {
  private final ChangeColors changeColors = new PaletteChangeColors();
  private final StereotypeResolver stereotypes;

  SpecmanClassmanServices() {
    this(new ClassmanStereotypes());
  }

  SpecmanClassmanServices(StereotypeResolver stereotypes) {
    this.stereotypes = stereotypes;
  }

  @Override
  public ChangeColors changeColors() {
    return changeColors;
  }

  @Override
  public StereotypeResolver stereotypes() {
    return stereotypes;
  }

  @Override
  public List<String> changeSets() {
    return List.copyOf(ChangeSet.ALL.keySet());
  }

  @Override
  public List<String> stereotypeConfigs() {
    return editor().metaTagConfigs().stream().map(MetaTagConfig::getName).toList();
  }

  @Override
  public String text(String key) {
    return i18n(key);
  }
}
