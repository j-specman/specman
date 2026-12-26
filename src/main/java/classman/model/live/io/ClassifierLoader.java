package classman.model.live.io;

import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Info_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Method_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.live.TaggedValue_LIMO;
import classman.model.v001.ClassifierModel_V001;
import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.model.v001.shared.AttributeModel_V001;
import classman.model.v001.shared.InfoModel_V001;
import classman.model.v001.shared.MethodModel_V001;
import classman.model.v001.shared.TaggedValueModel_V001;

import java.util.ArrayList;
import java.util.List;

/** Fills a live class with what the file says about it: look, stereotype, tagged values and members. */
class ClassifierLoader {
  private final ClassmanModel_LIMO model;
  private final List<String> problems;

  ClassifierLoader(ClassmanModel_LIMO model, List<String> problems) {
    this.model = model;
    this.problems = problems;
  }

  void fill(Classifier_LIMO classifier, ClassifierModel_V001 file) {
    classifier.nameChange.set(file.nameChange);
    classifier.change.set(file.change);
    classifier.style.set(file.style.copy());
    loadStereotype(classifier, file);
    List<TaggedValue_LIMO> tags = new ArrayList<>();
    for (TaggedValueModel_V001 tag : file.taggedValues) {
      tags.add(new TaggedValue_LIMO(tag.key, tag.value, tag.change, tag.keyChange, tag.valueChange));
    }
    classifier.taggedValues.set(tags);
    for (AttributeModel_V001 attribute : file.attributes) {
      loadAttribute(classifier, attribute);
    }
    for (MethodModel_V001 method : file.methods) {
      loadMethod(classifier, method);
    }
  }

  private void loadStereotype(Classifier_LIMO classifier, ClassifierModel_V001 file) {
    if (file.stereotype == null) {
      return;
    }
    if (file.stereotypeId == null) {
      problems.add("The stereotype <<" + file.stereotype + ">> of " + file.name
        + " has no ID: a class of the model takes its stereotype from the profile.");
      return;
    }
    if (!(model.find(file.stereotypeId) instanceof Stereotype_LIMO)) {
      problems.add("The stereotype " + file.stereotypeId + " of " + file.name + " is not in the profile.");
      return;
    }
    classifier.stereotypeId.set(file.stereotypeId);
    classifier.stereotypeTextChange.set(file.stereotypeChange);
    classifier.stereotypeMark.set(file.stereotypeElementChange);
  }

  private void loadAttribute(Classifier_LIMO classifier, AttributeModel_V001 file) {
    if (isDiagramOnly(classifier, file)) {
      return;
    }
    Attribute_LIMO attribute = file.id == null
      ? model.createAttribute(classifier, file.visibility, file.name, file.type)
      : model.createAttribute(classifier, file.id, file.visibility, file.name, file.type);
    fillMember(attribute, file);
  }

  private void loadMethod(Classifier_LIMO classifier, MethodModel_V001 file) {
    if (isDiagramOnly(classifier, file)) {
      return;
    }
    Method_LIMO method = file.id == null
      ? model.createMethod(classifier, file.visibility, file.name, file.type)
      : model.createMethod(classifier, file.id, file.visibility, file.name, file.type);
    method.parameters.set(infos(file.parameters));
    fillMember(method, file);
  }

  /** The marker for hidden members and the hidden flag say what a diagram shows, which a model doesn't know. */
  private boolean isDiagramOnly(Classifier_LIMO classifier, AbstractMemberModel_V001 file) {
    if (file.hiddenMarker || file.hidden) {
      problems.add("A member of " + classifier.name.get() + " is marked as hidden, which only a diagram can say.");
      return true;
    }
    return false;
  }

  private void fillMember(AbstractMember_LIMO member, AbstractMemberModel_V001 file) {
    member.change.set(file.change);
    member.visibilityChange.set(file.visibilityChange);
    member.nameChange.set(file.nameChange);
    member.typeChange.set(file.typeChange);
    member.infos.set(infos(file.infos));
  }

  private List<Info_LIMO> infos(List<InfoModel_V001> file) {
    List<Info_LIMO> infos = new ArrayList<>();
    for (InfoModel_V001 info : file) {
      infos.add(new Info_LIMO(info.text, info.change, info.textChange));
    }
    return infos;
  }
}
