package classman.app;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The title of the main window tells the file and whether the model has changes which are not saved. */
class WindowTitleTest {
  @Test
  void savedModelHasPlainTitle() {
    assertEquals("bank.clm - Classman 1.0.0", WindowTitle.of("bank.clm", false));
  }

  @Test
  void changedModelHasStar() {
    assertEquals("*bank.clm - Classman 1.0.0", WindowTitle.of("bank.clm", true));
  }

  @Test
  void modelWithoutFileIsUntitled() {
    assertEquals("*Untitled - Classman 1.0.0", WindowTitle.of(null, true));
  }
}
