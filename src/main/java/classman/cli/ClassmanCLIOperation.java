package classman.cli;

import common.cli.CLIOperationName;
import common.cli.CLIRunner;

/** The operations which Classman does on the command line instead of opening its window. */
public enum ClassmanCLIOperation implements CLIOperationName {
  SANITIZE("--sanitize");

  private final String operationName;

  ClassmanCLIOperation(String operationName) {
    this.operationName = operationName;
  }

  /** @return the operation which the first argument names, null if there is none */
  public static ClassmanCLIOperation fromArgs(String[] args) {
    return CLIRunner.operationOf(ClassmanCLIOperation.class, args);
  }

  @Override
  public String getOperationName() {
    return operationName;
  }

  @Override
  public String toString() {
    return operationName;
  }
}
