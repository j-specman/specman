package classman.model.v001.builder;

import org.junit.jupiter.api.Test;

import static classman.model.v001.builder.RelationBuilder.dependency;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The model builder finds the IDs for the names which the relations are written with. */
class ClassmanModelBuilderTest {

  /** A relation written with names ends at the IDs of the elements. */
  @Test
  void namesResolved() {
    ClassBuilder kunde = new ClassBuilder("Kunde");
    ClassBuilder konto = new ClassBuilder("Konto");
    RelationBuilder relation = dependency("Kunde", "Konto");

    new ClassmanModelBuilder().add(kunde).add(konto).add(relation).build();

    assertEquals(kunde.build().id, relation.build().fromId);
    assertEquals(konto.build().id, relation.build().toId);
  }

  /** A name which no element has is reported. */
  @Test
  void unknownName() {
    ClassmanModelBuilder builder = new ClassmanModelBuilder().add(new ClassBuilder("Kunde")).add(dependency("Kunde", "Konto"));

    IllegalStateException problem = assertThrows(IllegalStateException.class, builder::build);

    assertEquals("No element is named \"Konto\".", problem.getMessage());
  }

  /** A name which several elements have is reported with the candidates. */
  @Test
  void ambiguousName() {
    ClassmanModelBuilder builder = new ClassmanModelBuilder()
      .add(new PackageBuilder("Core").add(new ClassBuilder("Konto")))
      .add(new ClassBuilder("Kunde").attribute(null, "Konto", "String"))
      .add(dependency("Kunde", "Konto"));

    IllegalStateException problem = assertThrows(IllegalStateException.class, builder::build);

    assertTrue(problem.getMessage().contains("class Konto, attribute Konto of Kunde"), problem.getMessage());
  }
}
