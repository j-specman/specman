package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** What a pasted stereotype keeps and what it gets new. */
class StereotypeAdopterTest {
  private final ClassmanModel_LIMO source = new ClassmanModel_LIMO("Source", new Random(1));
  private final ClassmanModel_LIMO target = new ClassmanModel_LIMO("Target", new Random(2));
  private final Stereotype_LIMO save = source.createStereotype("7b2f90c1", "Save");

  /** A model which has neither the ID nor the name gets the stereotype as it is. */
  @Test
  void idAndNameStayInAnotherModel() {
    Stereotype_LIMO adopted = adoptInto(target);

    assertEquals("7b2f90c1", adopted.id());
    assertEquals("Save", adopted.name.get());
  }

  /** The model which has the stereotype gets a counted copy with a new ID. */
  @Test
  void idAndNameChangeInTheSameModel() {
    Stereotype_LIMO adopted = adoptInto(source);

    assertNotEquals("7b2f90c1", adopted.id());
    assertEquals("Save_1", adopted.name.get());
  }

  /** The ID and the name are decided on their own: a taken name alone only counts the name, a taken ID alone only the ID. */
  @Test
  void nameAndIdAreDecidedSeparately() {
    target.createStereotype("aaaaaaaa", "Save");
    Stereotype_LIMO sameName = adoptInto(target);
    assertEquals("7b2f90c1", sameName.id());
    assertEquals("Save_1", sameName.name.get());

    ClassmanModel_LIMO other = new ClassmanModel_LIMO("Other", new Random(3));
    other.createStereotype("7b2f90c1", "Store");
    Stereotype_LIMO sameId = adoptInto(other);
    assertNotEquals("7b2f90c1", sameId.id());
    assertEquals("Save", sameId.name.get());
  }

  private Stereotype_LIMO adoptInto(ClassmanModel_LIMO model) {
    String text = StereotypeSnippet.write(List.of(save));
    return new StereotypeAdopter(model).adopt(StereotypeSnippet.read(text), null).get(0);
  }
}
