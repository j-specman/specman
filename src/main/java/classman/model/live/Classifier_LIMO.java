package classman.model.live;

import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;

import java.util.ArrayList;
import java.util.List;

/** A class, an interface or an enum of the model. */
public class Classifier_LIMO extends AbstractNode_LIMO {
  private final ClassKind_V001 kind;
  private final ElementList<AbstractMember_LIMO> members;
  /** What the class looks like in all diagrams which don't say otherwise. The style is not changed, a new one is set instead. */
  public final ModelProperty<ElementStyleModel_V001> style;
  /** The ID of the stereotype of the profile which the class has, null if it has none. */
  public final ModelProperty<String> stereotypeId;
  /** Null if no change set changed the stereotype. */
  public final ModelProperty<TextChangeModel_V001> stereotypeTextChange;
  /** Null if no change set added or removed the stereotype of the class. */
  public final ModelProperty<ChangeModel_V001> stereotypeMark;
  /** The tagged values. The list is not changed, a new one is set instead. */
  public final ModelProperty<List<TaggedValue_LIMO>> taggedValues;

  Classifier_LIMO(ClassmanModel_LIMO model, String id, ClassKind_V001 kind, String name) {
    super(model, id, name);
    this.kind = kind;
    this.members = new ElementList<>(model, this);
    this.style = new ModelProperty<>(this, "style", new ElementStyleModel_V001());
    this.stereotypeId = new ModelProperty<>(this, "stereotypeId", null);
    this.stereotypeTextChange = new ModelProperty<>(this, "stereotypeTextChange", null);
    this.stereotypeMark = new ModelProperty<>(this, "stereotypeMark", null);
    this.taggedValues = new ModelProperty<>(this, "taggedValues", List.of());
  }

  /** @return what the classifier is, which never changes */
  public ClassKind_V001 kind() {
    return kind;
  }

  /** @return the attributes and the methods in their order */
  public List<AbstractMember_LIMO> members() {
    return members.items();
  }

  public List<Attribute_LIMO> attributes() {
    List<Attribute_LIMO> attributes = new ArrayList<>();
    for (AbstractMember_LIMO member : members.items()) {
      if (member instanceof Attribute_LIMO attribute) {
        attributes.add(attribute);
      }
    }
    return attributes;
  }

  public List<Method_LIMO> methods() {
    List<Method_LIMO> methods = new ArrayList<>();
    for (AbstractMember_LIMO member : members.items()) {
      if (member instanceof Method_LIMO method) {
        methods.add(method);
      }
    }
    return methods;
  }

  ElementList<AbstractMember_LIMO> memberList() {
    return members;
  }

  @Override
  List<AbstractElement_LIMO> selfAndDescendants() {
    List<AbstractElement_LIMO> elements = new ArrayList<>();
    elements.add(this);
    elements.addAll(members.items());
    return elements;
  }
}
