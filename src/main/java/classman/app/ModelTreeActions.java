package classman.app;

import classman.app.tree.ModelTreeModel;
import classman.app.tree.PendingNode;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramSerializer_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramSerializer_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.v001.shared.ClassKind_V001;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.Point;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import static classman.diagram.kind.SketchDiagramKind.KIND_SKETCH;
import static classman.diagram.kind.SequenceDiagramKind.KIND_SEQUENCE;
import static classman.diagram.kind.ClassDiagramKind.KIND_CLASS;

/** What the user can do with the tree of the model: create packages, classes and diagrams in the selected package, rename
 * and delete nodes. */
class ModelTreeActions {
  private final JTree tree;
  private final ModelTreeModel treeModel;
  private final ClassmanModel_LIMO model;
  private final DeletionConfirmer confirmer;
  private final TrackedModelEdits edits;
  private final NodeDropTargets dropTargets;
  private Consumer<Diagram_LIMO> whenDiagramCreated = diagram -> { };

  ModelTreeActions(JTree tree, ModelTreeModel treeModel, ClassmanModel_LIMO model, DeletionConfirmer confirmer) {
    this.tree = tree;
    this.treeModel = treeModel;
    this.model = model;
    this.confirmer = confirmer;
    this.edits = new TrackedModelEdits(model);
    this.dropTargets = new NodeDropTargets(tree, edits::isRemoved);
    treeModel.renameWith(edits::rename);
  }

  void createPackage() {
    startCreating((parent, name) -> model.createPackage(parent, name));
  }

  void createClassifier(ClassKind_V001 kind) {
    startCreating((parent, name) -> model.createClassifier(parent, kind, name));
  }

  /** @param open is run with each diagram which the user has made, so that it can be shown at once */
  void whenDiagramCreated(Consumer<Diagram_LIMO> open) {
    whenDiagramCreated = open;
  }

  /** Makes an empty class diagram below the selected node. */
  void createClassDiagram() {
    createDiagram(KIND_CLASS, (id, name) -> {
      ClassDiagramModel_V001 source = new ClassDiagramModel_V001(name);
      source.id = id;
      return new ClassDiagramSerializer_V001().serialize(source);
    });
  }

  /** Makes an empty sequence diagram below the selected node. */
  void createSequenceDiagram() {
    createDiagram(KIND_SEQUENCE, (id, name) -> {
      SequenceDiagramModel_V001 source = new SequenceDiagramModel_V001(name);
      source.id = id;
      return new SequenceDiagramSerializer_V001().serialize(source);
    });
  }

  /** Makes an empty sketch diagram below the selected node. */
  void createSketchDiagram() {
    createDiagram(KIND_SKETCH, (id, name) -> {
      SketchDiagramModel_V001 source = new SketchDiagramModel_V001(name);
      source.id = id;
      return new SketchDiagramSerializer_V001().serialize(source);
    });
  }

  /** Makes the diagram and shows it, see {@link #whenDiagramCreated}.
   * @param emptySourceOf gives the source of an empty diagram, from its ID and name */
  private void createDiagram(String kind, BiFunction<String, String, String> emptySourceOf) {
    startCreating((parent, name) -> {
      String id = model.newId();
      return model.createDiagram(parent, id, kind, name, emptySourceOf.apply(id, name));
    }, node -> whenDiagramCreated.accept((Diagram_LIMO) node));
  }

  private void startCreating(BiFunction<Package_LIMO, String, AbstractNode_LIMO> create) {
    startCreating(create, node -> { });
  }

  /**
   * Lets the user type the name of a new element into its place in the tree, in the selected package, see
   * {@link NewElementTyping}. While changes are tracked the new element is marked as added, in the same step.
   * @param create makes the element in the package with the name, which is not empty
   * @param whenCreated is run with the element after it is selected
   */
  private void startCreating(BiFunction<Package_LIMO, String, AbstractNode_LIMO> create,
                             Consumer<AbstractNode_LIMO> whenCreated) {
    Package_LIMO parent = targetPackage();
    NewElementTyping.start(tree, treeModel, new PendingNode(parent, name -> {
      AbstractNode_LIMO[] created = new AbstractNode_LIMO[1];
      model.compose(() -> {
        created[0] = create.apply(parent, name);
        edits.markAdded(created[0]);
      });
      select(created[0]);
      whenCreated.accept(created[0]);
    }));
  }

  private void select(AbstractNode_LIMO node) {
    tree.setSelectionPath(new TreePath(treeModel.treeNodeOf(node).getPath()));
  }

  /** Selects the element in the tree and makes it visible: everything above it is opened, and the tree scrolls to it as
   * far as it has to. Nothing happens if the tree doesn't show the element. */
  void show(AbstractElement_LIMO element) {
    DefaultMutableTreeNode node = treeModel.treeNodeOf(element);
    if (node == null) {
      return;
    }
    TreePath path = new TreePath(node.getPath());
    tree.expandPath(path.getParentPath());
    tree.setSelectionPath(path);
    tree.scrollPathToVisible(path);
  }

  /** @return whether the selected element has a name which can be typed in the tree */
  boolean canRename() {
    return selectedElement() instanceof AbstractNode_LIMO;
  }

  /** Lets the user type another name for the selected package, class or diagram. */
  void renameSelected() {
    if (canRename()) {
      tree.startEditingAtPath(tree.getSelectionPath());
    }
  }

  boolean canDelete() {
    Object selected = selectedElement();
    return selected instanceof Relation_LIMO || selected instanceof AbstractNode_LIMO node && node != model.root();
  }

  /** Deletes the selected node or relation with what depends on it. If more than the element goes, the user is told
   * first and may give up. While changes are tracked it and all that would go with it are marked as removed instead,
   * except an element which a change set has added, which goes for real. Afterwards the package or class where it was
   * is selected. */
  void deleteSelected() {
    if (!canDelete()) {
      return;
    }
    AbstractElement_LIMO selected = (AbstractElement_LIMO) selectedElement();
    if (edits.isRemoved(selected) && edits.trackedChangeSet() != null) {
      return;
    }
    AbstractElement_LIMO where = selected instanceof Relation_LIMO relation ? relation.sourceClass() : selected.container();
    ModelDeletion deletion = new ModelDeletion(model, List.of(selected), null);
    DeletionWarning warning = deletion.warning();
    if (warning != null && !confirmer.confirm(warning)) {
      return;
    }
    if (edits.marksInsteadOfDeleting(selected)) {
      deletion.markAsRemoved(edits.trackedChangeSet());
      return;
    }
    deletion.perform();
    DefaultMutableTreeNode whereNode = where == null ? null : treeModel.treeNodeOf(where);
    if (whereNode != null) {
      tree.setSelectionPath(new TreePath(whereNode.getPath()));
    }
  }

  /** @return whether something new can be made now: only in a package, which is the selected one, or the root if nothing is
   * selected. Next to a class or a diagram it would be a sister of it and not part of it, which confuses. */
  boolean canCreate() {
    Object selected = selectedElement();
    return selected == null || selected instanceof Package_LIMO;
  }

  /** @return the package which gets the new element, the selected one or the root */
  private Package_LIMO targetPackage() {
    return selectedElement() instanceof Package_LIMO selectedPackage ? selectedPackage : model.root();
  }

  /** @return what the selected node of the tree stands for, null if nothing is selected */
  Object selectedElement() {
    TreePath path = tree.getSelectionPath();
    return path == null ? null : ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
  }

  /** @param at a point in the coordinates of the tree
   * @param dragged the nodes which are dragged, without those which lie in another one of them, in the order of the tree
   * @return where the nodes would be put if they were dropped at the point, null if nowhere */
  NodeDropTarget dropTargetAt(Point at, List<AbstractNode_LIMO> dragged) {
    return dropTargets.find(at, dragged);
  }

  /** Puts the nodes in the package, in front of its child or at the end if there is none, in the order they are given
   * in, which is one step for undo. Moving is never marked as a change, since the elements keep their IDs and the place
   * in a package has no meaning for the logic. The nodes are selected afterwards, and the package is opened so that they
   * can be seen.
   * @param before the child of the package which the nodes are put in front of, null for the end */
  void moveNodes(List<AbstractNode_LIMO> nodes, Package_LIMO parent, AbstractNode_LIMO before) {
    model.compose(() -> {
      for (AbstractNode_LIMO node : nodes) {
        model.move(node, parent, indexInFrontOf(parent, node, before));
      }
    });
    tree.expandPath(new TreePath(treeModel.treeNodeOf(parent).getPath()));
    List<TreePath> moved = new ArrayList<>();
    for (AbstractNode_LIMO node : nodes) {
      moved.add(new TreePath(treeModel.treeNodeOf(node).getPath()));
    }
    tree.setSelectionPaths(moved.toArray(new TreePath[0]));
    tree.scrollPathToVisible(moved.get(0));
  }

  /** @return the index among the children of the package where the node goes to stand in front of the other one, as it
   * is after the node has been taken out of its old place; the end if there is no other one */
  private static int indexInFrontOf(Package_LIMO parent, AbstractNode_LIMO node, AbstractNode_LIMO before) {
    List<AbstractNode_LIMO> without = new ArrayList<>(parent.children());
    without.remove(node);
    return before == null ? without.size() : without.indexOf(before);
  }

  /** Moves the selected node or nodes up or down by one place among the children of their package, never out of it. At
   * the first or last place nothing happens. A selected member of a class moves among the members of its kind instead.
   * @param step -1 for up, 1 for down */
  void moveSelected(int step) {
    if (selectedMember() != null) {
      moveSelectedMember(step);
    }
    else {
      moveSelectedNodes(step);
    }
  }

  private void moveSelectedNodes(int step) {
    List<AbstractNode_LIMO> nodes = selectedNodesOfOnePackage();
    if (nodes.isEmpty() || nodes.stream().anyMatch(edits::isRemoved) || edits.isRemoved(nodes.get(0).parent())) {
      return;
    }
    Package_LIMO parent = nodes.get(0).parent();
    List<AbstractNode_LIMO> siblings = parent.children();
    int firstIndex = siblings.indexOf(nodes.get(0));
    int lastIndex = siblings.indexOf(nodes.get(nodes.size() - 1));
    if (step < 0 && firstIndex > 0) {
      moveNodes(nodes, parent, siblings.get(firstIndex - 1));
    }
    else if (step > 0 && lastIndex < siblings.size() - 1) {
      moveNodes(nodes, parent, lastIndex + 2 < siblings.size() ? siblings.get(lastIndex + 2) : null);
    }
  }

  /** @return the selected packages, classes and diagrams in the order they stand in their package, if that is all that
   * is selected and they are in the same package, else nothing */
  private List<AbstractNode_LIMO> selectedNodesOfOnePackage() {
    TreePath[] paths = tree.getSelectionPaths();
    List<AbstractNode_LIMO> nodes = new ArrayList<>();
    for (TreePath path : paths == null ? new TreePath[0] : paths) {
      Object selected = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
      if (path.getPathCount() < 2 || !(selected instanceof AbstractNode_LIMO node)
        || !nodes.isEmpty() && node.parent() != nodes.get(0).parent()) {
        return List.of();
      }
      nodes.add(node);
    }
    nodes.sort(Comparator.comparingInt(node -> node.parent().children().indexOf(node)));
    return nodes;
  }

  /** @return the selected member of a class if it is the only selected node, else null */
  AbstractMember_LIMO selectedMember() {
    TreePath[] paths = tree.getSelectionPaths();
    if (paths == null || paths.length != 1) {
      return null;
    }
    Object selected = ((DefaultMutableTreeNode) paths[0].getLastPathComponent()).getUserObject();
    return selected instanceof AbstractMember_LIMO member ? member : null;
  }

  /** @return whether the member can change its place: its class isn't removed by a change set. The order is never
   * marked as a change, so it can be changed while changes are tracked. */
  boolean canReorder(AbstractMember_LIMO member) {
    return !edits.isRemoved(member.classifier());
  }

  /** Puts the member at the place among the members of its kind, which is one step for undo. The member is selected
   * afterwards. Nothing happens if it stands there already.
   * @param place the position in the list of its kind, counted from 0, as it is after the member has left its old place */
  void moveMember(AbstractMember_LIMO member, int place) {
    if (!canReorder(member) || place == MemberPlaces.placeOf(member)) {
      return;
    }
    model.moveMember(member, MemberPlaces.modelIndexOf(member, place));
    show(member);
  }

  /** Moves the selected member up or down by one place among the members of its kind. At the first or last place nothing
   * happens.
   * @param step -1 for up, 1 for down */
  void moveSelectedMember(int step) {
    AbstractMember_LIMO member = selectedMember();
    if (member == null) {
      return;
    }
    int place = MemberPlaces.placeOf(member) + step;
    if (place >= 0 && place < MemberPlaces.countOfKind(member)) {
      moveMember(member, place);
    }
  }
}
