package classman.cli;

import classman.ClassmanArguments;
import common.cli.AbstractCLO;
import common.cli.CLIException;
import common.cli.CLIRunner;

/** Classman called with an option like {@code --sanitize} on the command line, which does the operation and ends without
 * a window. New operations are added to {@link ClassmanCLIOperation} and made here. */
public final class ClassmanCLI {
  public static final int EXIT_SUCCESS = CLIRunner.EXIT_SUCCESS;
  public static final int EXIT_ERROR = CLIRunner.EXIT_ERROR;

  private ClassmanCLI() {
    /* This utility class should not be instantiated */
  }

  /** @return true if the first argument is an option which asks for an operation instead of the window. The option which
   * names the diagram to show is the one option the window itself takes. */
  public static boolean isCLIInvocation(String[] args) {
    return CLIRunner.startsWithOption(args) && !ClassmanArguments.OPEN_DIAGRAM_OPTION.equals(args[0]);
  }

  /** Executes the operation which the arguments ask for and ends the JVM with the exit state. */
  public static void run(String[] args) {
    CLIRunner.run(args, ClassmanCLI::createOperation);
  }

  /** Executes the operation and returns the exit state instead of terminating the JVM, which is the seam for headless
   * tests. */
  public static int execute(String[] args) {
    return CLIRunner.execute(args, ClassmanCLI::createOperation);
  }

  private static AbstractCLO createOperation(String[] args) throws CLIException {
    ClassmanCLIOperation operation = ClassmanCLIOperation.fromArgs(args);
    if (operation == null) {
      throw new CLIException(CLIRunner.unknownOptionMessage(ClassmanCLIOperation.class, args));
    }
    return switch (operation) {
      case SANITIZE -> new SanitizeCLO(args);
    };
  }
}
