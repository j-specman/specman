package specman.cli;

import common.cli.CLIOperationName;
import common.cli.CLIRunner;

public enum CLIOperation implements CLIOperationName {
  SANITIZE("--sanitize"),
  RESOLVE_LINK("--resolve-link"),
  VERSION("--version");

  private final String operationName;

  CLIOperation(String operationName) {
    this.operationName = operationName;
  }

  public static CLIOperation fromArgs(String[] args) {
    return CLIRunner.operationOf(CLIOperation.class, args);
  }

  /**
   * @return the names of all operations, separated by commas, for messages
   */
  public static String validOptions() {
    return CLIRunner.validOptions(CLIOperation.class);
  }

  @Override
  public String getOperationName() {
    return operationName;
  }

  public String toString() {
    return operationName;
  }
}
