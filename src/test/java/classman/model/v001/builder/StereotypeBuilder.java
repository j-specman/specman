package classman.model.v001.builder;

import classman.model.v001.StereotypeModel_V001;
import classman.model.v001.shared.Metaclass_V001;

import java.util.List;

/** Builds a stereotype of the profile: {@code new StereotypeBuilder("Entity", "7b2f90c1").label("Entity").fill("#fff2b3")}. */
public class StereotypeBuilder {
  private final StereotypeModel_V001 model;

  public StereotypeBuilder(String name) {
    this(name, GeneratedIds.next());
  }

  /** A stereotype which classes refer to gets its ID. */
  public StereotypeBuilder(String name, String id) {
    model = new StereotypeModel_V001(name, id);
  }

  public StereotypeBuilder appliesTo(Metaclass_V001 metaclass) {
    model.appliesTo = metaclass;
    return this;
  }

  public StereotypeBuilder label(String label) {
    model.label = label;
    return this;
  }

  public StereotypeBuilder fill(String color) {
    model.style.fill = color;
    return this;
  }

  public StereotypeBuilder icon(String svg) {
    model.iconSvg = svg;
    return this;
  }

  /** The keys of the tagged values of a class with this stereotype. */
  public StereotypeBuilder tagKeys(String... keys) {
    model.tagKeys.addAll(List.of(keys));
    return this;
  }

  public StereotypeModel_V001 build() {
    return model;
  }
}
