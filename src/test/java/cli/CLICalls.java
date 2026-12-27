package cli;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.function.ToIntFunction;

/** Calls the command line interface of an application like from a shell, but within the test JVM, and collects what it
 * writes to stdout and stderr. */
public final class CLICalls {
  private CLICalls() {}

  /** @param cli runs the operation which the arguments ask for and returns the exit state, like {@code SpecmanCLI::execute} */
  public static CLIResult callWithInput(ToIntFunction<String[]> cli, String stdin, String... args) {
    PrintStream originalOut = System.out;
    PrintStream originalErr = System.err;
    InputStream originalIn = System.in;
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    try {
      System.setOut(new PrintStream(out, true, StandardCharsets.UTF_8));
      System.setErr(new PrintStream(err, true, StandardCharsets.UTF_8));
      System.setIn(new ByteArrayInputStream(stdin.getBytes(StandardCharsets.UTF_8)));
      int exitState = cli.applyAsInt(args);
      return new CLIResult(exitState, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }
    finally {
      System.setOut(originalOut);
      System.setErr(originalErr);
      System.setIn(originalIn);
    }
  }
}
