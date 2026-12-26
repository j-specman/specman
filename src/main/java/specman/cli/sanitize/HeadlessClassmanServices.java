package specman.cli.sanitize;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.kind.ClassmanServices;
import classman.diagram.kind.DiagramKinds;
import specman.ChangeSet;
import specman.i18n.Messages;

import java.util.List;

/** What Classman needs from Specman when no editor exists, as in the sanitizer: the change sets are the static ones,
 * the texts come from the bundle, and a stereotype which refers to a configuration of the host is read but not
 * resolved (it is drawn as written, which is no problem of the source). */
final class HeadlessClassmanServices implements ClassmanServices {

  @Override
  public ChangeColors changeColors() {
    return ChangeColors.NONE;
  }

  @Override
  public StereotypeResolver stereotypes() {
    return StereotypeResolver.NONE;
  }

  @Override
  public List<String> changeSets() {
    return List.copyOf(ChangeSet.ALL.keySet());
  }

  @Override
  public List<String> stereotypeConfigs() {
    return List.of();
  }

  @Override
  public String text(String key) {
    return Messages.i18n(key);
  }

  /** @return the kinds for the headless services, one instance is enough */
  static DiagramKinds kinds() {
    return Holder.KINDS;
  }

  private static final class Holder {
    private static final DiagramKinds KINDS = new DiagramKinds(new HeadlessClassmanServices());
  }
}
