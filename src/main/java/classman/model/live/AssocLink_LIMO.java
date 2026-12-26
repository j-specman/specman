package classman.model.live;

/**
 * Makes a class the association class of a relation: the class stays an ordinary class. A relation has at most one, and a
 * class belongs to at most one relation.
 */
public class AssocLink_LIMO extends AbstractElement_LIMO {
  private final String classId;
  private final String relationId;

  AssocLink_LIMO(ClassmanModel_LIMO model, String id, String classId, String relationId) {
    super(model, id);
    this.classId = classId;
    this.relationId = relationId;
  }

  /** @return the ID of the class which is the association class, which never changes */
  public String classId() {
    return classId;
  }

  /** @return the ID of the association, aggregation or composition, which never changes */
  public String relationId() {
    return relationId;
  }
}
