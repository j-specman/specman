package classman.model.live.io;

import classman.model.live.AssocLink_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.AbstractNodeModel_V001;
import classman.model.v001.AssocLinkModel_V001;
import classman.model.v001.ClassifierModel_V001;
import classman.model.v001.ClassmanModel_V001;
import classman.model.v001.DiagramEnvelopeModel_V001;
import classman.model.v001.PackageModel_V001;
import classman.model.v001.RelationModel_V001;
import classman.model.v001.ProfilePackageModel_V001;
import classman.model.v001.StereotypeModel_V001;
import classman.model.v001.shared.StereotypeReference_V001;
import classman.model.v001.io.ClassmanModelParseException;
import classman.model.v001.io.ClassmanModelParser_V001;
import classman.model.v001.shared.AbstractElementModel_V001;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds the live model from what the parser read from a model file. The file may name its elements in any order, a package
 * is created before what lies in it. Everything which can't be built is collected, and the exception names all of it: IDs
 * which are taken twice, packages which don't exist or lie in each other, references to elements which are not there, and
 * what only a diagram can say. A loader is used once.
 */
public class LiveModelLoader {
  private static final String DEFAULT_NAME = "Model";

  private final List<String> problems = new ArrayList<>();
  private final Map<String, AbstractNodeModel_V001> fileNodesById = new HashMap<>();
  private final Set<AbstractNodeModel_V001> created = Collections.newSetFromMap(new IdentityHashMap<>());
  private final Set<String> underConstruction = new HashSet<>();
  private final Map<String, ProfilePackageModel_V001> fileProfilePackagesById = new HashMap<>();
  private final Set<ProfilePackageModel_V001> createdProfilePackages = Collections.newSetFromMap(new IdentityHashMap<>());
  private final Set<String> profilePackagesUnderConstruction = new HashSet<>();
  private ClassmanModel_LIMO model;
  private ClassifierLoader classifierLoader;

  /** Reads the text of a model file and builds the live model from it.
   * @throws ModelLoadException if the text has a syntax error, or the file can't become a live model */
  public static ClassmanModel_LIMO loadText(String text) throws ModelLoadException {
    try {
      return new LiveModelLoader().load(new ClassmanModelParser_V001().parse(text));
    }
    catch (ClassmanModelParseException e) {
      throw new ModelLoadException(e.getMessage());
    }
  }

  /** @throws ModelLoadException if the file can't become a live model */
  public ClassmanModel_LIMO load(ClassmanModel_V001 file) throws ModelLoadException {
    String name = file.settings.name == null ? DEFAULT_NAME : file.settings.name;
    model = new ClassmanModel_LIMO(name);
    classifierLoader = new ClassifierLoader(model, problems);
    try {
      model.buildQuietly(() -> build(file));
    }
    catch (IllegalArgumentException e) {
      report(e.getMessage());
    }
    if (!problems.isEmpty()) {
      throw new ModelLoadException(problems);
    }
    return model;
  }

  private void build(ClassmanModel_V001 file) {
    model.settings().changeModeEnabled.set(file.settings.isChangeModeEnabled());
    model.settings().changeSetName.set(file.settings.changeSetName);
    loadProfilePackages(file);
    for (StereotypeModel_V001 stereotype : file.stereotypes) {
      loadStereotype(stereotype);
    }
    indexNodes(file);
    for (AbstractElementModel_V001 element : file.elements) {
      if (element instanceof AbstractNodeModel_V001 node) {
        ensureCreated(node);
      }
    }
    for (DiagramEnvelopeModel_V001 diagram : file.diagrams) {
      ensureCreated(diagram);
    }
    for (AbstractElementModel_V001 element : file.elements) {
      if (element instanceof RelationModel_V001 relation) {
        loadRelation(relation);
      }
    }
    for (AbstractElementModel_V001 element : file.elements) {
      if (element instanceof AssocLinkModel_V001 link) {
        loadAssocLink(link);
      }
    }
    checkReferences();
  }

  // ---- profile ----

private void loadProfilePackages(ClassmanModel_V001 file) {
  for (ProfilePackageModel_V001 profilePackage : file.profilePackages) {
    fileProfilePackagesById.put(profilePackage.id, profilePackage);
  }
  for (ProfilePackageModel_V001 profilePackage : file.profilePackages) {
    ensureProfilePackageCreated(profilePackage);
  }
}

private void ensureProfilePackageCreated(ProfilePackageModel_V001 file) {
  if (createdProfilePackages.contains(file) || !profilePackagesUnderConstruction.add(file.id)) {
    return;
  }
  ProfilePackage_LIMO parent = file.parentId == null ? null : parentProfilePackageOf(file);
  boolean hasParent = file.parentId == null || parent != null;
  if (hasParent && !isTaken(file.id)) {
    if (hasSiblingNamed(parent, file.name)) {
      report("The package name " + file.name + " is taken more than once in the same package.");
    }
    model.createProfilePackage(parent, file.id, file.name);
    createdProfilePackages.add(file);
  }
  profilePackagesUnderConstruction.remove(file.id);
}

/** @return the profile package which the file says the package lies in, null if it says something which can't be built */
private ProfilePackage_LIMO parentProfilePackageOf(ProfilePackageModel_V001 file) {
  ProfilePackageModel_V001 parentFile = fileProfilePackagesById.get(file.parentId);
  if (parentFile == null) {
    report("The package " + file.id + " lies in " + file.parentId + ", which is no package of the profile.");
    return null;
  }
  if (profilePackagesUnderConstruction.contains(parentFile.id)) {
    String first = parentFile.id.compareTo(file.id) < 0 ? parentFile.id : file.id;
    String second = first.equals(file.id) ? parentFile.id : file.id;
    report("The packages " + first + " and " + second + " lie in each other.");
    return null;
  }
  ensureProfilePackageCreated(parentFile);
  return model.find(parentFile.id) instanceof ProfilePackage_LIMO parent ? parent : null;
}

private boolean hasSiblingNamed(ProfilePackage_LIMO parent, String name) {
  return model.profilePackages().stream()
    .anyMatch(each -> each.parent.get() == parent && each.name.get().equals(name));
}

/** @return the profile package which the file says the stereotype lies in, null for the top level and for something which
 * can't be built, which is reported */
private ProfilePackage_LIMO profilePackageOf(StereotypeModel_V001 file) {
  if (file.parentId == null) {
    return null;
  }
  if (model.find(file.parentId) instanceof ProfilePackage_LIMO parent) {
    return parent;
  }
  report("The stereotype " + file.id + " lies in " + file.parentId + ", which is no package of the profile.");
  return null;
}

private void loadStereotype(StereotypeModel_V001 file) {
    if (isTaken(file.id)) {
      return;
    }
    if (!StereotypeReference_V001.isValidName(file.name)) {
      report("The stereotype name " + file.name + " may only have letters, digits and underscores.");
      return;
    }
    if (model.stereotypes().stream().anyMatch(existing -> existing.name.get().equals(file.name))) {
      report("The stereotype name " + file.name + " is taken more than once.");
      return;
    }
    Stereotype_LIMO stereotype = model.createStereotype(file.id, file.name);
    stereotype.profilePackage.set(profilePackageOf(file));
    stereotype.label.set(file.label);
    stereotype.icon.set(file.iconSvg);
    stereotype.appliesTo.set(file.appliesTo);
    stereotype.style.set(file.style.copy());
    stereotype.tagKeys.set(List.copyOf(file.tagKeys));
  }

  // ---- the tree ----

  private void indexNodes(ClassmanModel_V001 file) {
    List<AbstractNodeModel_V001> nodes = new ArrayList<>(file.diagrams);
    for (AbstractElementModel_V001 element : file.elements) {
      if (element instanceof AbstractNodeModel_V001 node) {
        nodes.add(node);
      }
    }
    for (AbstractNodeModel_V001 node : nodes) {
      fileNodesById.put(node.id, node);
    }
  }

  private void ensureCreated(AbstractNodeModel_V001 file) {
    if (created.contains(file) || !underConstruction.add(file.id)) {
      return;
    }
    Package_LIMO parent = parentOf(file);
    if (parent != null) {
      createNode(parent, file);
    }
    underConstruction.remove(file.id);
  }

  /** @return the package which the node lies in, null if the file says something which can't be built */
  private Package_LIMO parentOf(AbstractNodeModel_V001 file) {
    if (file.parentId == null) {
      return model.root();
    }
    AbstractNodeModel_V001 parentFile = fileNodesById.get(file.parentId);
    if (!(parentFile instanceof PackageModel_V001)) {
      report("The element " + file.id + " lies in " + file.parentId + ", which is no package.");
      return null;
    }
    if (underConstruction.contains(parentFile.id)) {
      String first = parentFile.id.compareTo(file.id) < 0 ? parentFile.id : file.id;
      String second = first.equals(file.id) ? parentFile.id : file.id;
      report("The packages " + first + " and " + second + " lie in each other.");
      return null;
    }
    ensureCreated(parentFile);
    return model.find(parentFile.id) instanceof Package_LIMO parent ? parent : null;
  }

  private void createNode(Package_LIMO parent, AbstractNodeModel_V001 file) {
    if (isTaken(file.id)) {
      return;
    }
    AbstractNode_LIMO node;
    if (file instanceof PackageModel_V001 packageFile) {
      Package_LIMO packageNode = model.createPackage(parent, file.id, packageFile.name);
      packageNode.setCollapsed(packageFile.isCollapsed);
      node = packageNode;
      node.nameChange.set(packageFile.nameChange);
    }
    else if (file instanceof ClassifierModel_V001 classifierFile) {
      Classifier_LIMO classifier = model.createClassifier(parent, file.id, classifierFile.kind, classifierFile.name);
      classifierLoader.fill(classifier, classifierFile);
      node = classifier;
    }
    else {
      DiagramEnvelopeModel_V001 diagramFile = (DiagramEnvelopeModel_V001) file;
      Diagram_LIMO diagram = model.createDiagram(parent, file.id, diagramFile.kind, diagramFile.name, diagramFile.source);
      diagram.nameChange.set(diagramFile.nameChange);
      node = diagram;
    }
    node.change.set(file.change);
    created.add(file);
  }

  // ---- relations and links ----

  private void loadRelation(RelationModel_V001 file) {
    if (isTaken(file.id)) {
      return;
    }
    Relation_LIMO relation = model.createRelation(file.id, file.type, file.fromId, file.toId);
    RelationUpdater.fillContent(relation, file);
    relation.change.set(file.change);
    relation.fromMultiplicityChange.set(file.fromMultiplicityChange);
    relation.toMultiplicityChange.set(file.toMultiplicityChange);
    relation.labelChange.set(file.labelChange);
  }

  private void loadAssocLink(AssocLinkModel_V001 file) {
    if (file.id != null && isTaken(file.id)) {
      return;
    }
    AssocLink_LIMO link = file.id == null ? model.createAssocLink(file.classId, file.relationId)
      : model.createAssocLink(file.id, file.classId, file.relationId);
    link.change.set(file.change);
  }

  private void checkReferences() {
    for (Relation_LIMO relation : model.relations()) {
      checkEnd(relation, relation.fromId.get());
      checkEnd(relation, relation.toId.get());
    }
    for (AssocLink_LIMO link : model.assocLinks()) {
      if (!(model.find(link.classId()) instanceof Classifier_LIMO)) {
        report("The association class " + link.classId() + " is no class of the model.");
      }
      if (!(model.find(link.relationId()) instanceof Relation_LIMO)) {
        report("The relation " + link.relationId() + " of an association class is not in the model.");
      }
    }
  }

  private void checkEnd(Relation_LIMO relation, String endId) {
    AbstractElement_LIMO end = model.find(endId);
    if (!(end instanceof Classifier_LIMO) && !(end instanceof AbstractMember_LIMO)) {
      report("The relation " + relation.id() + " ends at " + endId + ", which is no class or member of the model.");
    }
  }

  private void report(String problem) {
    if (!problems.contains(problem)) {
      problems.add(problem);
    }
  }

  private boolean isTaken(String id) {
    if (model.find(id) != null) {
      report("The ID " + id + " is taken more than once.");
      return true;
    }
    return false;
  }
}
