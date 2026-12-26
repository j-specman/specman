package classman.model.live;

import classman.model.v001.shared.TextChangeModel_V001;
import classman.model.v001.shared.Visibility_V001;

import java.util.List;

/** An attribute or a method of a class: the lines of the compartments of its box. */
public abstract class AbstractMember_LIMO extends AbstractElement_LIMO {
  /** Null if the member has no visibility sign. */
  public final ModelProperty<Visibility_V001> visibility;
  /** Null if no change set changed the visibility. */
  public final ModelProperty<TextChangeModel_V001> visibilityChange;
  public final ModelProperty<String> name;
  /** Null if no change set changed the name. */
  public final ModelProperty<TextChangeModel_V001> nameChange;
  /** The type of an attribute, the return type of a method, null if it has none. */
  public final ModelProperty<String> type;
  /** Null if no change set changed the type. */
  public final ModelProperty<TextChangeModel_V001> typeChange;
  /** The items in the brackets, each as written. The list is not changed, a new one is set instead. */
  public final ModelProperty<List<Info_LIMO>> infos;

  AbstractMember_LIMO(ClassmanModel_LIMO model, String id, Visibility_V001 visibility, String name, String type) {
    super(model, id);
    this.visibility = new ModelProperty<>(this, "visibility", visibility);
    this.visibilityChange = new ModelProperty<>(this, "visibilityChange", null);
    this.name = new ModelProperty<>(this, "name", name);
    this.nameChange = new ModelProperty<>(this, "nameChange", null);
    this.type = new ModelProperty<>(this, "type", type);
    this.typeChange = new ModelProperty<>(this, "typeChange", null);
    this.infos = new ModelProperty<>(this, "infos", List.of());
  }

  /** @return the class which the member belongs to, null for a member which is not in the model */
  public Classifier_LIMO classifier() {
    return (Classifier_LIMO) container();
  }
}
