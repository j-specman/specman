package classman.model.live;

import classman.model.v001.shared.ClassKind_V001;

/** A class, an interface or an enum of the model. */
public class Classifier_LIMO extends Node_LIMO {
  private final ClassKind_V001 kind;

  Classifier_LIMO(ClassmanModel_LIMO model, String id, ClassKind_V001 kind, String name) {
    super(model, id, name);
    this.kind = kind;
  }

  /** @return what the classifier is, which never changes */
  public ClassKind_V001 kind() {
    return kind;
  }
}
