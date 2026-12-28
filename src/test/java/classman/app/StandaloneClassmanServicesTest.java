package classman.app;

import classman.diagram.common.profile.ProfileStereotypes;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.v001.shared.Metaclass_V001;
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

  /** The menus offer the stereotypes of the profile which apply to the element, in the order of the profile. */
  @Test
  void stereotypeConfigsApplyToTheMetaclass() {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(3));
    model.createStereotype("Everything");
    model.createStereotype("AnyClassifier").appliesTo.set(Metaclass_V001.CLASSIFIER);
    model.createStereotype("OnlyLifeline").appliesTo.set(Metaclass_V001.LIFELINE);
    StandaloneClassmanServices services = new StandaloneClassmanServices(new ProfileStereotypes(model));

    assertEquals(List.of("Everything", "AnyClassifier"), services.stereotypeConfigsFor(Metaclass_V001.ENUMERATION));
    assertEquals(List.of("Everything", "AnyClassifier", "OnlyLifeline"), services.stereotypeConfigs());
  }
}
