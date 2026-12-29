package classman.model.live;

/** A package of the profile, which groups stereotypes and other packages. It is no node of the model tree and has nothing to
 * do with the packages of the model: the profile keeps all stereotypes in one list, and the package of each is a property of
 * it. The names of the stereotypes stay unique in the whole profile, the packages only arrange them. */
public class ProfilePackage_LIMO extends AbstractElement_LIMO {
  public final ModelProperty<String> name;
  /** The package which this one lies in, null for the top level. */
  public final ModelProperty<ProfilePackage_LIMO> parent;

  ProfilePackage_LIMO(ClassmanModel_LIMO model, String id, String name, ProfilePackage_LIMO parent) {
    super(model, id);
    this.name = new ModelProperty<>(this, "name", name);
    this.parent = new ModelProperty<>(this, "parent", parent);
  }
}
