package classman.model.v001.builder;

import classman.classdiagram.model.v001.AttributeModel_V001;
import classman.classdiagram.model.v001.ClassKind_V001;
import classman.classdiagram.model.v001.InfoModel_V001;
import classman.classdiagram.model.v001.MethodModel_V001;
import classman.classdiagram.model.v001.Visibility_V001;
import classman.common.model.v001.TaggedValueModel_V001;
import classman.model.v001.ClassifierModel_V001;

import java.util.ArrayList;
import java.util.List;

/** Builds a class, interface or enum: {@code new ClassBuilder("Kunde", "04de91aa").in("22220000").attribute(...)}. */
public class ClassBuilder implements ModelElementBuilder {
  private final ClassifierModel_V001 model;

  public ClassBuilder(String name, String id) {
    this(name, id, ClassKind_V001.CLASS);
  }

  private ClassBuilder(String name, String id, ClassKind_V001 kind) {
    model = new ClassifierModel_V001(name, kind);
    model.id = id;
  }

  public static ClassBuilder interfaceNamed(String name, String id) {
    return new ClassBuilder(name, id, ClassKind_V001.INTERFACE);
  }

  public static ClassBuilder enumNamed(String name, String id) {
    return new ClassBuilder(name, id, ClassKind_V001.ENUM);
  }

  /** The class lies in the package with the ID. */
  public ClassBuilder in(String parentId) {
    model.parentId = parentId;
    return this;
  }

  public ClassBuilder fill(String color) {
    model.style.fill = color;
    return this;
  }

  /** The stereotype of the profile with the ID, which the class shows with the text. */
  public ClassBuilder stereotype(String text, String stereotypeId) {
    model.stereotype = text;
    model.stereotypeId = stereotypeId;
    return this;
  }

  public ClassBuilder tag(String key, String value) {
    model.taggedValues.add(new TaggedValueModel_V001(key, value));
    return this;
  }

  /** @param type null for an attribute without a type, like an enum value
   * @param infos the items in the brackets */
  public ClassBuilder attribute(Visibility_V001 visibility, String name, String id, String type, String... infos) {
    AttributeModel_V001 attribute = new AttributeModel_V001(visibility, name, type, entries(infos));
    attribute.id = id;
    model.attributes.add(attribute);
    return this;
  }

  /** @param returnType null for none
   * @param parameters the parameters, each as written */
  public ClassBuilder method(Visibility_V001 visibility, String name, String id, String returnType,
                             String... parameters) {
    MethodModel_V001 method = new MethodModel_V001(visibility, name, entries(parameters), returnType, new ArrayList<>());
    method.id = id;
    model.methods.add(method);
    return this;
  }

  private static List<InfoModel_V001> entries(String[] texts) {
    List<InfoModel_V001> entries = new ArrayList<>();
    for (String text : texts) {
      entries.add(new InfoModel_V001(text));
    }
    return entries;
  }

  @Override
  public ClassifierModel_V001 build() {
    return model;
  }
}
