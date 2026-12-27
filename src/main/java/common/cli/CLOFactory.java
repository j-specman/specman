package common.cli;

/** Makes the command line operation which the arguments ask for. */
@FunctionalInterface
public interface CLOFactory {
  /** @throws CLIException if the arguments don't name an operation, or the operation can't be made of them */
  AbstractCLO create(String[] args) throws CLIException;
}
