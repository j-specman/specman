package classman.app;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Moving stereotypes and packages of the profile into other packages. */
class ProfileMoveTest {
  private ClassmanModel_LIMO model;
  private ProfilePackage_LIMO icons;
  private ProfilePackage_LIMO arrows;
  private Stereotype_LIMO save;
  private ProfileMove move;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    icons = model.createProfilePackage(null, "Icons");
    arrows = model.createProfilePackage(icons, "Arrows");
    save = model.createStereotype("7b2f90c1", "Save");
    move = new ProfileMove(model);
  }

  private static List<AbstractElement_LIMO> of(AbstractElement_LIMO... elements) {
    return List.of(elements);
  }

  /** A stereotype goes into any package and to the top level, but not where it is. */
  @Test
  void stereotypeGoesAnywhereButWhereItIs() {
    assertTrue(move.isPossible(of(save), arrows));
    assertFalse(move.isPossible(of(save), null));
    move.perform(of(save), arrows);
    assertSame(arrows, save.profilePackage.get());
    assertFalse(move.isPossible(of(save), arrows));
    assertTrue(move.isPossible(of(save), null));
  }

  /** A package doesn't go into itself or into a package which lies in it, nor where it is, but anywhere else. */
  @Test
  void packageDoesNotGoIntoItself() {
    assertFalse(move.isPossible(of(icons), icons));
    assertFalse(move.isPossible(of(icons), arrows));
    assertFalse(move.isPossible(of(icons), null));
    assertTrue(move.isPossible(of(arrows), null));
    assertFalse(move.isPossible(of(arrows), icons));
    ProfilePackage_LIMO other = model.createProfilePackage(null, "Other");
    assertTrue(move.isPossible(of(icons), other));
    assertTrue(move.isPossible(of(arrows), other));
  }

  /** A package keeps what lies in it, and the move is one step for undo. */
  @Test
  void packageMovesWithItsContent() {
    ProfilePackage_LIMO other = model.createProfilePackage(null, "Other");
    save.profilePackage.set(arrows);
    model.discardHistory();

    move.perform(of(icons), other);

    assertSame(other, icons.parent.get());
    assertSame(icons, arrows.parent.get());
    assertSame(arrows, save.profilePackage.get());
    model.undo();
    assertNull(icons.parent.get());
    assertFalse(model.canUndo());
  }

  /** A package can't go where another package has its name, which the reason says. */
  @Test
  void samePackageNameInTargetIsAProblem() {
    ProfilePackage_LIMO other = model.createProfilePackage(null, "Other");
    model.createProfilePackage(other, "Arrows");

    assertEquals(AppTexts.profilePackageNameTaken("Arrows"), move.problemOf(of(arrows), other));
    assertNull(move.problemOf(of(arrows), null));
    assertNull(move.problemOf(of(save), other));
  }

  /** Several elements go together in one step for undo, those which are in the target already stay, and the move is
   * possible as long as one of them can go. */
  @Test
  void severalElementsMoveInOneStep() {
    Stereotype_LIMO load = model.createStereotype("7b2f90c2", "Load");
    Stereotype_LIMO stay = model.createStereotype("7b2f90c3", "Stay");
    stay.profilePackage.set(arrows);
    model.discardHistory();

    assertTrue(move.isPossible(of(save, load, stay), arrows));
    move.perform(of(save, load, stay), arrows);

    assertSame(arrows, save.profilePackage.get());
    assertSame(arrows, load.profilePackage.get());
    model.undo();
    assertNull(save.profilePackage.get());
    assertNull(load.profilePackage.get());
    assertFalse(model.canUndo());
  }

  /** What lies in a selected package goes with it and is not moved on its own. A selection which is all there already can't
   * be moved. */
  @Test
  void elementInSelectedPackageGoesWithIt() {
    ProfilePackage_LIMO other = model.createProfilePackage(null, "Other");
    save.profilePackage.set(icons);

    assertEquals(List.of(icons), move.movedBy(of(icons, arrows, save), other));
    assertFalse(move.isPossible(of(save, arrows), icons));
    assertTrue(move.isPossible(of(save, arrows), other));
  }

  /** Packages of the same name which go to the same place clash with each other. */
  @Test
  void packagesMovedTogetherNeedDifferentNames() {
    ProfilePackage_LIMO other = model.createProfilePackage(null, "Other");
    ProfilePackage_LIMO second = model.createProfilePackage(other, "Arrows");
    ProfilePackage_LIMO third = model.createProfilePackage(null, "Target");

    assertEquals(AppTexts.profilePackageNameTaken("Arrows"), move.problemOf(of(arrows, second), third));
    assertNull(move.problemOf(of(arrows), third));
  }
}
