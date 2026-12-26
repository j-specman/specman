package classman.app;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

/** The model files which were opened last, newest first, kept in the preferences of the user between runs. */
class RecentModelFiles {
  static final int MAX_FILES = 10;
  private static final String PREFERENCE_KEY = "recent.model.files";
  private static final String SEPARATOR = ";";

  private final Preferences preferences;
  private final List<Path> files = new ArrayList<>();
  private Runnable whenChanged = () -> { };

  RecentModelFiles(Preferences preferences) {
    this.preferences = preferences;
    String stored = preferences.get(PREFERENCE_KEY, "");
    for (String name : stored.split(SEPARATOR)) {
      if (!name.isBlank()) {
        files.add(Path.of(name));
      }
    }
  }

  /** @param listener is run when the list has changed */
  void whenChanged(Runnable listener) {
    whenChanged = listener;
  }

  /** @return the files in the order of their use, without those which are gone */
  List<Path> existing() {
    return files.stream().filter(Files::exists).toList();
  }

  /** Makes the file the newest, whether it was in the list or not. */
  void add(Path file) {
    Path absolute = file.toAbsolutePath().normalize();
    files.remove(absolute);
    files.add(0, absolute);
    while (files.size() > MAX_FILES) {
      files.remove(files.size() - 1);
    }
    preferences.put(PREFERENCE_KEY, String.join(SEPARATOR, files.stream().map(Path::toString).toList()));
    whenChanged.run();
  }
}
