package classman.model.live;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Everything which goes when elements of the model are deleted: nodes of the model tree, relations or association class
 * links, the targets of the deletion. With a node goes what lies below it and the attributes and methods of the classes
 * among them. With these go the relations which end at any of them, and the association class links of the classes and
 * relations which go.
 */
public class DeletionScope {
  private final List<AbstractElement_LIMO> targets;
  private final List<AbstractNode_LIMO> rootNodes = new ArrayList<>();
  private final List<AbstractNode_LIMO> nodes = new ArrayList<>();
  private final Set<String> elementIds = new HashSet<>();
  private final Set<Relation_LIMO> relations = new LinkedHashSet<>();
  private final Set<AssocLink_LIMO> assocLinks = new LinkedHashSet<>();

  DeletionScope(ClassmanModel_LIMO model, List<? extends AbstractElement_LIMO> targets) {
    this.targets = List.copyOf(targets);
    for (AbstractElement_LIMO target : targets) {
      collect(target);
    }
    Set<String> relationIds = new HashSet<>();
    for (Relation_LIMO relation : model.relations()) {
      if (relations.contains(relation) || elementIds.contains(relation.fromId.get())
        || elementIds.contains(relation.toId.get())) {
        relations.add(relation);
      }
      if (relations.contains(relation)) {
        relationIds.add(relation.id());
      }
    }
    for (AssocLink_LIMO link : model.assocLinks()) {
      if (assocLinks.contains(link) || elementIds.contains(link.classId()) || relationIds.contains(link.relationId())) {
        assocLinks.add(link);
      }
    }
  }

  private void collect(AbstractElement_LIMO target) {
    if (target instanceof AbstractNode_LIMO node) {
      rootNodes.add(node);
      for (AbstractElement_LIMO each : node.selfAndDescendants()) {
        elementIds.add(each.id());
        if (each instanceof AbstractNode_LIMO descendant) {
          nodes.add(descendant);
        }
      }
    }
    else if (target instanceof Relation_LIMO relation) {
      relations.add(relation);
    }
    else if (target instanceof AssocLink_LIMO link) {
      assocLinks.add(link);
    }
    else {
      throw new IllegalArgumentException("Only nodes, relations and association class links can be deleted.");
    }
  }

  /** @return the elements which the deletion was asked for */
  public List<AbstractElement_LIMO> targets() {
    return targets;
  }

  /** @return the nodes which the deletion was asked for */
  public List<AbstractNode_LIMO> rootNodes() {
    return List.copyOf(rootNodes);
  }

  /** @return the nodes which go: the root nodes and the nodes below them, each root node followed by those below it */
  public List<AbstractNode_LIMO> nodes() {
    return List.copyOf(nodes);
  }

  /** @return the IDs of the nodes which go and of the attributes and methods of the classes among them */
  public Set<String> elementIds() {
    return Set.copyOf(elementIds);
  }

  /** @return the relations which go: those asked for, and those which end at something which goes */
  public List<Relation_LIMO> relations() {
    return List.copyOf(relations);
  }

  /** @return the association class links which go: those asked for and those of a class or relation which goes */
  public List<AssocLink_LIMO> assocLinks() {
    return List.copyOf(assocLinks);
  }
}
