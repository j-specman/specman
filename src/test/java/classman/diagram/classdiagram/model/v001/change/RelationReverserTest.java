package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.classdiagram.model.v001.AssociationRelationModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RelationReverserTest {
  private static AssociationRelationModel_V001 reversed(String label, double routeLength)
      throws ClassDiagramParseException {
    ClassDiagramModel_V001 model = new ClassDiagramParser_V001().parse("""
        classdiagram {
          class A (aaaaaaaa)
          class B (bbbbbbbb)
          association aaaaaaaa -> bbbbbbbb "owns" %s
        }""".formatted(label));
    AssociationRelationModel_V001 relation = (AssociationRelationModel_V001) model.relations().get(0);
    new RelationReverser_V001().reverse(model, relation, routeLength);
    return relation;
  }

  /** A label in percent is measured from the other end after the reversal, and left and right change sides. */
  @Test
  void labelInPercent() throws ClassDiagramParseException {
    AssociationRelationModel_V001 relation = reversed("at(30%, 12)", 300);

    assertEquals(70, relation.labelPlace.along);
    assertEquals(-12, relation.labelPlace.across);
    assertTrue(relation.labelPlace.isPercent);
  }

  /** A label in units, also one beyond the ends of the line, keeps its distance from the end it was measured from
   * before: it is measured from the other one now, with the length of the line. */
  @Test
  void labelInUnits() throws ClassDiagramParseException {
    AssociationRelationModel_V001 relation = reversed("at(340, 12)", 300);

    assertEquals(-40, relation.labelPlace.along);
    assertEquals(-12, relation.labelPlace.across);
    assertFalse(relation.labelPlace.isPercent);
  }
}
