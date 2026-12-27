package common.cli;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.stream.Collectors;

/** What the applications share when they are called with an option on the command line: telling such a call from the
 * start of the window, running the operation, and turning what is wrong into a message and an exit state. */
public final class CLIRunner {
  public static final int EXIT_SUCCESS = 0;
  public static final int EXIT_ERROR = 1;

  private static final String OPTION_PREFIX = "--";

  private CLIRunner() {
    /* This utility class should not be instantiated */
  }

  /** @return true if the first argument is an option like {@code --sanitize}. Files and links to open have no such prefix. */
  public static boolean startsWithOption(String[] args) {
    return args.length > 0 && args[0].startsWith(OPTION_PREFIX);
  }

  /** Executes the operation which the arguments ask for and ends the JVM with the exit state. */
  public static void run(String[] args, CLOFactory operations) {
    forceImmediateExit(execute(args, operations));
  }

  /** Like {@link #run}, but returns the exit state instead of terminating the JVM. This is the seam for headless tests. */
  public static int execute(String[] args, CLOFactory operations) {
    try {
      System.setProperty("java.awt.headless", "true");
      return operations.create(args).execute();
    }
    catch (CLIException clix) {
      printError(clix);
      return EXIT_ERROR;
    }
  }

  /** @return the operation which the first argument names, null if there is none */
  public static <E extends Enum<E> & CLIOperationName> E operationOf(Class<E> operations, String[] args) {
    if (args.length > 0) {
      for (E operation : operations.getEnumConstants()) {
        if (operation.getOperationName().equalsIgnoreCase(args[0])) {
          return operation;
        }
      }
    }
    return null;
  }

  /** @return the names of all operations, separated by commas, for messages */
  public static <E extends Enum<E> & CLIOperationName> String validOptions(Class<E> operations) {
    return Arrays.stream(operations.getEnumConstants()).map(CLIOperationName::getOperationName)
      .collect(Collectors.joining(", "));
  }

  /** @return the message for a first argument which is no operation of the application */
  public static <E extends Enum<E> & CLIOperationName> String unknownOptionMessage(Class<E> operations, String[] args) {
    String option = args.length > 0 ? args[0] : "";
    return "Unknown option: " + option + ". Valid options: " + validOptions(operations);
  }

  /** Writes UTF-8 encoded on all platforms like {@code AbstractCLO.out}, because the messages quote texts of the file.
   * The stream is looked up on each call, so that a replaced {@code System.err} is respected. */
  private static void printError(CLIException clix) {
    PrintStream err = new PrintStream(System.err, false, StandardCharsets.UTF_8);
    err.println("ERROR");
    err.println(clix.getMessage());
    err.flush();
  }

  /** Force JVM shutdown: The CLI operation might have called SwingUtilities.invokeAndWait()
   * internally which starts a non-daemon AWT event dispatcher thread in the background.
   * Without System.exit() the EDT may keep the JVM alive for a second after the operation
   * has finished its job, and this is of no use in CLI mode. */
  private static void forceImmediateExit(int exitState) {
    System.exit(exitState);
  }
}
