package common.file;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** The working copy of a document file: a file beside it with the extension {@value #EXTENSION}, which holds the state
 * which is being worked on until the user saves explicitly. A program which changes the document on its own, like an AI
 * agent, changes the working copy and leaves the document as it is. */
public final class WorkingCopyFiles {
  public static final String EXTENSION = ".wrk";

  private WorkingCopyFiles() {
  }

  public static File workingCopyFor(File documentFile) {
    return new File(documentFile.getAbsolutePath() + EXTENSION);
  }

  public static boolean workingCopyExistsFor(File documentFile) {
    return documentFile != null && workingCopyFor(documentFile).exists();
  }

  public static void deleteWorkingCopyFor(File documentFile) {
    if (documentFile != null) {
      workingCopyFor(documentFile).delete();
    }
  }

  /** Copies the document file into its working copy.
   * @return the time of the last modification of the working copy */
  public static long createWorkingCopyFor(File documentFile) throws IOException {
    if (documentFile == null) {
      return 0;
    }
    File workingCopy = workingCopyFor(documentFile);
    Files.copy(documentFile.toPath(), workingCopy.toPath(), StandardCopyOption.REPLACE_EXISTING);
    return workingCopy.lastModified();
  }
}
