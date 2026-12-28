package classman.app;

import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.live.TaggedValue_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What deleting a stereotype of the profile takes along: it goes from every class, lifeline and fragment which has it, in
 * one step for undo, and the user is told who has it first. */
class StereotypeDeletionTest {
  private static final String SEQUENCE = """
      sequencediagram "Ablauf" (bbbbbbbb) {
          lifeline A (11111111) <<Entity>> (7b2f90c1) {TABLENAME=kunde, color=red}
          lifeline B (22222222) <<Service>> (7b2f90c2)
          fragment (fffffff1) alt <<Entity>> (7b2f90c1) "tenant" { operand { } }
      }""";

  private ClassmanModel_LIMO model;
  private Stereotype_LIMO entity;
  private Stereotype_LIMO service;
  private Classifier_LIMO kunde;
  private Classifier_LIMO konto;
  private Diagram_LIMO sequence;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(5));
    entity = model.createStereotype("7b2f90c1", "Entity");
    entity.tagKeys.set(List.of("TABLENAME", "OWNER"));
    service = model.createStereotype("7b2f90c2", "Service");
    kunde = model.createClassifier(model.root(), ClassKind_V001.CLASS, "Kunde");
    kunde.stereotypeId.set(entity.id());
    kunde.taggedValues.set(List.of(new TaggedValue_LIMO("TABLENAME", "kunde"), new TaggedValue_LIMO("color", "red")));
    konto = model.createClassifier(model.root(), ClassKind_V001.CLASS, "Konto");
    konto.stereotypeId.set(service.id());
    sequence = model.createDiagram(model.root(), "bbbbbbbb", "sequencediagram", "Ablauf", SEQUENCE);
  }

  /** The warning names who has the stereotype, class by class and diagram element by diagram element. */
  @Test
  void warningNamesTheUsers() {
    DeletionWarning warning = new StereotypeDeletion(model, entity).warning();

    assertEquals("Delete stereotype \"Entity\"?", warning.question());
    assertEquals(AppTexts.STEREOTYPE_DELETION_WITH_TAGGED_VALUES, warning.lead());
    assertEquals(3, warning.groups().size());
    assertEquals(AppTexts.deletionHeading(AppTexts.classifiersOfKind(ClassKind_V001.CLASS), 1), warning.groups().get(0).heading());
    assertEquals(List.of("class Kunde"), warning.groups().get(0).shownLines());
    assertEquals(AppTexts.deletionHeading(AppTexts.DELETION_STEREOTYPE_DIAGRAMS, 2), warning.groups().get(1).heading());
    assertEquals(List.of("lifeline 'A' in diagram \"Ablauf\"", "fragment 'tenant' in diagram \"Ablauf\""),
      warning.groups().get(1).shownLines());
    assertEquals(AppTexts.deletionHeading(AppTexts.DELETION_STEREOTYPE_TAGGED_VALUES, 2),
      warning.groups().get(2).heading());
    assertEquals(List.of("class Kunde: TABLENAME=kunde", "lifeline 'A' in diagram \"Ablauf\": TABLENAME=kunde"),
      warning.groups().get(2).shownLines());
  }

  /** Tagged values only go with a stereotype which has keys they match. A stereotype without keys takes none. */
  @Test
  void stereotypeWithoutMatchingKeysTakesNoTaggedValues() {
    konto.taggedValues.set(List.of(new TaggedValue_LIMO("TABLENAME", "konto")));

    DeletionWarning warning = new StereotypeDeletion(model, service).warning();

    assertEquals(AppTexts.STEREOTYPE_DELETION_ALSO, warning.lead());
    assertEquals(2, warning.groups().size());
    new StereotypeDeletion(model, service).perform();
    assertEquals(1, konto.taggedValues.get().size());
  }

  /** A stereotype which nobody has goes without a question. */
  @Test
  void unusedStereotypeNeedsNoWarning() {
    Stereotype_LIMO unused = model.createStereotype("7b2f90c3", "Unused");

    assertNull(new StereotypeDeletion(model, unused).warning());
  }

  /** Nobody has the stereotype afterwards, and the others keep theirs. */
  @Test
  void stereotypeGoesFromEveryUser() {
    new StereotypeDeletion(model, entity).perform();

    assertFalse(model.stereotypes().contains(entity));
    assertNull(kunde.stereotypeId.get());
    assertEquals(service.id(), konto.stereotypeId.get());
    assertEquals(List.of(new TaggedValue_LIMO("color", "red")), kunde.taggedValues.get());
    String source = sequence.source.get();
    assertFalse(source.contains("Entity"), source);
    assertTrue(source.contains("<<Service>> (7b2f90c2)"), source);
    assertFalse(source.contains("TABLENAME=kunde"), source);
    assertTrue(source.contains("color=red"), source);
  }

  /** The whole deletion is one step for undo. */
  @Test
  void undoBringsBackStereotypeAndAllUsers() {
    new StereotypeDeletion(model, entity).perform();

    model.undo();

    assertTrue(model.stereotypes().contains(entity));
    assertEquals(entity.id(), kunde.stereotypeId.get());
    assertTrue(sequence.source.get().contains("<<Entity>> (7b2f90c1)"), sequence.source.get());
    assertEquals(2, kunde.taggedValues.get().size());
    assertTrue(sequence.source.get().contains("TABLENAME=kunde"), sequence.source.get());
  }
}
