package classman.model.v001.builder;

import classman.classdiagram.model.v001.AttributeModel_V001;
import classman.common.model.v001.AbstractElementModel_V001;
import classman.model.v001.ClassifierModel_V001;
import classman.model.v001.ClassmanModel_V001;
import classman.model.v001.PackageModel_V001;
import classman.model.v001.StereotypeModel_V001;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Finds the ID for what a test writes in place of one: the name of a package, class or attribute, or of a stereotype.
 * Something written as an ID is taken as it is. A name which no element or several elements have is an error, which
 * names the candidates. */
class ModelReferences {
  private static final Pattern ID = Pattern.compile("[0-9a-f]{8}");

  private final Map<String, List<String>> idsByName = new LinkedHashMap<>();
  private final Map<String, String> descriptionsById = new HashMap<>();
  private final Map<String, String> stereotypeIdsByName = new HashMap<>();

  ModelReferences(ClassmanModel_V001 model) {
    for (StereotypeModel_V001 stereotype : model.stereotypes) {
      stereotypeIdsByName.put(stereotype.name, stereotype.id);
    }
    for (AbstractElementModel_V001 element : model.elements) {
      if (element instanceof PackageModel_V001 packageModel) {
        register(packageModel.name, packageModel.id, "package " + packageModel.name);
      }
      else if (element instanceof ClassifierModel_V001 classifier) {
        register(classifier.name, classifier.id, classifier.kind.keyword + " " + classifier.name);
        for (AttributeModel_V001 attribute : classifier.attributes) {
          register(attribute.name, attribute.id, "attribute " + attribute.name + " of " + classifier.name);
        }
      }
    }
  }

  /** @param reference an ID, or the name of a package, class, interface, enum or attribute */
  String idOf(String reference) {
    if (ID.matcher(reference).matches()) {
      return reference;
    }
    List<String> ids = idsByName.get(reference);
    if (ids == null) {
      throw new IllegalStateException("No element is named \"" + reference + "\".");
    }
    if (ids.size() > 1) {
      List<String> candidates = new ArrayList<>();
      for (String id : ids) {
        candidates.add(descriptionsById.get(id));
      }
      throw new IllegalStateException("\"" + reference + "\" is ambiguous: " + String.join(", ", candidates) + ".");
    }
    return ids.get(0);
  }

  /** @param reference an ID, or the name of a stereotype of the profile */
  String stereotypeIdOf(String reference) {
    if (ID.matcher(reference).matches()) {
      return reference;
    }
    String id = stereotypeIdsByName.get(reference);
    if (id == null) {
      throw new IllegalStateException("No stereotype is named \"" + reference + "\".");
    }
    return id;
  }

  private void register(String name, String id, String description) {
    idsByName.computeIfAbsent(name, key -> new ArrayList<>()).add(id);
    descriptionsById.put(id, description);
  }
}
