package classman.model.v001.io;

import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.Metaclass_V001;
import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.AssocLinkModel_V001;
import classman.model.v001.ClassifierModel_V001;
import classman.model.v001.ClassmanModel_V001;
import classman.model.v001.DiagramEnvelopeModel_V001;
import classman.model.v001.PackageModel_V001;
import classman.model.v001.RelationModel_V001;
import classman.model.v001.StereotypeModel_V001;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static classman.diagram.kind.SequenceDiagramKind.KIND_SEQUENCE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The parser turns the sample into the model, and rejects what the grammar can't say is wrong. */
class ClassmanModelParser_V001Test {
  private static final Path SAMPLE = Path.of("src/test/resources/classman/model/v001/sample.clm");
  private static final String EMPTY_SECTIONS = "=== PROFILE ===\n=== MODEL ===\n=== DIAGRAMS ===\n";

  /** Settings, profile and the kinds of the model elements as the sample has them. */
  @Test
  void sampleSections() throws Exception {
    ClassmanModel_V001 model = parseSample();

    assertEquals("Bank", model.settings.name);
    assertFalse(model.settings.isChangeModeEnabled());
    assertEquals(2, model.stereotypes.size());
    StereotypeModel_V001 entity = model.stereotypes.get(0);
    assertEquals("Entity", entity.name);
    assertEquals("7b2f90c1", entity.id);
    assertEquals("#fff2b3", entity.style.fill);
    assertEquals(List.of("TABLENAME", "OWNER"), entity.tagKeys);
    assertEquals(9, model.elements.size());
    assertEquals(3, model.diagrams.size());
  }

  /** A class names its package and its stereotype by ID and has its members. */
  @Test
  void classWithMembers() throws Exception {
    ClassifierModel_V001 kunde = (ClassifierModel_V001) parseSample().elements.get(2);

    assertEquals("Kunde", kunde.name);
    assertEquals("04de91aa", kunde.id);
    assertEquals("22220000", kunde.parentId);
    assertEquals("Entity", kunde.stereotype);
    assertEquals("7b2f90c1", kunde.stereotypeId);
    assertEquals("kunde", kunde.taggedValues.get(0).value);
    assertEquals("name", kunde.attributes.get(0).name);
    assertEquals("String", kunde.attributes.get(0).type);
    assertEquals("titel: String", kunde.methods.get(0).parameters.get(0).text);
  }

  /** Packages lie in their parent by reference, and the kinds of the classes are told apart. */
  @Test
  void treeNodes() throws Exception {
    ClassmanModel_V001 model = parseSample();

    PackageModel_V001 core = (PackageModel_V001) model.elements.get(1);
    assertEquals("11110000", core.parentId);
    assertEquals(ClassKind_V001.INTERFACE, ((ClassifierModel_V001) model.elements.get(4)).kind);
    assertEquals(ClassKind_V001.ENUM, ((ClassifierModel_V001) model.elements.get(5)).kind);
    assertNull(((ClassifierModel_V001) model.elements.get(5)).parentId);
  }

  /** A package is collapsed if its head says so, and expanded if it doesn't. */
  @Test
  void collapsedPackage() throws Exception {
    String text = EMPTY_SECTIONS.replace("=== MODEL ===\n",
      "=== MODEL ===\npackage A (11111111) collapsed\npackage B (22222222) in 11111111\n");

    ClassmanModel_V001 model = new ClassmanModelParser_V001().parse(text);

    assertTrue(((PackageModel_V001) model.elements.get(0)).isCollapsed);
    assertFalse(((PackageModel_V001) model.elements.get(1)).isCollapsed);
  }

  /** A relation names its ends by ID and keeps multiplicities, arrowhead and label. */
  @Test
  void relationEnds() throws Exception {
    RelationModel_V001 association = (RelationModel_V001) parseSample().elements.get(6);

    assertEquals(RelationType_V001.ASSOCIATION, association.type);
    assertEquals("04de91aa", association.fromId);
    assertEquals("c3d4e5f6", association.toId);
    assertEquals("1", association.fromMultiplicity);
    assertEquals("*", association.toMultiplicity);
    assertTrue(association.toArrow);
    assertFalse(association.fromArrow);
    assertEquals("besitzt", association.label);
  }

  /** The source of a diagram is the text between the backticks, without the line break after the first one. */
  @Test
  void diagramSource() throws Exception {
    DiagramEnvelopeModel_V001 diagram = parseSample().diagrams.get(1);

    assertEquals(KIND_SEQUENCE, diagram.kind);
    assertEquals("Konto eröffnen", diagram.name);
    assertEquals("22220000", diagram.parentId);
    assertTrue(diagram.source.startsWith("// {\"classmanVersion\""), diagram.source);
    assertTrue(diagram.source.endsWith("}\n"), diagram.source);
  }

  /** The icon of a stereotype is the markup between the backticks, as it stands. */
  @Test
  void iconOfStereotype() throws Exception {
    ClassmanModel_V001 model = new ClassmanModelParser_V001().parse(
      "=== PROFILE ===\nstereotype Icon (7b2f90c9) icon `<svg>\n<g id=\"a&#96;b\"/></svg>` {A}\nstereotype Plain (7b2f90ca)\n"
        + "=== MODEL ===\n=== DIAGRAMS ===\n");

    assertEquals("<svg>\n<g id=\"a&#96;b\"/></svg>", model.stereotypes.get(0).iconSvg);
    assertEquals(List.of("A"), model.stereotypes.get(0).tagKeys);
    assertNull(model.stereotypes.get(1).iconSvg);
  }

  /** A stereotype applies to the metaclass after for, and to Element where the file says nothing. */
  @Test
  void metaclassOfStereotype() throws Exception {
    ClassmanModel_V001 model = new ClassmanModelParser_V001().parse(
      "=== PROFILE ===\nstereotype Own (7b2f90c9) for Lifeline label \"x\"\nstereotype Plain (7b2f90ca)\n"
        + "stereotype Word (7b2f90cb) for CombinedFragment\n=== MODEL ===\n=== DIAGRAMS ===\n");

    assertEquals(Metaclass_V001.LIFELINE, model.stereotypes.get(0).appliesTo);
    assertEquals("x", model.stereotypes.get(0).label);
    assertEquals(Metaclass_V001.ELEMENT, model.stereotypes.get(1).appliesTo);
    assertEquals(Metaclass_V001.COMBINED_FRAGMENT, model.stereotypes.get(2).appliesTo);
  }

  /** A metaclass which UML has but Classman doesn't know is reported, with the ones which it knows. */
  @Test
  void unknownMetaclass() {
    assertProblem("=== PROFILE ===\nstereotype Own (7b2f90c9) for Package\n=== MODEL ===\n=== DIAGRAMS ===\n",
      "Unknown metaclass Package, it is one of Element, Classifier");
  }

  /** A stereotype can be named for if the name is quoted, as with every other keyword, and a tag key can be for as it is. */
  @Test
  void forAsName() throws Exception {
    ClassmanModel_V001 model = new ClassmanModelParser_V001().parse(
      "=== PROFILE ===\nstereotype \"for\" (7b2f90c9) for Element {for}\n=== MODEL ===\n=== DIAGRAMS ===\n");

    assertEquals("for", model.stereotypes.get(0).name);
    assertEquals(List.of("for"), model.stereotypes.get(0).tagKeys);
  }

  /** A link of an association class names the class and the relation. */
  @Test
  void assocLink() throws Exception {
    ClassmanModel_V001 model = new ClassmanModelParser_V001()
      .parse("=== PROFILE ===\n=== MODEL ===\nassocclass c3d4e5f6 -- e0000001\n=== DIAGRAMS ===\n");

    AssocLinkModel_V001 link = (AssocLinkModel_V001) model.elements.get(0);
    assertEquals("c3d4e5f6", link.classId);
    assertEquals("e0000001", link.relationId);
    assertNull(link.id);
  }

  /** A setting which the model doesn't know is reported. */
  @Test
  void unknownSetting() {
    assertProblem("settings {\ncolor=red\n}\n" + EMPTY_SECTIONS, "Unknown setting color");
  }

  /** A setting stands once. */
  @Test
  void duplicateSetting() {
    assertProblem("settings {\nname=\"A\"\nname=\"B\"\n}\n" + EMPTY_SECTIONS, "stands twice");
  }

  /** The switch of the change mode is true or false. */
  @Test
  void booleanSetting() {
    assertProblem("settings {\nchangeModeEnabled=maybe\n}\n" + EMPTY_SECTIONS, "true or false");
  }

  /** An interface has methods only. */
  @Test
  void interfaceWithAttribute() {
    assertProblem("=== PROFILE ===\n=== MODEL ===\ninterface Z (d4e5f6a7) {\nx : String\n}\n=== DIAGRAMS ===\n",
      "An interface has no attributes");
  }

  /** The value of an enum has no type. */
  @Test
  void typedEnumValue() {
    assertProblem("=== PROFILE ===\n=== MODEL ===\nenum S (e5f6a7b8) {\nOFFEN : String\n}\n=== DIAGRAMS ===\n",
      "The value of an enum has no type");
  }

  /** A mark has the change type added or removed. */
  @Test
  void unknownChangeType() {
    assertProblem("=== PROFILE ===\n=== MODEL ===\npackage P (11110000) change(moved, yellow)\n=== DIAGRAMS ===\n",
      "Unknown change type moved");
  }

  /** The source of an aggregation has the diamond, so no arrowhead. */
  @Test
  void aggregationArrowAtSource() {
    assertProblem("=== PROFILE ===\n=== MODEL ===\naggregation (e0000001) 04de91aa <- c3d4e5f6\n=== DIAGRAMS ===\n",
      "has the diamond");
  }

  /** A marker which is deleted is a syntax error. */
  @Test
  void deletedMarker() {
    assertProblem("=== PROFILE ===\n=== DIAGRAMS ===\n", "line 2");
  }

  private static ClassmanModel_V001 parseSample() throws IOException, ClassmanModelParseException {
    return new ClassmanModelParser_V001().parse(Files.readString(SAMPLE));
  }

  private static void assertProblem(String text, String expected) {
    ClassmanModelParseException problem =
      assertThrows(ClassmanModelParseException.class, () -> new ClassmanModelParser_V001().parse(text));
    assertTrue(problem.getMessage().contains(expected), problem.getMessage());
  }
}
