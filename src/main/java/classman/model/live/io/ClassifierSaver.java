package classman.model.live.io;

import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Info_LIMO;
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

/** Turns a live class into what the model file says about it: look, stereotype, tagged values and members. */
public class ClassifierSaver {
  private final ClassmanModel_LIMO model;

  public ClassifierSaver(ClassmanModel_LIMO model) {
    this.model = model;
  }

  public ClassifierModel_V001 save(Classifier_LIMO classifier) {
    ClassifierModel_V001 saved = new ClassifierModel_V001(classifier.name.get(), classifier.kind());
    saved.nameChange = classifier.nameChange.get();
    saved.style = classifier.style.get().copy();
    saveStereotype(classifier, saved);
    for (TaggedValue_LIMO tag : classifier.taggedValues.get()) {
      TaggedValueModel_V001 savedTag = new TaggedValueModel_V001(tag.key(), tag.value());
      savedTag.change = tag.change();
      savedTag.keyChange = tag.keyChange();
      savedTag.valueChange = tag.valueChange();
      saved.taggedValues.add(savedTag);
    }
    for (AbstractMember_LIMO member : classifier.members()) {
      if (member instanceof Attribute_LIMO attribute) {
        saved.attributes.add(saveAttribute(attribute));
      }
      else {
        saved.methods.add(saveMethod((Method_LIMO) member));
      }
    }
    return saved;
  }

  private void saveStereotype(Classifier_LIMO classifier, ClassifierModel_V001 saved) {
    String stereotypeId = classifier.stereotypeId.get();
    if (stereotypeId == null) {
      return;
    }
    saved.stereotype = model.find(stereotypeId, Stereotype_LIMO.class).name.get();
    saved.stereotypeId = stereotypeId;
    saved.stereotypeChange = classifier.stereotypeTextChange.get();
    saved.stereotypeElementChange = classifier.stereotypeMark.get();
  }

  private AttributeModel_V001 saveAttribute(Attribute_LIMO attribute) {
    AttributeModel_V001 saved = new AttributeModel_V001(attribute.visibility.get(), attribute.name.get(),
      attribute.type.get(), infos(attribute.infos.get()));
    fillMember(saved, attribute);
    return saved;
  }

  private MethodModel_V001 saveMethod(Method_LIMO method) {
    MethodModel_V001 saved = new MethodModel_V001(method.visibility.get(), method.name.get(),
      infos(method.parameters.get()), method.type.get(), infos(method.infos.get()));
    fillMember(saved, method);
    return saved;
  }

  private void fillMember(AbstractMemberModel_V001 saved, AbstractMember_LIMO member) {
    saved.id = member.id();
    saved.change = member.change.get();
    saved.visibilityChange = member.visibilityChange.get();
    saved.nameChange = member.nameChange.get();
    saved.typeChange = member.typeChange.get();
  }

  private List<InfoModel_V001> infos(List<Info_LIMO> infos) {
    List<InfoModel_V001> saved = new ArrayList<>();
    for (Info_LIMO info : infos) {
      InfoModel_V001 savedInfo = new InfoModel_V001(info.text());
      savedInfo.change = info.change();
      savedInfo.textChange = info.textChange();
      saved.add(savedInfo);
    }
    return saved;
  }
}
