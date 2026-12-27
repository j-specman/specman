package classman.cli;

import cli.CLICalls;
import cli.CLIResult;

import java.io.File;

/** Test access to the command line interface of Classman: calls it like {@code classman <args>} from a shell, but within
 * the test JVM, and collects what it writes to stdout and stderr. */
public final class ClassmanCLIFT {
  private ClassmanCLIFT() {}

  /** {@code classman --sanitize <file>} */
  public static CLIResult sanitize(File file) {
    return call("--sanitize", file.getAbsolutePath());
  }

  public static CLIResult call(String... args) {
    return CLICalls.callWithInput(ClassmanCLI::execute, "", args);
  }
}
