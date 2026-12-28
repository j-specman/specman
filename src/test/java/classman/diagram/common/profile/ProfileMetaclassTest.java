package classman.diagram.common.profile;

import classman.app.StandaloneClassmanServices;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.Metaclass_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The stereotypes of a profile which apply to an element: those whose metaclass is the one of the element or above it. */
class ProfileMetaclassTest {
  private ProfileStereotypes profile;

  @BeforeEach
  void setUp() {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(3));
    model.createStereotype("Everything");
    Stereotype_LIMO classifier = model.createStereotype("AnyClassifier");
    classifier.appliesTo.set(Metaclass_V001.CLASSIFIER);
    Stereotype_LIMO lifeline = model.createStereotype("OnlyLifeline");
    lifeline.appliesTo.set(Metaclass_V001.LIFELINE);
    profile = new ProfileStereotypes(model);
  }

  @Test
  void namesInTheOrderOfTheProfile() {
    assertEquals(List.of("Everything", "AnyClassifier"), profile.namesApplyingTo(Metaclass_V001.CLASS));
    assertEquals(List.of("Everything", "OnlyLifeline"), profile.namesApplyingTo(Metaclass_V001.LIFELINE));
    assertEquals(List.of("Everything"), profile.namesApplyingTo(Metaclass_V001.COMBINED_FRAGMENT));
    assertEquals(List.of("Everything"), profile.namesApplyingTo(Metaclass_V001.ELEMENT));
  }

  /** What the standalone application offers in the menus is the same. */
  @Test
  void standaloneServicesOfferThem() {
    StandaloneClassmanServices services = new StandaloneClassmanServices(profile);

    assertEquals(List.of("Everything", "AnyClassifier"), services.stereotypeConfigsFor(Metaclass_V001.ENUMERATION));
    assertEquals(List.of("Everything", "AnyClassifier", "OnlyLifeline"), services.stereotypeConfigs());
  }
}
