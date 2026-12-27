package common.cli;

/** The name which asks for a command line operation, as the first argument of a call, like {@code --sanitize}. Each
 * application has an enum of its operations which implements this. */
public interface CLIOperationName {
  String getOperationName();
}
