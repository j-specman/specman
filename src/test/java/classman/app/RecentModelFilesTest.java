package classman.app;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The list of the model files which were opened last. */
class RecentModelFilesTest {
  private static final String NODE = "classman-recent-files-test";

  @TempDir
  Path folder;
  private Preferences preferences;

  @BeforeEach
  void setUp() {
    preferences = Preferences.userRoot().node(NODE);
  }

  @AfterEach
  void tearDown() throws BackingStoreException {
    preferences.removeNode();
  }

  /** The file which was opened last comes first, and a file which is opened again moves to the front. */
  @Test
  void newestFirst() throws IOException {
    RecentModelFiles recent = new RecentModelFiles(preferences);
    Path a = file("a.clm");
    Path b = file("b.clm");

    recent.add(a);
    recent.add(b);
    recent.add(a);

    assertEquals(List.of(a, b), recent.existing());
  }

  /** The list is kept for the next run. */
  @Test
  void remembered() throws IOException {
    Path a = file("a.clm");
    new RecentModelFiles(preferences).add(a);

    assertEquals(List.of(a), new RecentModelFiles(preferences).existing());
  }

  /** Only the last files are kept. */
  @Test
  void limited() throws IOException {
    RecentModelFiles recent = new RecentModelFiles(preferences);
    for (int i = 0; i < RecentModelFiles.MAX_FILES + 3; i++) {
      recent.add(file("model" + i + ".clm"));
    }

    assertEquals(RecentModelFiles.MAX_FILES, recent.existing().size());
    assertEquals(folder.resolve("model" + (RecentModelFiles.MAX_FILES + 2) + ".clm"), recent.existing().get(0));
  }

  /** A file which is gone isn't offered. */
  @Test
  void deletedFileIsLeftOut() throws IOException {
    RecentModelFiles recent = new RecentModelFiles(preferences);
    Path a = file("a.clm");
    Path b = file("b.clm");
    recent.add(a);
    recent.add(b);

    Files.delete(a);

    assertEquals(List.of(b), recent.existing());
  }

  /** Whoever shows the list is told when it changes. */
  @Test
  void listenerIsTold() throws IOException {
    RecentModelFiles recent = new RecentModelFiles(preferences);
    int[] told = {0};
    recent.whenChanged(() -> told[0]++);

    recent.add(file("a.clm"));

    assertEquals(1, told[0]);
  }

  private Path file(String name) throws IOException {
    return Files.writeString(folder.resolve(name), "x").toAbsolutePath().normalize();
  }
}
