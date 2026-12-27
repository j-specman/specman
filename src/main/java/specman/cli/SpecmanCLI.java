package specman.cli;

import common.cli.AbstractCLO;
import common.cli.CLIException;
import common.cli.CLIRunner;

public class SpecmanCLI {

  public static final int EXIT_SUCCESS = CLIRunner.EXIT_SUCCESS;
  public static final int EXIT_ERROR = CLIRunner.EXIT_ERROR;

  private SpecmanCLI() {
    /* This utility class should not be instantiated */
  }

  /** @return true if the first argument is an option like {@code --sanitize}, which makes the call a CLI operation
   * instead of starting the GUI. Files and links to open have no such prefix. */
  public static boolean isCLIInvocation(String[] args) {
    return CLIRunner.startsWithOption(args);
  }

  public static void run(String[] args) {
    CLIRunner.run(args, SpecmanCLI::createOperation);
  }

  /** Executes the CLI operation specified by the arguments and returns the exit state
   * ({@link #EXIT_SUCCESS} or {@link #EXIT_ERROR}) instead of terminating the JVM. {@link #run(String[])}
   * is the production entry point, this method is the seam for headless tests. */
  public static int execute(String[] args) {
    return CLIRunner.execute(args, SpecmanCLI::createOperation);
  }

  private static AbstractCLO createOperation(String[] args) throws CLIException {
    CLIOperation operation = CLIOperation.fromArgs(args);
    if (operation == null) {
      throw new CLIException(CLIRunner.unknownOptionMessage(CLIOperation.class, args));
    }
    return switch (operation) {
      case SANITIZE -> new SanitizeCLO(args);
      case RESOLVE_LINK -> new ResolveLinkCLO(args);
      case VERSION -> new VersionCLO(args);
    };
  }
}
