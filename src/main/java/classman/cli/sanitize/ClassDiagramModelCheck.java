package classman.cli.sanitize;

import classman.app.ClassDiagramProjection;
import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.classdiagram.model.v001.AssociationRelationModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagram_V001Lexer;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.change.SourceRewriter_V001;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.model.v001.shared.TaggedValueModel_V001;
import classman.model.v001.shared.io.ClassMemberWriter_V001;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * What a class diagram says about the model, checked against the model: Every class and relation of the diagram names the
 * element of the model which it stands for by its ID. An ID which the model doesn't know, or which belongs to another kind
 * of element, can't be repaired, because nobody can tell what was meant, and the name of a class is no key: it is a problem.
 * <p>
 * What the model says about the elements, the diagram takes from it, see {@link ClassDiagramProjection}. This class tells
 * what that changes in a diagram, one entry for each name, stereotype, tagged values, look, member and part of a relation
 * which differs, so that whoever changed the model can see what it did to the diagrams.
 */
public final class ClassDiagramModelCheck {
  private final ClassmanModel_LIMO model;
  private final ClassDiagramProjection projection;
  private final LinkModelCheck links;
  private final SourceRewriter_V001 rewriter = new SourceRewriter_V001();
  private final ClassMemberWriter_V001 members = new ClassMemberWriter_V001(ClassDiagram_V001Lexer::new);

  public ClassDiagramModelCheck(ClassmanModel_LIMO model) {
    this.model = model;
    this.projection = new ClassDiagramProjection(model);
    this.links = new LinkModelCheck(model);
  }

  /** @return what is wrong with the references of the diagram to the model, one problem in each entry, none if the source
   * can't be read: that is reported where it is read */
  public List<String> problemsOf(String source) {
    ClassDiagramModel_V001 diagram = rewriter.read(source);
    List<String> problems = new ArrayList<>();
    if (diagram == null) {
      return problems;
    }
    for (ClassModel_V001 box : diagram.classes()) {
      addProblemOfClass(box, problems);
    }
    for (AbstractRelationModel_V001 box : diagram.relations()) {
      addProblemOfRelation(box, problems);
    }
    problems.addAll(links.problemsOf(diagram.links()));
    return problems;
  }

  private void addProblemOfClass(ClassModel_V001 box, List<String> problems) {
    String address = addressOf(box);
    if (box.id == null) {
      problems.add(address + " has no ID, which names the class of the model");
      return;
    }
    String problem = ModelReferences.problemOf(model, box.id, Classifier_LIMO.class, "a class");
    if (problem != null) {
      problems.add(address + ": " + problem);
    }
    else if (projection.classifierOf(box) == null) {
      problems.add(address + ": the model has " + ModelReferences.describe(model.find(box.id)) + " with this ID, the diagram "
        + box.kind.keyword);
    }
  }

  private void addProblemOfRelation(AbstractRelationModel_V001 box, List<String> problems) {
    String address = "relation (" + box.id + ")";
    if (box.id == null) {
      problems.add("a relation of type " + box.type + " has no ID, which names the relation of the model");
      return;
    }
    String problem = ModelReferences.problemOf(model, box.id, Relation_LIMO.class, "a relation");
    if (problem != null) {
      problems.add(address + ": " + problem);
    }
    else if (projection.relationOf(box) == null) {
      problems.add(address + ": the model has a relation of type " + model.find(box.id, Relation_LIMO.class).type.get()
        + " with this ID, the diagram " + box.type);
    }
  }

  private static String addressOf(ClassModel_V001 box) {
    return box.kind.keyword + " \"" + box.name + "\"" + (box.id == null ? "" : " (" + box.id + ")");
  }

  /** @return what the model changes in the diagram when the file is written, one entry for each difference, none if
   * it changes nothing or the source can't be read */
  public List<String> changesOf(String storedSource) {
    ClassDiagramModel_V001 before = rewriter.read(storedSource);
    ClassDiagramModel_V001 after = rewriter.read(projection.project(storedSource));
    List<String> changes = new ArrayList<>();
    if (before == null || after == null) {
      return changes;
    }
    for (ClassModel_V001 box : after.classes()) {
      if (box.id != null && before.boxWithId(box.id) instanceof ClassModel_V001 old) {
        addChangesOfClass(old, box, changes);
      }
    }
    for (AbstractRelationModel_V001 box : after.relations()) {
      before.relations().stream().filter(old -> box.id != null && box.id.equals(old.id)).findFirst()
        .ifPresent(old -> addChangesOfRelation(old, box, changes));
    }
    changes.addAll(links.changesOf(before.links(), after.links()));
    return changes;
  }

  private void addChangesOfClass(ClassModel_V001 old, ClassModel_V001 now, List<String> changes) {
    String address = addressOf(now) + ": ";
    if (!Objects.equals(old.name, now.name)) {
      changes.add(address + "name \"" + old.name + "\" -> \"" + now.name + "\"");
    }
    if (!Objects.equals(old.stereotype, now.stereotype)) {
      changes.add(address + "stereotype " + stereotypeText(old) + " -> " + stereotypeText(now));
    }
    if (!tagsOf(old).equals(tagsOf(now))) {
      changes.add(address + "tagged values " + tagsOf(old) + " -> " + tagsOf(now));
    }
    if (!old.style.equals(now.style)) {
      changes.add(address + "look changed");
    }
    addChangesOfMembers(address + "attribute ", old.attributes, now.attributes, members::attribute, changes);
    addChangesOfMembers(address + "method ", old.methods, now.methods, members::method, changes);
  }

  private static String stereotypeText(ClassModel_V001 box) {
    return box.stereotype == null ? "none" : "<<" + box.stereotype + ">>";
  }

  private static List<String> tagsOf(ClassModel_V001 box) {
    List<String> tags = new ArrayList<>();
    for (TaggedValueModel_V001 tag : box.taggedValues) {
      tags.add(tag.key + (tag.value == null || tag.value.isEmpty() ? "" : "=" + tag.value));
    }
    return tags;
  }

  /** The members are matched by their IDs. A member without one can't be matched, so it is neither reported as removed
   * nor as changed: it is what a hand-written diagram has before the model completes it. */
  private <M extends AbstractMemberModel_V001> void addChangesOfMembers(String prefix, List<M> old, List<M> now,
                                                                       Function<M, String> text, List<String> changes) {
    Map<String, String> oldTexts = textsById(old, text);
    Map<String, String> nowTexts = textsById(now, text);
    for (Map.Entry<String, String> member : oldTexts.entrySet()) {
      if (!nowTexts.containsKey(member.getKey())) {
        changes.add(prefix + "removed: " + member.getValue());
      }
    }
    for (Map.Entry<String, String> member : nowTexts.entrySet()) {
      String before = oldTexts.get(member.getKey());
      if (before == null) {
        changes.add(prefix + "added: " + member.getValue());
      }
      else if (!before.equals(member.getValue())) {
        changes.add(prefix + "changed: " + before + " -> " + member.getValue());
      }
    }
  }

  private static <M extends AbstractMemberModel_V001> Map<String, String> textsById(List<M> list, Function<M, String> text) {
    Map<String, String> texts = new LinkedHashMap<>();
    for (M member : list) {
      if (member.id != null && !member.hiddenMarker) {
        texts.put(member.id, text.apply(member).strip());
      }
    }
    return texts;
  }

  private void addChangesOfRelation(AbstractRelationModel_V001 old, AbstractRelationModel_V001 now, List<String> changes) {
    String address = "relation (" + now.id + "): ";
    if (old.type != now.type) {
      changes.add(address + "type " + old.type + " -> " + now.type);
    }
    if (!Objects.equals(old.fromId, now.fromId) || !Objects.equals(old.toId, now.toId)) {
      changes.add(address + "ends " + old.fromId + " -> " + old.toId + " became " + now.fromId + " -> " + now.toId);
    }
    if (!Objects.equals(old.label, now.label)) {
      changes.add(address + "label \"" + old.label + "\" -> \"" + now.label + "\"");
    }
    if (old instanceof AssociationRelationModel_V001 oldAssociation
      && now instanceof AssociationRelationModel_V001 nowAssociation) {
      addChangesOfAssociation(address, oldAssociation, nowAssociation, changes);
    }
  }

  private static void addChangesOfAssociation(String address, AssociationRelationModel_V001 old,
                                              AssociationRelationModel_V001 now, List<String> changes) {
    if (!Objects.equals(old.fromMultiplicity, now.fromMultiplicity)) {
      changes.add(address + "multiplicity at the start \"" + old.fromMultiplicity + "\" -> \"" + now.fromMultiplicity + "\"");
    }
    if (!Objects.equals(old.toMultiplicity, now.toMultiplicity)) {
      changes.add(address + "multiplicity at the end \"" + old.toMultiplicity + "\" -> \"" + now.toMultiplicity + "\"");
    }
    if (old.fromArrow != now.fromArrow || old.toArrow != now.toArrow) {
      changes.add(address + "arrowheads changed");
    }
  }
}
