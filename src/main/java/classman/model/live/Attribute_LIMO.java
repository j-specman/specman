package classman.model.live;

import classman.model.v001.shared.Visibility_V001;

/** An attribute of a class, or a value of an enum. */
public class Attribute_LIMO extends AbstractMember_LIMO {
  Attribute_LIMO(ClassmanModel_LIMO model, String id, Visibility_V001 visibility, String name, String type) {
    super(model, id, visibility, name, type);
  }
}
