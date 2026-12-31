package classman.app;

import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Attribute_LIMO;

import javax.swing.tree.DefaultMutableTreeNode;
import java.util.ArrayList;
import java.util.List;

/** Where a member stands among the members of its own kind in its class: the attributes (or values of an enum) and the
 * methods are two lists of their own, though the class keeps them in one list. The user moves a member within its kind
 * only, so a place means the position in that list, counted from 0. */
final class MemberPlaces {
  private MemberPlaces() {
  }

  /** @return the place of the member among the members of its kind */
  static int placeOf(AbstractMember_LIMO member) {
    return ofKind(member.classifier().members(), member).indexOf(member);
  }

  /** @return how many members of the kind of the member the class has, the member itself included */
  static int countOfKind(AbstractMember_LIMO member) {
    return ofKind(member.classifier().members(), member).size();
  }

  /** @return the index among all members of the class where the member goes to stand at the place among its kind. The
   * index is that of the list after the member has been taken out of its old place, as the model wants it. */
  static int modelIndexOf(AbstractMember_LIMO member, int place) {
    List<AbstractMember_LIMO> without = new ArrayList<>(member.classifier().members());
    without.remove(member);
    List<AbstractMember_LIMO> sameKind = ofKind(without, member);
    if (place < sameKind.size()) {
      return without.indexOf(sameKind.get(place));
    }
    return sameKind.isEmpty() ? without.size() : without.indexOf(sameKind.get(sameKind.size() - 1)) + 1;
  }

  /** @param classNode the tree node of the class of the member, whose children are in blocks of one kind each
   * @param childIndex the place between its children where the member is dropped, counted as the tree does, which is
   * before the child which has that index
   * @return the place among its kind which the drop means, -1 if the drop is not within the block of the kind of the
   * member */
  static int placeOfDrop(DefaultMutableTreeNode classNode, AbstractMember_LIMO member, int childIndex) {
    int first = -1;
    int last = -1;
    int own = -1;
    for (int index = 0; index < classNode.getChildCount(); index++) {
      Object child = ((DefaultMutableTreeNode) classNode.getChildAt(index)).getUserObject();
      if (isOfKindOf(child, member)) {
        first = first < 0 ? index : first;
        last = index;
        own = child == member ? index : own;
      }
    }
    if (own < 0 || childIndex < first || childIndex > last + 1) {
      return -1;
    }
    int place = childIndex - first;
    return own < childIndex ? place - 1 : place;
  }

  private static List<AbstractMember_LIMO> ofKind(List<AbstractMember_LIMO> members, AbstractMember_LIMO like) {
    List<AbstractMember_LIMO> sameKind = new ArrayList<>();
    for (AbstractMember_LIMO member : members) {
      if (isOfKindOf(member, like)) {
        sameKind.add(member);
      }
    }
    return sameKind;
  }

  private static boolean isOfKindOf(Object candidate, AbstractMember_LIMO like) {
    return candidate instanceof AbstractMember_LIMO && (candidate instanceof Attribute_LIMO) == (like instanceof Attribute_LIMO);
  }
}
