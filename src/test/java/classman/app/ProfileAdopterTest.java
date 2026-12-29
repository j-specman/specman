package classman.app;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** What pasted packages and stereotypes keep and what they get new. */
class ProfileAdopterTest {
  private final ClassmanModel_LIMO source = new ClassmanModel_LIMO("Source", new Random(1));
  private final ClassmanModel_LIMO target = new ClassmanModel_LIMO("Target", new Random(2));
  private final ProfilePackage_LIMO icons = source.createProfilePackage(null, "aaaa0001", "Icons");
  private final ProfilePackage_LIMO arrows = source.createProfilePackage(icons, "aaaa0002", "Arrows");
  private final Stereotype_LIMO save = source.createStereotype("7b2f90c1", "Save");

  ProfileAdopterTest() {
    save.profilePackage.set(arrows);
  }

  /** A model which has none of the IDs and names gets the packages and stereotypes as they are, with the same structure. */
  @Test
  void everythingStaysInAnotherModel() {
    List<AbstractElement_LIMO> adopted = paste(target, List.of(icons), null);

    ProfilePackage_LIMO adoptedIcons = target.profilePackages().get(0);
    ProfilePackage_LIMO adoptedArrows = target.profilePackages().get(1);
    assertEquals(List.of(adoptedIcons), adopted);
    assertEquals("aaaa0001", adoptedIcons.id());
    assertEquals("Arrows", adoptedArrows.name.get());
    assertSame(adoptedIcons, adoptedArrows.parent.get());
    assertEquals("7b2f90c1", target.stereotypes().get(0).id());
    assertSame(adoptedArrows, target.stereotypes().get(0).profilePackage.get());
  }

  /** In the same model the copy gets new IDs and a counted name at the top, and what lies in it is a copy too. */
  @Test
  void copyInTheSameModelIsCounted() {
    List<AbstractElement_LIMO> adopted = paste(source, List.of(icons), null);

    ProfilePackage_LIMO copyOfIcons = source.profilePackages().get(2);
    ProfilePackage_LIMO copyOfArrows = source.profilePackages().get(3);
    assertEquals(List.of(copyOfIcons), adopted);
    assertEquals("Icons_1", copyOfIcons.name.get());
    assertNotEquals("aaaa0001", copyOfIcons.id());
    assertEquals("Arrows", copyOfArrows.name.get());
    assertSame(copyOfIcons, copyOfArrows.parent.get());
    Stereotype_LIMO copyOfSave = source.stereotypes().get(1);
    assertEquals("Save_1", copyOfSave.name.get());
    assertSame(copyOfArrows, copyOfSave.profilePackage.get());
  }

  /** A package which is pasted into a package of the target lies in it, and counts when a package next to it has the name. */
  @Test
  void packageGoesIntoTheTargetPackage() {
    ProfilePackage_LIMO shelf = target.createProfilePackage(null, "bbbb0001", "Shelf");
    target.createProfilePackage(shelf, "bbbb0002", "Icons");

    paste(target, List.of(icons), shelf);

    ProfilePackage_LIMO adoptedIcons = target.profilePackages().get(2);
    assertEquals("Icons_1", adoptedIcons.name.get());
    assertSame(shelf, adoptedIcons.parent.get());
  }

  /** Copies the elements out of the source model and pastes them into the model, in the package or at the top for null. */
  private List<AbstractElement_LIMO> paste(ClassmanModel_LIMO into, List<AbstractElement_LIMO> selected,
                                           ProfilePackage_LIMO where) {
    String text = ProfileSnippet.write(source, selected);
    return new ProfileAdopter(into, ProfileSnippet.read(text), where).adopt();
  }
}
