package classman.model.live;

import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The parts of a class, the relations, the links and the settings are changed and taken back like the tree. */
class ClassmanModelLimoDetailsTest {
  private final RecordingListener listener = new RecordingListener();
  private ClassmanModel_LIMO model;
  private Classifier_LIMO kunde;
  private Classifier_LIMO konto;

  /** Kunde and Konto lie directly under the root, the model is built before the listener is added. */
  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(2));
    kunde = model.createClassifier(model.root(), ClassKind_V001.CLASS, "Kunde");
    konto = model.createClassifier(model.root(), ClassKind_V001.CLASS, "Konto");
    model.addListener(listener);
  }

  /** Attributes and methods are told as members of their class, and a removed class takes them with it. */
  @Test
  void members() {
    Attribute_LIMO name = model.createAttribute(kunde, Visibility_V001.PRIVATE, "name", "String");
    Method_LIMO open = model.createMethod(kunde, Visibility_V001.PUBLIC, "eroeffneKonto", "Konto");

    assertEquals(List.of(List.of("ADDED name in Kunde at 0"), List.of("ADDED eroeffneKonto in Kunde at 1")),
      listener.bundles);
    assertEquals(List.of(name), kunde.attributes());
    assertEquals(List.of(open), kunde.methods());
    model.remove(kunde);
    assertNull(model.find(name.id()));
    model.undo();
    assertSame(open, model.find(open.id()));
    assertSame(kunde, name.classifier());
  }

  /** A list of items which equals the old one is no change. */
  @Test
  void infoLists() {
    Method_LIMO method = model.createMethod(kunde, null, "zahle", "boolean");
    model.discardHistory();

    method.parameters.set(List.of(new Info_LIMO("betrag: Integer")));
    method.parameters.set(List.of(new Info_LIMO("betrag: Integer")));

    assertEquals(1, listener.bundles.stream().filter(bundle -> bundle.equals(List.of("CHANGED parameters of zahle"))).count());
    model.undo();
    assertEquals(List.of(), method.parameters.get());
    assertFalse(model.canUndo());
  }

  /** A style which looks the same is no change, one which differs is. */
  @Test
  void style() {
    model.discardHistory();
    ElementStyleModel_V001 yellow = new ElementStyleModel_V001();
    yellow.fill = "#fff2b3";

    kunde.style.set(new ElementStyleModel_V001());
    assertFalse(model.canUndo());
    kunde.style.set(yellow);

    assertTrue(model.canUndo());
    assertEquals("#fff2b3", kunde.style.get().fill);
  }

  /** The stereotype of a class is the ID of one of the profile. */
  @Test
  void stereotypeAssignment() {
    Stereotype_LIMO entity = model.createStereotype("Entity");

    kunde.stereotypeId.set(entity.id());

    assertSame(entity, model.find(kunde.stereotypeId.get()));
    model.undo();
    assertNull(kunde.stereotypeId.get());
  }

  /** A relation is in the model beside the tree, with the IDs of its ends, and can be taken back. */
  @Test
  void relation() {
    Relation_LIMO relation = model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());
    relation.toMultiplicity.set("*");
    relation.toArrow.set(true);

    assertEquals(List.of(relation), model.relations());
    model.removeRelation(relation);
    assertNull(model.find(relation.id()));
    model.undo();
    assertSame(relation, model.find(relation.id()));
    assertEquals("*", relation.toMultiplicity.get());
    assertTrue(relation.toArrow.get());
  }

  /** The link of an association class belongs to the model like a relation. */
  @Test
  void assocLink() {
    Relation_LIMO relation = model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());
    AssocLink_LIMO link = model.createAssocLink(konto.id(), relation.id());

    model.removeAssocLink(link);
    model.undo();

    assertEquals(List.of(link), model.assocLinks());
    assertEquals(konto.id(), link.classId());
  }

  /** The settings start without change tracking, and the model tells when they change. */
  @Test
  void settings() {
    assertFalse(model.settings().changeModeEnabled.get());

    model.settings().changeModeEnabled.set(true);

    assertEquals(List.of(List.of("CHANGED changeModeEnabled of Settings_LIMO")), listener.bundles);
  }
}
