package classman.diagram.sketchdiagram.model.v001.change;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which configurations of the host the icons of a sketch diagram refer to. */
class SketchStereotypeReferencesTest {
  private static final String SOURCE = """
      sketchdiagram {
          icon (1c0c0c01) at(5, 6) size(24, 24) "calendar"
          box (b1b1b1b1) at(100, 0) size(100, 50) "calendar"
          group {
              icon (1c0c0c02) at(40, 6) size(24, 24) opacity=40 "trash"
              icon (1c0c0c03) change(removed, yellow) at(70, 6) size(24, 24) "calendar"
          }
      }
      """;

  private final SketchStereotypeReferences_V001 references = new SketchStereotypeReferences_V001();

  /** The configurations which icons name, wherever they are; the text of a box is no reference. */
  @Test
  void usedConfigsAreTheNamedOnes() {
    assertEquals(Set.of("calendar", "trash"), references.configsUsedIn(SOURCE));
  }

  /** An icon is known by its place, in the order of the source, also inside of groups and when it is removed. */
  @Test
  void iconsUsingConfigAreNamedByPlace() {
    assertEquals(List.of("icon at (5, 6)", "icon at (70, 6)"), references.usersOf(SOURCE, "calendar"));
    assertEquals(List.of("icon at (40, 6)"), references.describedUsersOf(SOURCE, "trash"));
    assertTrue(references.usersOf(SOURCE, "gone").isEmpty());
  }

  /** A configuration which goes does not take the icons with it: they stay and show that the picture is missing. */
  @Test
  void iconsStayWhenConfigGoes() {
    assertSame(SOURCE, references.withoutConfigs(SOURCE, Set.of("calendar")));
  }

  /** The icons which show the stereotype of the profile with an ID, by their place, for the search which comes later. */
  @Test
  void iconsOfStereotypeWithIdAreFoundByPlace() {
    String source = SOURCE.replace("\"trash\"", "\"trash\" (7b2f90c1)");

    assertEquals(List.of("icon at '(40, 6)'"), references.describedUsersOfId(source, "7b2f90c1"));
    assertTrue(references.describedUsersOfId(source, "99999999").isEmpty());
  }

  @Test
  void sourceWhichCanNotBeReadUsesNothing() {
    assertTrue(references.configsUsedIn("sketchdiagram {").isEmpty());
    assertTrue(references.usersOf("sketchdiagram {", "calendar").isEmpty());
  }
}
