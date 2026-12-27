package classman.diagram.sequencediagram.model.v001.change;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which configurations of the host the stereotypes of a sequence diagram refer to, and taking them from the
 * lifelines. */
class SequenceStereotypeReferencesTest {
  private static final String SOURCE = """
      sequencediagram {
          lifeline A (aaaaaaaa) <<:Domain_Value>>
          lifeline B (bbbbbbbb) <<Entity>>
          lifeline C (cccccccc) <<:Other>> change(removed, yellow)
          lifeline D (dddddddd) <<:Other>> was(yellow, ":Domain_Value")
          lifeline E (eeeeeeee)
      }
      """;

  private final SequenceStereotypeReferences_V001 references = new SequenceStereotypeReferences_V001();

  @Test
  void usedConfigsAreTheReferencedOnes() {
    assertEquals(Set.of("Domain_Value", "Other"), references.configsUsedIn(SOURCE));
  }

  @Test
  void lifelinesUsingConfigAreNamedInSourceOrder() {
    assertEquals(List.of("A"), references.usersOf(SOURCE, "Domain_Value"));
    assertEquals(List.of("C", "D"), references.usersOf(SOURCE, "Other"));
    assertTrue(references.usersOf(SOURCE, "Gone").isEmpty());
  }

  /** A fragment is named by its text, or by its operator without one. */
  @Test
  void fragmentsUsingConfigAreNamed() {
    String source = """
        sequencediagram {
            lifeline A (aaaaaaaa)
            fragment alt <<:Db>> "tenant" { operand { } }
            fragment opt <<:Db>> { operand { } }
            fragment loop <<Free>> "x" { operand { } }
        }
        """;

    assertEquals(Set.of("Db"), references.configsUsedIn(source));
    assertEquals(List.of("tenant", "opt"), references.usersOf(source, "Db"));
    assertEquals(List.of("fragment 'tenant'", "fragment 'opt'"), references.describedUsersOf(source, "Db"));
    assertFalse(references.withoutConfigs(source, Set.of("Db")).contains(":Db"));
  }

  @Test
  void sourceWhichCanNotBeReadUsesNothing() {
    assertTrue(references.configsUsedIn("sequencediagram {").isEmpty());
    assertTrue(references.usersOf("sequencediagram {", "Other").isEmpty());
  }

  @Test
  void removingConfigTakesStereotypeWithItsMarks() {
    String rewritten = references.withoutConfigs(SOURCE, Set.of("Other"));

    assertFalse(rewritten.contains(":Other"), rewritten);
    assertFalse(rewritten.contains("change(removed"), rewritten);
    assertFalse(rewritten.contains("was("), rewritten);
    assertTrue(rewritten.contains("<<:Domain_Value>>"), rewritten);
    assertTrue(rewritten.contains("<<Entity>>"), rewritten);
  }

  @Test
  void sourceWithoutUseStaysAsItIs() {
    String formatted = "sequencediagram {\n      lifeline A    <<Entity>>\n}";

    assertSame(formatted, references.withoutConfigs(formatted, Set.of("Other")));
  }

  @Test
  void elementWordIsLifeline() {
    assertEquals("lifeline", references.elementWord());
  }

  private static final String PROFILE_SOURCE = """
      sequencediagram {
          lifeline A (aaaaaaaa) <<Entity>> (7b2f90c1) {TABLENAME=kunde, color=red}
          lifeline B (bbbbbbbb) <<Service>> (7b2f90c2) {TABLENAME=other}
          lifeline C (cccccccc)
          fragment (fffffff1) alt <<Entity>> (7b2f90c1) "tenant" { operand { } }
      }
      """;

  /** In a model file the stereotypes name the entries of the profile by ID, which is what is looked for there. */
  @Test
  void usersOfProfileStereotypeAreFoundByItsId() {
    assertEquals(List.of("lifeline 'A'", "fragment 'tenant'"), references.describedUsersOfId(PROFILE_SOURCE, "7b2f90c1"));
    assertTrue(references.describedUsersOfId(PROFILE_SOURCE, "99999999").isEmpty());
    assertTrue(references.describedUsersOfId("sequencediagram {", "7b2f90c1").isEmpty());
  }

  @Test
  void removingProfileStereotypeLeavesTheOthers() {
    String rewritten = references.withoutId(PROFILE_SOURCE, "7b2f90c1", Set.of());

    assertFalse(rewritten.contains("Entity"), rewritten);
    assertTrue(rewritten.contains("<<Service>> (7b2f90c2)"), rewritten);
  }

  /** The tagged values with a key of the stereotype go with it, from the elements which had it and from no others. */
  @Test
  void taggedValuesWithKeysOfTheStereotypeGoWithIt() {
    String rewritten = references.withoutId(PROFILE_SOURCE, "7b2f90c1", Set.of("TABLENAME", "OWNER"));

    assertFalse(rewritten.contains("TABLENAME=kunde"), rewritten);
    assertTrue(rewritten.contains("color=red"), rewritten);
    assertTrue(rewritten.contains("TABLENAME=other"), rewritten);
  }

  @Test
  void taggedValuesWhichGoAreDescribed() {
    assertEquals(List.of("lifeline 'A': TABLENAME=kunde"),
      references.describedTaggedValuesOfId(PROFILE_SOURCE, "7b2f90c1", Set.of("TABLENAME", "OWNER"), ""));
    assertTrue(references.describedTaggedValuesOfId(PROFILE_SOURCE, "7b2f90c1", Set.of(), "").isEmpty());
    assertTrue(references.describedTaggedValuesOfId(PROFILE_SOURCE, "7b2f90c2", Set.of("OWNER"), "").isEmpty());
  }

  @Test
  void sourceWithoutUseOfTheIdStaysAsItIs() {
    assertSame(PROFILE_SOURCE, references.withoutId(PROFILE_SOURCE, "99999999", Set.of("TABLENAME")));
  }
}
