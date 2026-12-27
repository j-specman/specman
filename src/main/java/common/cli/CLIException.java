package common.cli;

/** What is wrong with a call of a command line operation. The message is what the user gets to read. */
public class CLIException extends RuntimeException {
  public CLIException(String message) {
    super(message);
  }
}
