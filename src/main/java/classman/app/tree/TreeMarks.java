package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AssocLink_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.event.ModelChange;
import classman.model.live.event.ModelListener;

import javax.swing.tree.DefaultMutableTreeNode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Tells the model tree what to show of the change marks: the mark of an element itself, and for a node which hides
 * something, the change set of a mark which lies in the hidden part, so that no change goes unseen in a collapsed
 * package or class, or in the content of a diagram. What is found is remembered until the model changes, so that painting
 * the tree doesn't search it again and again.
 */
public class TreeMarks implements ModelListener {
  private final ClassmanModel_LIMO model;
  private final Function<Diagram_LIMO, List<String>> diagramContent;
  private final Supplier<String> activeChangeSet;
  private final Runnable repaint;
  private final Map<DefaultMutableTreeNode, Set<String>> setsBelow = new IdentityHashMap<>();
  /** The change sets of the marks of the classes, with their members, and of the relations, by ID; null if the model has
   * changed since they were collected. */
  private Map<String, Set<String>> markedElements;

  /**
   * @param diagramContent tells the change sets which have marks in the source of a diagram
   * @param activeChangeSet gives the change set of the document, whose color a hint takes if several have marks
   * @param repaint is run when the model changes, because a hint can change in a row which didn't
   */
  public TreeMarks(ClassmanModel_LIMO model, Function<Diagram_LIMO, List<String>> diagramContent,
                   Supplier<String> activeChangeSet, Runnable repaint) {
    this.model = model;
    this.diagramContent = diagramContent;
    this.activeChangeSet = activeChangeSet;
    this.repaint = repaint;
    model.addListener(this);
  }

  /** Stops listening to the model, for a tree which isn't shown any more. */
  public void dispose() {
    model.removeListener(this);
  }

  @Override
  public void modelChanged(List<ModelChange> changes) {
    setsBelow.clear();
    markedElements = null;
    repaint.run();
  }

  /** @return the mark of the element which the tree node carries, null if it has none or carries no element */
  TreeMark markOf(DefaultMutableTreeNode treeNode) {
    return treeNode.getUserObject() instanceof AbstractElement_LIMO element ? ElementMarks.of(element) : null;
  }

  /** @return true if something below the node carries a mark, whether or not the node is collapsed. A diagram has nothing
   * below it, its content is not part of the tree. */
  boolean hasMarksBelow(DefaultMutableTreeNode treeNode) {
    return !setsBelow(treeNode).isEmpty();
  }

  /** @return the change set of a mark which the node hides, null if it hides none. A diagram hides its content. Another
   * node hides what lies below it as long as it is collapsed. */
  String hintOf(DefaultMutableTreeNode treeNode, boolean isExpanded) {
    Set<String> hidden = treeNode.getUserObject() instanceof Diagram_LIMO diagram
      ? contentOf(diagram)
      : isExpanded ? Collections.emptySet() : setsBelow(treeNode);
    return choose(hidden);
  }

  /** @return the change sets of the marks which the diagram has in its source, and of the marks of the elements of the
   * model which it shows. A diagram shows an element if its source says the ID of it, which is only a quick look at the
   * text: the ID of an element is written in no other place than where the diagram uses it. */
  private Set<String> contentOf(Diagram_LIMO diagram) {
    Set<String> changeSets = new LinkedHashSet<>(diagramContent.apply(diagram));
    String source = diagram.source.get();
    markedElements().forEach((id, marked) -> {
      if (source.contains(id)) {
        changeSets.addAll(marked);
      }
    });
    return changeSets;
  }

  private Map<String, Set<String>> markedElements() {
    if (markedElements == null) {
      markedElements = new HashMap<>();
      for (Classifier_LIMO classifier : model.classifiers()) {
        List<AbstractElement_LIMO> parts = new ArrayList<>(classifier.members());
        parts.add(classifier);
        collectMarks(classifier.id(), parts);
      }
      for (Relation_LIMO relation : model.relations()) {
        collectMarks(relation.id(), List.of(relation));
      }
      for (AssocLink_LIMO link : model.assocLinks()) {
        collectMarks(link.id(), List.of(link));
      }
    }
    return markedElements;
  }

  /** Notes the change sets of the marks of the elements for the ID, which is the one a diagram says. */
  private void collectMarks(String id, List<AbstractElement_LIMO> elements) {
    Set<String> changeSets = new LinkedHashSet<>();
    for (AbstractElement_LIMO element : elements) {
      TreeMark mark = ElementMarks.of(element);
      if (mark != null) {
        changeSets.add(mark.changeSet());
      }
    }
    if (!changeSets.isEmpty()) {
      markedElements.put(id, changeSets);
    }
  }

  private Set<String> setsBelow(DefaultMutableTreeNode treeNode) {
    Set<String> known = setsBelow.get(treeNode);
    if (known != null) {
      return known;
    }
    Set<String> found = new LinkedHashSet<>();
    for (int i = 0; i < treeNode.getChildCount(); i++) {
      DefaultMutableTreeNode child = (DefaultMutableTreeNode) treeNode.getChildAt(i);
      TreeMark mark = markOf(child);
      if (mark != null) {
        found.add(mark.changeSet());
      }
      if (child.getUserObject() instanceof Diagram_LIMO diagram) {
        found.addAll(contentOf(diagram));
      }
      found.addAll(setsBelow(child));
    }
    setsBelow.put(treeNode, found);
    return found;
  }

  /** @return the active change set if it is among them, else the first of them, null if there are none */
  private String choose(Set<String> changeSets) {
    if (changeSets.contains(activeChangeSet.get())) {
      return activeChangeSet.get();
    }
    return changeSets.stream().findFirst().orElse(null);
  }
}
