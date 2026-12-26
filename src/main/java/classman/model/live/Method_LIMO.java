package classman.model.live;

import classman.model.v001.shared.Visibility_V001;

import java.util.List;

/** A method of a class or an interface. */
public class Method_LIMO extends AbstractMember_LIMO {
  /** The parameters, each as written. The list is not changed, a new one is set instead. */
  public final ModelProperty<List<Info_LIMO>> parameters;

  Method_LIMO(ClassmanModel_LIMO model, String id, Visibility_V001 visibility, String name, String returnType) {
    super(model, id, visibility, name, returnType);
    this.parameters = new ModelProperty<>(this, "parameters", List.of());
  }
}
