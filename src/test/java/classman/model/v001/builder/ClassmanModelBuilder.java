package classman.model.v001.builder;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.io.LiveModelLoader;
import classman.model.live.io.ModelLoadException;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.AssocLinkModel_V001;
import classman.model.v001.ClassifierModel_V001;
import classman.model.v001.ClassmanModel_V001;
import classman.model.v001.RelationModel_V001;

/** Builds a .clm model: settings, profile, elements in the order they are added, and diagrams. */
public class ClassmanModelBuilder {
  private final ClassmanModel_V001 model = new ClassmanModel_V001();

  public ClassmanModelBuilder name(String name) {
    model.settings.name = name;
    return this;
  }

  public ClassmanModelBuilder changeModeEnabled(boolean enabled) {
    model.settings.changeModeEnabled = enabled;
    return this;
  }

  public ClassmanModelBuilder stereotype(StereotypeBuilder stereotype) {
    model.stereotypes.add(stereotype.build());
    return this;
  }

  /** Adds the element and, depth first, everything which lies in it. */
  public ClassmanModelBuilder add(ModelElementBuilder element) {
    model.elements.add(element.build());
    for (ModelElementBuilder child : element.children()) {
      add(child);
    }
    for (DiagramBuilder diagram : element.diagrams()) {
      diagram(diagram);
    }
    return this;
  }

  public ClassmanModelBuilder diagram(DiagramBuilder diagram) {
    model.diagrams.add(diagram.build());
    return this;
  }

  /** @return the model, in which the names that the elements refer to each other by are replaced by IDs
   * @throws IllegalStateException if a name belongs to no element or to several */
  public ClassmanModel_V001 build() {
    ModelReferences references = new ModelReferences(model);
    for (AbstractElementModel_V001 element : model.elements) {
      resolve(element, references);
    }
    return model;
  }

  /** @return the model as the program works on it, loaded from {@link #build()}
   * @throws ModelLoadException if the model which was built can't be loaded, for example because an ID is taken twice */
  public ClassmanModel_LIMO buildLiveModel() throws ModelLoadException {
    return new LiveModelLoader().load(build());
  }

  private void resolve(AbstractElementModel_V001 element, ModelReferences references) {
    if (element instanceof RelationModel_V001 relation) {
      relation.fromId = references.idOf(relation.fromId);
      relation.toId = references.idOf(relation.toId);
    }
    else if (element instanceof AssocLinkModel_V001 link) {
      link.classId = references.idOf(link.classId);
    }
    else if (element instanceof ClassifierModel_V001 classifier && classifier.stereotypeId != null) {
      classifier.stereotypeId = references.stereotypeIdOf(classifier.stereotypeId);
    }
  }
}
