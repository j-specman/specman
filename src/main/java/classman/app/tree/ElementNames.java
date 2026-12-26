package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AbstractNode_LIMO;

/** The name by which an element is told in a text: the name of a class, package or diagram, or Class.member for an
 * attribute or method. */
public final class ElementNames {
  private ElementNames() {
  }

  /** @return the name, ? for an element which has none or which isn't there */
  public static String of(AbstractElement_LIMO element) {
    if (element instanceof AbstractNode_LIMO node) {
      return node.name.get();
    }
    if (element instanceof AbstractMember_LIMO member) {
      return member.classifier().name.get() + "." + member.name.get();
    }
    return "?";
  }
}
