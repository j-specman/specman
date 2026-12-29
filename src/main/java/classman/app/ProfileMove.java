package classman.app;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Moving stereotypes and packages of the profile into another package, or to the top level, one or several together. What
 * lies in a package which is moved goes with it, so an element whose package is moved too is not moved on its own. A
 * package doesn't go into itself or into a package inside of it, and not where another package of the same name already is.
 * An element which is in the target already stays. It is all one step for undo.
 */
final class ProfileMove {
  private final ClassmanModel_LIMO model;

  ProfileMove(ClassmanModel_LIMO model) {
    this.model = model;
  }

  /** @param target the package to move into, null for the top level
   * @return whether something can go there: no package is put into itself, and not everything is there already */
  boolean isPossible(List<AbstractElement_LIMO> elements, ProfilePackage_LIMO target) {
    List<AbstractElement_LIMO> moved = movedBy(elements, target);
    for (AbstractElement_LIMO element : topOf(elements)) {
      if (element instanceof ProfilePackage_LIMO profilePackage && isInsideOrSame(target, profilePackage)) {
        return false;
      }
    }
    return !moved.isEmpty();
  }

  /** @return what keeps a possible move from happening, null if nothing: a package of the target, or one of the packages
   * which are moved there too, has the name of a package which is moved */
  String problemOf(List<AbstractElement_LIMO> elements, ProfilePackage_LIMO target) {
    Set<String> names = new HashSet<>();
    for (ProfilePackage_LIMO sibling : model.profilePackages()) {
      if (sibling.parent.get() == target && !movedBy(elements, target).contains(sibling)) {
        names.add(sibling.name.get());
      }
    }
    for (AbstractElement_LIMO element : movedBy(elements, target)) {
      if (element instanceof ProfilePackage_LIMO moved && !names.add(moved.name.get())) {
        return AppTexts.profilePackageNameTaken(moved.name.get());
      }
    }
    return null;
  }

  /** Moves what can be moved, as one step for undo. */
  void perform(List<AbstractElement_LIMO> elements, ProfilePackage_LIMO target) {
    List<AbstractElement_LIMO> moved = movedBy(elements, target);
    model.compose(() -> {
      for (AbstractElement_LIMO element : moved) {
        setPackage(element, target);
      }
    });
  }

  /** @return the elements which the move changes: those of the top which are not in the target already */
  List<AbstractElement_LIMO> movedBy(List<AbstractElement_LIMO> elements, ProfilePackage_LIMO target) {
    List<AbstractElement_LIMO> moved = new ArrayList<>();
    for (AbstractElement_LIMO element : topOf(elements)) {
      if (packageOf(element) != target) {
        moved.add(element);
      }
    }
    return moved;
  }

  /** @return the elements without those which lie in a package of the elements too, because they go with that package */
  private static List<AbstractElement_LIMO> topOf(List<AbstractElement_LIMO> elements) {
    List<AbstractElement_LIMO> top = new ArrayList<>();
    for (AbstractElement_LIMO element : elements) {
      if (!hasPackageAmong(element, elements)) {
        top.add(element);
      }
    }
    return top;
  }

  private static boolean hasPackageAmong(AbstractElement_LIMO element, List<AbstractElement_LIMO> elements) {
    for (ProfilePackage_LIMO each = packageOf(element); each != null; each = each.parent.get()) {
      if (elements.contains(each)) {
        return true;
      }
    }
    return false;
  }

  private static ProfilePackage_LIMO packageOf(AbstractElement_LIMO element) {
    return element instanceof Stereotype_LIMO stereotype ? stereotype.profilePackage.get()
      : ((ProfilePackage_LIMO) element).parent.get();
  }

  private static void setPackage(AbstractElement_LIMO element, ProfilePackage_LIMO target) {
    if (element instanceof Stereotype_LIMO stereotype) {
      stereotype.profilePackage.set(target);
    }
    else {
      ((ProfilePackage_LIMO) element).parent.set(target);
    }
  }

  private static boolean isInsideOrSame(ProfilePackage_LIMO candidate, ProfilePackage_LIMO other) {
    for (ProfilePackage_LIMO each = candidate; each != null; each = each.parent.get()) {
      if (each == other) {
        return true;
      }
    }
    return false;
  }
}
