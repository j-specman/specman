package classman.diagram.kind;

import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.ChangeColors;

import java.util.List;

/** Services of an application which tells nothing: enough for kinds which are only asked what they are. */
class NoServices implements ClassmanServices {
  @Override
  public ChangeColors changeColors() {
    return null;
  }

  @Override
  public StereotypeResolver stereotypes() {
    return null;
  }

  @Override
  public List<String> changeSets() {
    return List.of();
  }

  @Override
  public List<String> stereotypeConfigs() {
    return List.of();
  }

  @Override
  public String text(String key) {
    return key;
  }
}
