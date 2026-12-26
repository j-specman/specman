package classman.model.live;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Everything which goes when a node of the model tree is deleted: the node and what lies below it, the attributes and
 * methods of the classes among them, the relations which end at any of these, and the association class links of the
 * classes and of the relations which go.
 */
public class DeletionScope {
  private final AbstractNode_LIMO node;
  private final List<AbstractNode_LIMO> nodes = new ArrayList<>();
  private final Set<String> elementIds = new HashSet<>();
  private final List<Relation_LIMO> relations = new ArrayList<>();
  private final List<AssocLink_LIMO> assocLinks = new ArrayList<>();

  DeletionScope(ClassmanModel_LIMO model, AbstractNode_LIMO node) {
    this.node = node;
    for (AbstractElement_LIMO each : node.selfAndDescendants()) {
      elementIds.add(each.id());
      if (each instanceof AbstractNode_LIMO descendant) {
        nodes.add(descendant);
      }
    }
    Set<String> relationIds = new HashSet<>();
    for (Relation_LIMO relation : model.relations()) {
      if (elementIds.contains(relation.fromId.get()) || elementIds.contains(relation.toId.get())) {
        relations.add(relation);
        relationIds.add(relation.id());
      }
    }
    for (AssocLink_LIMO link : model.assocLinks()) {
      if (elementIds.contains(link.classId()) || relationIds.contains(link.relationId())) {
        assocLinks.add(link);
      }
    }
  }

  /** @return the node which is deleted */
  public AbstractNode_LIMO node() {
    return node;
  }

  /** @return the node and the nodes below it, the node first, in the order of the tree */
  public List<AbstractNode_LIMO> nodes() {
    return List.copyOf(nodes);
  }

  /** @return the IDs of the nodes and of the attributes and methods of the classes among them */
  public Set<String> elementIds() {
    return Set.copyOf(elementIds);
  }

  /** @return the relations which end at something which goes */
  public List<Relation_LIMO> relations() {
    return List.copyOf(relations);
  }

  public List<AssocLink_LIMO> assocLinks() {
    return List.copyOf(assocLinks);
  }

  /** @return whether anything but the node itself goes: what lies below it, relations or links */
  public boolean hasMoreThanNode() {
    return nodes.size() > 1 || !relations.isEmpty() || !assocLinks.isEmpty();
  }
}
