package classman.app;

import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What deleting a package of the profile takes along: everything inside, with one warning, in one step for undo. */
class ProfilePackageDeletionTest {
  private ClassmanModel_LIMO model;
  private ProfilePackage_LIMO icons;
  private ProfilePackage_LIMO arrows;
  private Stereotype_LIMO save;
  private Stereotype_LIMO left;
  private Stereotype_LIMO outside;
  private Classifier_LIMO kunde;
  private Diagram_LIMO sketch;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    icons = model.createProfilePackage(null, "Icons");
    arrows = model.createProfilePackage(icons, "Arrows");
    save = model.createStereotype("7b2f90c1", "Save");
    save.profilePackage.set(icons);
    left = model.createStereotype("7b2f90c2", "Left");
    left.profilePackage.set(arrows);
    outside = model.createStereotype("7b2f90c3", "Outside");
    kunde = model.createClassifier(model.root(), ClassKind_V001.CLASS, "Kunde");
    kunde.stereotypeId.set(save.id());
    sketch = model.createDiagram(model.root(), "cccccccc", SKETCH_KIND, "Context",
      "sketchdiagram {\n  icon (1c0c0c01) at(5, 6) size(24, 24) \"Left\" (7b2f90c2)\n}");
  }

  /** A package without anything inside goes without a question. */
  @Test
  void emptyPackageNeedsNoWarning() {
    ProfilePackage_LIMO empty = model.createProfilePackage(null, "Empty");

    assertNull(new ProfilePackageDeletion(model, empty).warning());
  }

  /** The warning names the packages and stereotypes inside once, and who has the stereotypes, each line with the name of
   * its stereotype in front. */
  @Test
  void warningNamesWhatIsInside() {
    DeletionWarning warning = new ProfilePackageDeletion(model, icons).warning();

    assertEquals("Delete package \"Icons\"?", warning.question());
    assertEquals(AppTexts.DELETION_ALSO, warning.lead());
    assertEquals(AppTexts.deletionHeading(AppTexts.DELETION_PROFILE_PACKAGES, 1), warning.groups().get(0).heading());
    assertEquals(List.of("Arrows"), warning.groups().get(0).shownLines());
    assertEquals(AppTexts.deletionHeading(AppTexts.DELETION_PROFILE_STEREOTYPES, 2), warning.groups().get(1).heading());
    assertEquals(List.of("Save", "Left"), warning.groups().get(1).shownLines());
    assertEquals(List.of("Save: class Kunde"), warning.groups().get(2).shownLines());
    assertEquals(List.of("Left: diagram \"Context\""), warning.groups().get(3).shownLines());
    assertEquals(4, warning.groups().size());
  }

  /** The package, the packages below, the stereotypes in them and their users are gone, what lies outside stays. */
  @Test
  void everythingInsideGoes() {
    new ProfilePackageDeletion(model, icons).perform();

    assertTrue(model.profilePackages().isEmpty());
    assertEquals(List.of(outside), model.stereotypes());
    assertNull(kunde.stereotypeId.get());
    assertFalse(sketch.source.get().contains("7b2f90c2"), sketch.source.get());
  }

  /** The inner package goes alone, and its stereotypes with it, but not what lies in the package around it. */
  @Test
  void innerPackageLeavesTheOuterOne() {
    new ProfilePackageDeletion(model, arrows).perform();

    assertEquals(List.of(icons), model.profilePackages());
    assertEquals(List.of(save, outside), model.stereotypes());
  }

  /** Undo brings everything back, in one step, in its old package and its old place. */
  @Test
  void undoBringsEverythingBack() {
    model.discardHistory();
    new ProfilePackageDeletion(model, icons).perform();

    model.undo();

    assertEquals(List.of(icons, arrows), model.profilePackages());
    assertEquals(List.of(save, left, outside), model.stereotypes());
    assertSame(icons, arrows.parent.get());
    assertSame(arrows, left.profilePackage.get());
    assertEquals(save.id(), kunde.stereotypeId.get());
    assertTrue(sketch.source.get().contains("\"Left\" (7b2f90c2)"), sketch.source.get());
    assertFalse(model.canUndo());
  }
}
