package classman.app;

import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.live.TaggedValue_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.Metaclass_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What it takes along when a stereotype is made to apply to something narrower: only the elements which the new metaclass
 * doesn't cover lose the stereotype, with the tagged values which belong to it. */
class StereotypeNarrowingTest {
  private static final String SEQUENCE = """
      sequencediagram "Ablauf" (bbbbbbbb) {
          lifeline A (11111111) <<Entity>> (7b2f90c1) {TABLENAME=kunde, color=red}
          fragment (fffffff1) alt <<Entity>> (7b2f90c1) "tenant" { operand { } }
      }""";

  private ClassmanModel_LIMO model;
  private Stereotype_LIMO entity;
  private Classifier_LIMO kunde;
  private Classifier_LIMO zahlbar;
  private Diagram_LIMO sequence;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(5));
    entity = model.createStereotype("7b2f90c1", "Entity");
    entity.tagKeys.set(List.of("TABLENAME"));
    kunde = model.createClassifier(model.root(), ClassKind_V001.CLASS, "Kunde");
    kunde.stereotypeId.set(entity.id());
    kunde.taggedValues.set(List.of(new TaggedValue_LIMO("TABLENAME", "kunde"), new TaggedValue_LIMO("color", "red")));
    zahlbar = model.createClassifier(model.root(), ClassKind_V001.INTERFACE, "Zahlbar");
    zahlbar.stereotypeId.set(entity.id());
    sequence = model.createDiagram(model.root(), "bbbbbbbb", SEQUENCE_KIND, "Ablauf", SEQUENCE);
  }

  /** The warning names those who lose the stereotype and what goes with it, and not those who keep it. */
  @Test
  void warningNamesOnlyThoseWhoLose() {
    DeletionWarning warning = new StereotypeNarrowing(model, entity, Metaclass_V001.INTERFACE).warning();

    assertEquals("Let the stereotype \"Entity\" apply to Interface?", warning.question());
    assertEquals(AppTexts.CHANGE, warning.confirmLabel());
    assertEquals(AppTexts.STEREOTYPE_DELETION_WITH_TAGGED_VALUES, warning.lead());
    assertEquals(List.of("class Kunde"), warning.groups().get(0).shownLines());
    assertEquals(List.of("lifeline 'A' in diagram \"Ablauf\"", "fragment 'tenant' in diagram \"Ablauf\""),
      warning.groups().get(1).shownLines());
    assertEquals(List.of("class Kunde: TABLENAME=kunde", "lifeline 'A' in diagram \"Ablauf\": TABLENAME=kunde"),
      warning.groups().get(2).shownLines());
  }

  /** The heading of the classifiers says what they are: all of one kind, that kind, else classifiers. The kind is the one
   * which the stereotype loses, not the one which it applied to before. */
  @Test
  void headingNamesTheKindOfWhoLoses() {
    assertEquals(AppTexts.deletionHeading("Interfaces", 1), headingOf(Metaclass_V001.CLASS));
    assertEquals(AppTexts.deletionHeading("Classes", 1), headingOf(Metaclass_V001.INTERFACE));
    assertEquals(AppTexts.deletionHeading("Classifiers", 2), headingOf(Metaclass_V001.LIFELINE));
  }

  private String headingOf(Metaclass_V001 appliesTo) {
    return new StereotypeNarrowing(model, entity, appliesTo).warning().groups().get(0).heading();
  }

  /** Nobody loses it if the new metaclass covers every user: a wider one, or the same. */
  @Test
  void noWarningWhereNobodyLoses() {
    assertNull(new StereotypeNarrowing(model, entity, Metaclass_V001.ELEMENT).warning());
    kunde.stereotypeId.set(null);
    zahlbar.stereotypeId.set(null);
    sequence.source.set(SEQUENCE.replace(" <<Entity>> (7b2f90c1)", ""));
    assertNull(new StereotypeNarrowing(model, entity, Metaclass_V001.CLASS).warning());
  }

  @Test
  void narrowedToInterfaceOnlyTheInterfaceKeepsIt() {
    new StereotypeNarrowing(model, entity, Metaclass_V001.INTERFACE).takeStereotypeAway();

    assertNull(kunde.stereotypeId.get());
    assertEquals(entity.id(), zahlbar.stereotypeId.get());
    assertEquals(List.of(new TaggedValue_LIMO("color", "red")), kunde.taggedValues.get());
    String source = sequence.source.get();
    assertFalse(source.contains("Entity"), source);
    assertFalse(source.contains("TABLENAME"), source);
    assertTrue(source.contains("color=red"), source);
  }

  @Test
  void narrowedToLifelineOnlyTheLifelineKeepsIt() {
    new StereotypeNarrowing(model, entity, Metaclass_V001.LIFELINE).takeStereotypeAway();

    assertNull(kunde.stereotypeId.get());
    assertNull(zahlbar.stereotypeId.get());
    String source = sequence.source.get();
    assertTrue(source.contains("lifeline A (11111111) <<Entity>> (7b2f90c1)"), source);
    assertTrue(source.contains("TABLENAME=kunde"), source);
    assertFalse(source.contains("fragment (fffffff1) alt <<Entity>>"), source);
  }

  @Test
  void narrowedToClassifierKeepsTheClassesAndLosesDiagramElements() {
    new StereotypeNarrowing(model, entity, Metaclass_V001.CLASSIFIER).takeStereotypeAway();

    assertEquals(entity.id(), kunde.stereotypeId.get());
    assertEquals(entity.id(), zahlbar.stereotypeId.get());
    assertFalse(sequence.source.get().contains("Entity"), sequence.source.get());
  }
}
