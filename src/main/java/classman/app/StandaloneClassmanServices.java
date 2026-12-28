package classman.app;

import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.kind.ClassmanServices;
import classman.model.v001.shared.Metaclass_V001;

import java.util.List;

/** What the diagram kinds need from the stand-alone application. There are no change set colors yet, the stereotype
 * configurations are those of the profile, and the texts are the English ones of {@link AppTexts}. */
public final class StandaloneClassmanServices implements ClassmanServices {
  private final ProfileStereotypes profile;

  public StandaloneClassmanServices(ProfileStereotypes profile) {
    this.profile = profile;
  }

  @Override
  public ChangeColors changeColors() {
    return ChangeColors.NONE;
  }

  @Override
  public StereotypeResolver stereotypes() {
    return profile;
  }

  @Override
  public List<String> changeSets() {
    return List.of();
  }

  @Override
  public List<String> stereotypeConfigs() {
    return profile.names();
  }
@Override
  public List<String> stereotypeConfigsFor(Metaclass_V001 metaclass) {
    return profile.namesApplyingTo(metaclass);
  }

@Override  public List<String> tagKeysOf(String stereotypeConfig) {    return profile.tagKeysOf(stereotypeConfig);  }

  @Override
  public String text(String key) {
    return switch (key) {
      case EMPTY_DIAGRAM_KEY -> AppTexts.DIAGRAM_EMPTY;
      case CLASS_RENDER_ERROR_KEY -> AppTexts.CLASS_DIAGRAM_ERROR;
      case SEQUENCE_RENDER_ERROR_KEY -> AppTexts.SEQUENCE_DIAGRAM_ERROR;
      case SKETCH_RENDER_ERROR_KEY -> AppTexts.SKETCH_DIAGRAM_ERROR;
      default -> key;
    };
  }
}
