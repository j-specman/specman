package classman.model.live.io;

import java.util.List;

/** The model file can't become a live model: it says what is wrong, one problem in each line. */
public class ModelLoadException extends Exception {
  private final List<String> problems;

  public ModelLoadException(List<String> problems) {
    super(String.join("\n", problems));
    this.problems = List.copyOf(problems);
  }

  public ModelLoadException(String problem) {
    this(List.of(problem));
  }

  public List<String> problems() {
    return problems;
  }
}
