package classman.app.tree;

import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Info_LIMO;
import classman.model.live.Method_LIMO;

import java.util.stream.Collectors;

/** How an attribute or a method of a class is written in the tree: like in the box of the class, +name : Type or
 * +name(parameters) : Type. */
final class MemberText {
  private MemberText() {
  }

  static String of(AbstractMember_LIMO member) {
    StringBuilder text = new StringBuilder();
    if (member.visibility.get() != null) {
      text.append(member.visibility.get().sign);
    }
    text.append(member.name.get());
    if (member instanceof Method_LIMO method) {
      text.append(method.parameters.get().stream().map(Info_LIMO::text).collect(Collectors.joining(", ", "(", ")")));
    }
    if (member.type.get() != null) {
      text.append(" : ").append(member.type.get());
    }
    return text.toString();
  }
}
