package classman.model.live.io;

import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Method_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.ClassifierModel_V001;
import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.model.v001.shared.AttributeModel_V001;
import classman.model.v001.shared.MethodModel_V001;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Gives the live model what an editor has made of a class: a class it has created, and the changes of the name, the
 * look, the stereotype, the tagged values and the members of a class which exists. Members are matched by their ID. One
 * which the editor has taken out is taken out of the model, and one without an ID, or with one which belongs to something
 * else, is a new one. The marks of change sets which the editor has written to the name, the stereotype, the tagged values and the members are taken over; the mark of the class itself stays with the diagram. All of it is done through the model, so that it is recorded
 * for undo and told to the listeners, in whatever step the caller has composed.
 */
public class ClassifierUpdater {
  private final ClassmanModel_LIMO model;
  private final ClassifierLoader loader;

  public ClassifierUpdater(ClassmanModel_LIMO model) {
    this.model = model;
    this.loader = new ClassifierLoader(model, new ArrayList<>());
  }

  /** Creates the class with the ID and the content of the wanted one, in the package.
   * @return the class, null if its ID is taken by something else */
  public Classifier_LIMO create(Package_LIMO parent, ClassifierModel_V001 wanted) {
    if (wanted.id == null || model.find(wanted.id) != null) {
      return null;
    }
    for (AbstractMemberModel_V001 member : members(wanted)) {
      member.hidden = false;
      member.id = isTaken(member.id) ? null : member.id;
    }
    Classifier_LIMO created = model.createClassifier(parent, wanted.id, wanted.kind, wanted.name);
    loader.fill(created, wanted);
    return created;
  }

  /** Changes what differs from the wanted class. */
  public void update(Classifier_LIMO classifier, ClassifierModel_V001 wanted) {
    classifier.name.set(wanted.name);
    classifier.nameChange.set(wanted.nameChange);
    classifier.style.set(wanted.style.copy());
    updateStereotype(classifier, wanted);
    classifier.taggedValues.set(LiveValues.tags(wanted.taggedValues));
    updateMembers(classifier, wanted);
  }

  /** A stereotype which isn't in the profile can't be given to a class, so it changes nothing. */
  private void updateStereotype(Classifier_LIMO classifier, ClassifierModel_V001 wanted) {
    if (wanted.stereotype == null) {
      classifier.stereotypeId.set(null);
      classifier.stereotypeTextChange.set(null);
      classifier.stereotypeMark.set(null);
    }
    else if (model.find(wanted.stereotypeId) instanceof Stereotype_LIMO) {
      classifier.stereotypeId.set(wanted.stereotypeId);
      classifier.stereotypeTextChange.set(wanted.stereotypeChange);
      classifier.stereotypeMark.set(wanted.stereotypeElementChange);
    }
  }

  private void updateMembers(Classifier_LIMO classifier, ClassifierModel_V001 wanted) {
    Set<String> wantedIds = new HashSet<>();
    for (AbstractMemberModel_V001 member : members(wanted)) {
      wantedIds.add(member.id);
    }
    for (AbstractMember_LIMO member : List.copyOf(classifier.members())) {
      if (!wantedIds.contains(member.id())) {
        model.removeMember(member);
      }
    }
    List<AbstractMember_LIMO> attributes = new ArrayList<>();
    for (AttributeModel_V001 file : wanted.attributes) {
      addOnce(attributes, attributeOf(classifier, file));
    }
    List<AbstractMember_LIMO> methods = new ArrayList<>();
    for (MethodModel_V001 file : wanted.methods) {
      addOnce(methods, methodOf(classifier, file));
    }
    arrange(classifier, attributes, methods);
  }

  private static void addOnce(List<AbstractMember_LIMO> members, AbstractMember_LIMO member) {
    if (member != null && !members.contains(member)) {
      members.add(member);
    }
  }

  private Attribute_LIMO attributeOf(Classifier_LIMO classifier, AttributeModel_V001 file) {
    if (model.find(file.id) instanceof Attribute_LIMO own && own.classifier() == classifier) {
      own.visibility.set(file.visibility);
      own.name.set(file.name);
      own.type.set(file.type);
      loader.fillMember(own, file);
      return own;
    }
    file.hidden = false;
    file.id = isTaken(file.id) ? null : file.id;
    return loader.loadAttribute(classifier, file);
  }

  private Method_LIMO methodOf(Classifier_LIMO classifier, MethodModel_V001 file) {
    if (model.find(file.id) instanceof Method_LIMO own && own.classifier() == classifier) {
      own.visibility.set(file.visibility);
      own.name.set(file.name);
      own.type.set(file.type);
      loader.fillMember(own, file);
      own.parameters.set(LiveValues.infos(file.parameters));
      return own;
    }
    file.hidden = false;
    file.id = isTaken(file.id) ? null : file.id;
    return loader.loadMethod(classifier, file);
  }

  /** Puts the attributes and the methods in the order the editor has them, each kind in the places where the members of
   * that kind are now, so that members of the two kinds don't change places among each other. */
  private void arrange(Classifier_LIMO classifier, List<AbstractMember_LIMO> attributes,
      List<AbstractMember_LIMO> methods) {
    Iterator<AbstractMember_LIMO> nextAttribute = attributes.iterator();
    Iterator<AbstractMember_LIMO> nextMethod = methods.iterator();
    List<AbstractMember_LIMO> wanted = new ArrayList<>();
    for (AbstractMember_LIMO member : classifier.members()) {
      Iterator<AbstractMember_LIMO> next = member instanceof Attribute_LIMO ? nextAttribute : nextMethod;
      wanted.add(next.hasNext() ? next.next() : member);
    }
    for (int index = 0; index < wanted.size(); index++) {
      if (classifier.members().get(index) != wanted.get(index)) {
        model.moveMember(wanted.get(index), index);
      }
    }
  }

  private boolean isTaken(String id) {
    return id != null && model.find(id) != null;
  }

  private static List<AbstractMemberModel_V001> members(ClassifierModel_V001 classifier) {
    List<AbstractMemberModel_V001> members = new ArrayList<>(classifier.attributes);
    members.addAll(classifier.methods);
    return members;
  }
}
