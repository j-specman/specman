package classman.model.live.io;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.io.ClassmanModelParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The packages of the profile: they are written in the profile section, in each other and around the stereotypes, and a
 * file which says something which can't be built is refused with the reason. */
class ProfilePackageTest {
  private static final String MODEL_PART = "=== MODEL ===\nclass Kunde (04de91aa)\n=== DIAGRAMS ===\n";

  private static String profile(String lines) {
    return "=== PROFILE ===\n" + lines + MODEL_PART;
  }

  private static ClassmanModel_LIMO load(String lines) throws Exception {
    return LiveModelLoader.loadText(profile(lines));
  }

  private static List<String> problemsOf(String lines) {
    return assertThrows(ModelLoadException.class, () -> load(lines)).problems();
  }

  /** A stereotype lies in the package its `in` names, a package in the one its `in` names, the rest on the top level. */
  @Test
  void packagesGroupStereotypes() throws Exception {
    ClassmanModel_LIMO model = load("""
      package Icons (a1b2c3d4)
      package Arrows (e5f6a7b8) in a1b2c3d4
      stereotype Left (7b2f90c1) in e5f6a7b8
      stereotype Save (7b2f90c2) in a1b2c3d4
      stereotype Entity (7b2f90c3)
      """);

    ProfilePackage_LIMO icons = model.find("a1b2c3d4", ProfilePackage_LIMO.class);
    ProfilePackage_LIMO arrows = model.find("e5f6a7b8", ProfilePackage_LIMO.class);
    assertNull(icons.parent.get());
    assertSame(icons, arrows.parent.get());
    assertSame(arrows, model.find("7b2f90c1", Stereotype_LIMO.class).profilePackage.get());
    assertSame(icons, model.find("7b2f90c2", Stereotype_LIMO.class).profilePackage.get());
    assertNull(model.find("7b2f90c3", Stereotype_LIMO.class).profilePackage.get());
    assertEquals(3, model.stereotypes().size());
  }

  /** The file comes back as it was written, the packages before the stereotypes and a package before what lies in it. */
  @Test
  void fileComesBackAsItWas() throws Exception {
    String lines = """
      package Icons (a1b2c3d4)
      package Arrows (e5f6a7b8) in a1b2c3d4
      stereotype Left (7b2f90c1) in e5f6a7b8 for Element label "Left"
      stereotype Entity (7b2f90c3) for Element label "Entity"
      """;

    String saved = LiveModelSaver.saveText(load(lines));

    assertTrue(saved.contains("=== PROFILE ===\n" + lines + "=== MODEL ==="), saved);
  }

  /** A package may stand after the ones in it in the file. */
  @Test
  void packageMayStandAfterWhatLiesInIt() throws Exception {
    ClassmanModel_LIMO model = load("""
      package Arrows (e5f6a7b8) in a1b2c3d4
      package Icons (a1b2c3d4)
      """);

    assertSame(model.find("a1b2c3d4"), model.find("e5f6a7b8", ProfilePackage_LIMO.class).parent.get());
    assertTrue(LiveModelSaver.saveText(model).contains("package Icons (a1b2c3d4)\npackage Arrows (e5f6a7b8) in a1b2c3d4\n"));
  }

  /** A profile without packages, as the files were written before, has every stereotype on the top level. */
  @Test
  void profileWithoutPackages() throws Exception {
    ClassmanModel_LIMO model = load("stereotype Entity (7b2f90c3)\n");

    assertTrue(model.profilePackages().isEmpty());
    assertNull(model.stereotypes().get(0).profilePackage.get());
  }

  /** The IDs of the packages of the profile and of the model are one space. */
  @Test
  void idOfPackageIsTakenByModel() {
    assertEquals(List.of("The ID 04de91aa is taken more than once."), problemsOf("package Icons (04de91aa)\n"));
  }

  /** Two packages lie in each other. */
  @Test
  void packagesInEachOther() {
    List<String> problems = problemsOf("package A (a1b2c3d4) in e5f6a7b8\npackage B (e5f6a7b8) in a1b2c3d4\n");

    assertEquals(1, problems.size());
    assertTrue(problems.get(0).contains("lie in each other"), problems.get(0));
  }

  /** A package or stereotype in something which is no package of the profile, also a class of the model. */
  @Test
  void parentWhichIsNoPackageOfProfile() {
    List<String> problems = problemsOf("""
      package Icons (a1b2c3d4) in 99999999
      stereotype Entity (7b2f90c3) in 04de91aa
      """);

    assertEquals(List.of(
      "The package a1b2c3d4 lies in 99999999, which is no package of the profile.",
      "The stereotype 7b2f90c3 lies in 04de91aa, which is no package of the profile."), problems);
  }

  /** Packages need unique names only next to each other, and no stereotype name is meant by them. */
  @Test
  void namesOfPackagesAreUniqueAmongSiblings() throws Exception {
    ClassmanModel_LIMO model = load("""
      package Icons (a1b2c3d4)
      package Arrows (e5f6a7b8) in a1b2c3d4
      package Arrows (e5f6a7b9)
      stereotype Arrows (7b2f90c1)
      """);
    assertEquals(3, model.profilePackages().size());

    assertEquals(List.of("The package name Icons is taken more than once in the same package."),
      problemsOf("package Icons (a1b2c3d4)\npackage Icons (e5f6a7b8)\n"));
  }

  /** The names of the stereotypes stay unique in the whole profile, whichever package they lie in. */
  @Test
  void stereotypeNamesAreUniqueInWholeProfile() {
    assertEquals(List.of("The stereotype name Save is taken more than once."), problemsOf("""
      package Icons (a1b2c3d4)
      stereotype Save (7b2f90c1) in a1b2c3d4
      stereotype Save (7b2f90c2)
      """));
  }

  /** The parser takes the packages of the profile, which Specman reads over the same text without using them. */
  @Test
  void parserKeepsPackagesApart() throws Exception {
    var file = new ClassmanModelParser_V001().parse(profile("package Icons (a1b2c3d4)\nstereotype Save (7b2f90c1) in a1b2c3d4\n"));

    assertEquals(1, file.profilePackages.size());
    assertEquals("a1b2c3d4", file.stereotypes.get(0).parentId);
  }
}
