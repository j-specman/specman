package classman.model.v001.builder;

import classman.model.v001.ClassmanModel_V001;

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

  public ClassmanModelBuilder add(ModelElementBuilder element) {
    model.elements.add(element.build());
    return this;
  }

  public ClassmanModelBuilder diagram(DiagramBuilder diagram) {
    model.diagrams.add(diagram.build());
    return this;
  }

  public ClassmanModel_V001 build() {
    return model;
  }
}
