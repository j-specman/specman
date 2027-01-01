package classman.app;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The texts of the application window exist in English and in German, with the same keys and the same placeholders. */
class AppMessagesTest {
  private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\d+}");

  private static ResourceBundle bundle(Locale locale) {
    return AppMessages.bundleFor(locale);
  }

  private static Set<String> placeholdersOf(String text) {
    Set<String> found = new TreeSet<>();
    Matcher matcher = PLACEHOLDER.matcher(text);
    while (matcher.find()) {
      found.add(matcher.group());
    }
    return found;
  }

  /** Whatever the English bundle has, the German one has, and nothing more. */
  @Test
  void bothLanguagesHaveTheSameKeys() {
    assertEquals(new TreeSet<>(bundle(Locale.ENGLISH).keySet()), new TreeSet<>(bundle(Locale.GERMAN).keySet()));
  }

  /** A text has the same arguments in both languages, or a translation would leave one out. */
  @Test
  void bothLanguagesHaveTheSamePlaceholders() {
    for (String key : bundle(Locale.ENGLISH).keySet()) {
      assertEquals(placeholdersOf(bundle(Locale.ENGLISH).getString(key)), placeholdersOf(bundle(Locale.GERMAN).getString(key)), key);
    }
  }

  /** No text is empty: an empty one would show nothing where the user expects a word. */
  @Test
  void noTextIsEmpty() {
    for (Locale locale : new Locale[] {Locale.ENGLISH, Locale.GERMAN}) {
      for (String key : bundle(locale).keySet()) {
        assertFalse(bundle(locale).getString(key).isBlank(), locale + " " + key);
      }
    }
  }

  /** A language which the application doesn't have is answered in English. */
  @Test
  void otherLanguageFallsBackToEnglish() {
    assertEquals("Undo", new AppMessages(Locale.FRENCH).text("undo"));
    assertEquals("Rückgängig", new AppMessages(Locale.GERMAN).text("undo"));
  }

  /** The arguments stand where the placeholders are, in any language. */
  @Test
  void argumentsReplacePlaceholders() {
    assertEquals("Delete class \"Customer\"?", new AppMessages(Locale.ENGLISH).text("deletion.question", "class", "Customer"));
    assertEquals("Klasse „Kunde“ löschen?", new AppMessages(Locale.GERMAN).text("deletion.question", "Klasse", "Kunde"));
    assertEquals("and 3 more", new AppMessages(Locale.ENGLISH).text("deletion.more", 3));
  }

  /** A key which the bundle doesn't have shows up as the key with a question mark, so that it is seen and not lost. */
  @Test
  void missingKeyShowsItself() {
    assertEquals("?no.such.key", new AppMessages(Locale.ENGLISH).text("no.such.key"));
  }

  /** Every text of {@link AppTexts} has its key in the bundle. */
  @Test
  void everyAppTextIsFound() throws IllegalAccessException {
    for (Field field : AppTexts.class.getDeclaredFields()) {
      if (Modifier.isStatic(field.getModifiers()) && field.getType() == String.class) {
        field.setAccessible(true);
        String value = (String) field.get(null);
        assertTrue(value != null && !value.startsWith("?"), field.getName() + ": " + value);
      }
    }
  }
}
