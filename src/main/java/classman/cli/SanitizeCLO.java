package classman.cli;

import classman.cli.sanitize.ModelFileProblems;
import classman.cli.sanitize.ModelSanitizeResult;
import classman.cli.sanitize.ModelSanitizer;
import common.cli.AbstractCLO;
import common.cli.CLIException;
import common.file.AtomicTextFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import static common.cli.CLIRunner.EXIT_SUCCESS;

/**
 * Headless sanitizer for model files which people or AI agents wrote by hand, see {@link ModelSanitizer} for what it checks
 * and what it corrects. Writes the file as the application would save it.
 * <p>
 * Output (the first line is always one of):
 * <ul>
 *   <li>OK - the file has this form already, nothing was written</li>
 *   <li>SANITIZED - the file was written anew, the changes which are more than its form follow, one in each line</li>
 *   <li>ERROR - on stderr, with what is wrong, each problem with the address of the element: the file is missing, can't be
 *   read, or has problems which nobody can repair without knowing what was meant. It stays as it is.</li>
 * </ul>
 * Exit code 0 = OK or SANITIZED, 1 = ERROR.
 */
public class SanitizeCLO extends AbstractCLO {
  private static final int REQUIRED_ARGUMENT_COUNT = 2;
  private static final int FILENAME_ARGUMENT_INDEX = 1;

  private final File file;

  SanitizeCLO(String[] args) throws CLIException {
    assertThat(args.length >= REQUIRED_ARGUMENT_COUNT, "Usage: classman " + ClassmanCLIOperation.SANITIZE + " <file>");
    this.file = new File(args[FILENAME_ARGUMENT_INDEX]);
  }

  @Override
  protected int run() throws CLIException {
    assertFileExists(file);
    String text = read();
    ModelSanitizeResult result = sanitize(text);
    if (result.text().equals(text)) {
      out.println("OK");
    }
    else {
      write(result.text());
      out.println("SANITIZED");
      printChanges(result.changes());
    }
    return EXIT_SUCCESS;
  }

  private String read() throws CLIException {
    try {
      return Files.readString(file.toPath());
    }
    catch (IOException e) {
      throw error("File can't be read: " + file.getAbsolutePath() + "\n" + e.getMessage());
    }
  }

  private ModelSanitizeResult sanitize(String text) throws CLIException {
    try {
      return new ModelSanitizer().sanitize(text);
    }
    catch (ModelFileProblems e) {
      throw error(describeErrors("Invalid model file " + file.getAbsolutePath(), e.problems()));
    }
  }

  private void write(String text) throws CLIException {
    try {
      AtomicTextFile.write(file.toPath(), text);
    }
    catch (IOException e) {
      throw error("File can't be written: " + file.getAbsolutePath() + "\n" + e.getMessage());
    }
  }

  private void printChanges(List<String> changes) {
    if (changes.isEmpty()) {
      return;
    }
    out.println();
    out.println("Changes (" + changes.size() + "):");
    for (String change : changes) {
      out.println("  " + change);
    }
  }
}
