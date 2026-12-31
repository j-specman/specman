package classman.model.live.io;

import classman.diagram.kind.ClassDiagramKind;
import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.ClassifierModel_V001;
import classman.model.v001.ClassmanModel_V001;
import classman.model.v001.PackageModel_V001;
import classman.model.v001.builder.ClassBuilder;
import classman.model.v001.builder.ClassmanModelBuilder;
import classman.model.v001.builder.DiagramBuilder;
import classman.model.v001.builder.PackageBuilder;
import classman.model.v001.builder.StereotypeBuilder;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static classman.model.v001.builder.RelationBuilder.dependency;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The live model is built from a model file with all its parts, and a file which can't be built says why. */
class LiveModelLoaderTest {
  private static final Path SAMPLE = Path.of("src/test/resources/classman/model/v001/sample.clm");

  /** The tree has the packages of the sample, with the classes and diagrams where the file puts them. */
  @Test
  void sampleTree() throws Exception {
    ClassmanModel_LIMO model = LiveModelLoader.loadText(Files.readString(SAMPLE));

    assertEquals("Bank", model.root().name.get());
    assertEquals(List.of("Billing", "Status", "Anmeldemaske"), names(model.root()));
    Package_LIMO billing = (Package_LIMO) model.root().children().get(0);
    assertEquals(List.of("Core", "Zahlbar"), names(billing));
    Package_LIMO core = (Package_LIMO) billing.children().get(0);
    assertEquals(List.of("Kunde", "Konto", "Kundenübersicht", "Konto eröffnen"), names(core));
  }

  /** A class has its stereotype, style, tagged values and members, and the relations lead to the right elements. */
  @Test
  void sampleDetails() throws Exception {
    ClassmanModel_LIMO model = LiveModelLoader.loadText(Files.readString(SAMPLE));

    Classifier_LIMO kunde = (Classifier_LIMO) findByName(model.root(), "Kunde");
    Stereotype_LIMO entity = model.stereotypes().get(0);
    assertSame(entity, model.find(kunde.stereotypeId.get()));
    assertEquals(List.of("TABLENAME", "OWNER"), entity.tagKeys.get());
    assertEquals("kunde", kunde.taggedValues.get().get(0).value());
    assertEquals(List.of("name"), kunde.attributes().stream().map(a -> a.name.get()).toList());
    assertEquals("titel: String", kunde.methods().get(0).parameters.get().get(0).text());
    assertEquals("#e0ffe0", ((Classifier_LIMO) findByName(model.root(), "Konto")).style.get().fill);
    assertEquals(3, model.relations().size());
    Relation_LIMO dependency = model.relations().get(2);
    assertEquals(kunde.id(), dependency.fromId.get());
    assertEquals("OFFEN", model.find(dependency.toId.get(), Attribute_LIMO.class).name.get());
    assertEquals("Bank", model.root().name.get());
    assertFalse(model.settings().changeModeEnabled.get());
  }

  /** A loaded model has no history to undo. */
  @Test
  void loadedQuietly() throws Exception {
    ClassmanModel_LIMO model = LiveModelLoader.loadText(Files.readString(SAMPLE));
    assertFalse(model.canUndo());
  }

  /** A class may stand before the package it lies in, the package is created first. */
  @Test
  void classBeforePackage() throws Exception {
    ClassmanModel_V001 file = new ClassmanModelBuilder()
      .add(new PackageBuilder("Core").add(new ClassBuilder("Kunde")))
      .build();
    java.util.Collections.reverse(file.elements);

    ClassmanModel_LIMO model = new LiveModelLoader().load(file);

    Package_LIMO core = (Package_LIMO) model.root().children().get(0);
    assertEquals(List.of("Kunde"), names(core));
  }

  /** The ID of an element can be taken only once in the whole file. */
  @Test
  void duplicateId() {
    ClassmanModel_V001 file = new ClassmanModelBuilder()
      .add(new ClassBuilder("Kunde", "04de91aa"))
      .add(new ClassBuilder("Konto", "04de91aa"))
      .build();

    assertEquals(List.of("The ID 04de91aa is taken more than once."), problemsOf(file));
  }

  /** Diagrams and the editors name a stereotype by its name, so two stereotypes can't have the same one. */
  @Test
  void duplicateStereotypeName() {
    ClassmanModel_V001 file = new ClassmanModelBuilder()
      .stereotype(new StereotypeBuilder("Entity", "7b2f90c1"))
      .stereotype(new StereotypeBuilder("Entity", "7b2f90c2"))
      .build();

    assertEquals(List.of("The stereotype name Entity is taken more than once."), problemsOf(file));
  }

  /** A stereotype is written as <<:Name>> in the editors, which has room for letters, digits and underscores only. */
  @Test
  void stereotypeNameWithOtherCharacters() {
    ClassmanModel_V001 file = new ClassmanModelBuilder()
      .stereotype(new StereotypeBuilder("Domain Value", "7b2f90c1"))
      .build();

    assertEquals(List.of("The stereotype name Domain Value may only have letters, digits and underscores."), problemsOf(file));
  }

  /** A package which doesn't exist, and a node which lies in a class, are reported. */
  @Test
  void parentWhichIsNoPackage() {
    ClassmanModel_V001 file = new ClassmanModelBuilder()
      .add(new ClassBuilder("Kunde", "04de91aa"))
      .add(new ClassBuilder("Konto", "c3d4e5f6"))
      .build();
    ((ClassifierModel_V001) file.elements.get(1)).parentId = "04de91aa";
    ((ClassifierModel_V001) file.elements.get(0)).parentId = "99999999";

    assertEquals(2, problemsOf(file).size());
    assertTrue(problemsOf(file).get(0).contains("which is no package"), problemsOf(file).get(0));
  }

  /** Two packages which lie in each other are reported and not built. */
  @Test
  void packagesInEachOther() {
    ClassmanModel_V001 file = new ClassmanModelBuilder()
      .add(new PackageBuilder("A", "aaaaaaa1"))
      .add(new PackageBuilder("B", "bbbbbbb1"))
      .build();
    ((PackageModel_V001) file.elements.get(0)).parentId = "bbbbbbb1";
    ((PackageModel_V001) file.elements.get(1)).parentId = "aaaaaaa1";

    List<String> problems = problemsOf(file);

    assertEquals(1, problems.size());
    assertTrue(problems.get(0).contains("lie in each other"), problems.get(0));
  }

  /** A relation which ends at something which is no class or member is reported. */
  @Test
  void danglingRelation() {
    ClassmanModel_V001 file = new ClassmanModelBuilder()
      .add(new ClassBuilder("Kunde", "04de91aa"))
      .add(dependency("04de91aa", "99999999"))
      .build();

    List<String> problems = problemsOf(file);

    assertEquals(1, problems.size());
    assertTrue(problems.get(0).endsWith("ends at 99999999, which is no class or member of the model."), problems.get(0));
  }

  /** What only a diagram can say is refused in the model. */
  @Test
  void hiddenMember() {
    ClassmanModel_V001 file = new ClassmanModelBuilder()
      .add(new ClassBuilder("Kunde").attribute(Visibility_V001.PRIVATE, "name", "String"))
      .build();
    ((ClassifierModel_V001) file.elements.get(0)).attributes.get(0).hidden = true;

    assertEquals(List.of("A member of Kunde is marked as hidden, which only a diagram can say."), problemsOf(file));
  }

  /** A class of the model takes its stereotype from the profile: free text and unknown IDs are reported. */
  @Test
  void stereotypeNotInProfile() {
    ClassmanModel_V001 file = new ClassmanModelBuilder()
      .stereotype(new StereotypeBuilder("Entity", "7b2f90c1"))
      .add(new ClassBuilder("Kunde").stereotype("Entity", "7b2f90c1"))
      .add(new ClassBuilder("Konto").stereotype("Service", "7b2f90c9"))
      .add(new ClassBuilder("Zahlung").stereotype("Free", "7b2f90c1"))
      .build();
    ((ClassifierModel_V001) file.elements.get(2)).stereotypeId = null;

    List<String> problems = problemsOf(file);

    assertEquals(2, problems.size());
    assertTrue(problems.get(0).contains("7b2f90c9"), problems.get(0));
    assertTrue(problems.get(1).contains("has no ID"), problems.get(1));
  }

  /** Diagram and class lie where their package reference says, whatever kind of node the referenced one is. */
  @Test
  void diagramInPackage() throws Exception {
    ClassmanModel_V001 file = new ClassmanModelBuilder()
      .add(new PackageBuilder("Core")
        .add(new DiagramBuilder(ClassDiagramKind.KEYWORD, "classdiagram \"Overview\" {\n}\n")))
      .build();

    ClassmanModel_LIMO model = new LiveModelLoader().load(file);

    Package_LIMO core = (Package_LIMO) model.root().children().get(0);
    assertEquals(ClassDiagramKind.KEYWORD, ((Diagram_LIMO) core.children().get(0)).kind());
  }

  private static List<String> problemsOf(ClassmanModel_V001 file) {
    return assertThrows(ModelLoadException.class, () -> new LiveModelLoader().load(file)).problems();
  }

  private static List<String> names(Package_LIMO parent) {
    List<String> names = new ArrayList<>();
    for (AbstractNode_LIMO child : parent.children()) {
      names.add(child.name.get());
    }
    return names;
  }

  private static AbstractNode_LIMO findByName(Package_LIMO parent, String name) {
    for (AbstractNode_LIMO child : parent.children()) {
      if (child.name.get().equals(name)) {
        return child;
      }
      if (child instanceof Package_LIMO inner) {
        AbstractNode_LIMO found = findByName(inner, name);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }
}
