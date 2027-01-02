package classman.app;

import java.util.List;

/** One choice of the combo box for the language: the language of the computer or one the application has texts in. */
final class LanguageOption {
  static final List<LanguageOption> ALL = List.of(
    new LanguageOption(AppLanguage.SYSTEM, AppTexts.LANGUAGE_SYSTEM),
    new LanguageOption("de", AppTexts.LANGUAGE_DE),
    new LanguageOption("en", AppTexts.LANGUAGE_EN));

  /** {@link AppLanguage#SYSTEM} or the code of the language. */
  final String language;
  private final String label;

  private LanguageOption(String language, String label) {
    this.language = language;
    this.label = label;
  }

  /** @return the choice for the language, "system" for a language which is not offered */
  static LanguageOption of(String language) {
    return ALL.stream().filter(option -> option.language.equals(language)).findFirst().orElse(ALL.get(0));
  }

  @Override
  public String toString() {
    return label;
  }
}
