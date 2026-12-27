package classman.app;

import classman.diagram.common.profile.ProfileStereotypes;
import classman.model.live.ClassmanModel_LIMO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the stand-alone application tells the diagram editors. */
class StandaloneClassmanServicesTest {
  /** The editors are told the tag keys of the profile, by the name of the stereotype. */
  @Test
  void tagKeysAreThoseOfTheProfile() {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(3));
    model.createStereotype("Entity").tagKeys.set(List.of("OWNER"));
    StandaloneClassmanServices services = new StandaloneClassmanServices(new ProfileStereotypes(model));

    assertEquals(List.of("OWNER"), services.tagKeysOf("Entity"));
    assertTrue(services.tagKeysOf("Ghost").isEmpty());
  }
}
