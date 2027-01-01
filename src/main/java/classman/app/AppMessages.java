package classman.app;

import java.util.Locale;
import java.util.ResourceBundle;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The texts of the application window in one language, from {@code classman/app/classman*.properties}. Placeholders
 * are written as {0}, {1}, ... and replaced as they are, without the quoting rules of MessageFormat, so an apostrophe
 * is a plain character. A language which the application doesn't have is answered in English.
 * <p>
 * The language of the application is the one of the default locale when the first text is asked for, so it has to be
 * set before any window is made.
 */
final class AppMessages {
  private static final String BUNDLE = "classman.app.classman";
  private static final String LANGUAGE_PROPERTY = "classman.language";
  private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\d+)}");
  private static AppMessages current;

  private final ResourceBundle bundle;

  AppMessages(Locale locale) {
    this.bundle = bundleFor(locale);
  }

  /** @return the language of the application, for the parts which bring their own texts, like the diagram editors */
  static Locale locale() {
    return languageOfApplication();
  }

  /** @return the bundle of the language, English if there is none for it */
  static ResourceBundle bundleFor(Locale locale) {
    return ResourceBundle.getBundle(BUNDLE, locale,
      ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
  }

  /** @return the text in the language of the application */
  static String get(String key) {
    return current().text(key);
  }

  /** @return the text in the language of the application, with the arguments in the place of the placeholders */
  static String get(String key, Object... arguments) {
    return current().text(key, arguments);
  }

  private static synchronized AppMessages current() {
    if (current == null) {
      current = new AppMessages(languageOfApplication());
    }
    return current;
  }

  /** @return the language given with {@code -Dclassman.language=de}, else the one of the default locale */
  private static Locale languageOfApplication() {
    String given = System.getProperty(LANGUAGE_PROPERTY);
    return given == null || given.isBlank() ? Locale.getDefault() : Locale.forLanguageTag(given);
  }

  String text(String key) {
    return bundle.containsKey(key) ? bundle.getString(key) : "?" + key;
  }

  String text(String key, Object... arguments) {
    Matcher matcher = PLACEHOLDER.matcher(text(key));
    StringBuilder result = new StringBuilder();
    while (matcher.find()) {
      int index = Integer.parseInt(matcher.group(1));
      String replacement = index < arguments.length ? String.valueOf(arguments[index]) : matcher.group();
      matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
    }
    matcher.appendTail(result);
    return result.toString();
  }
}
