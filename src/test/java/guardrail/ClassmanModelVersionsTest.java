package guardrail;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Guardrail: all grammars of Classman raise their model version together, even if only one had an incompatible change
 * (decided 2026-12-31). So every root model class (Classman, class diagram, sequence diagram, sketch diagram) has the
 * same versions as the others, and the About dialog needs to name only one of them.
 */
class ClassmanModelVersionsTest {
  private static final Pattern ROOT_MODEL =
    Pattern.compile("(ClassmanModel|ClassDiagramModel|SequenceDiagramModel|SketchDiagramModel)_(V\\d+)");
  private static final Set<String> ROOT_MODEL_NAMES =
    Set.of("ClassmanModel", "ClassDiagramModel", "SequenceDiagramModel", "SketchDiagramModel");

  /** A root model with a version which another lacks, like ClassmanModel_V002 without SketchDiagramModel_V002, fails. */
  @Test
  void rootModelsHaveTheSameVersions() {
    Map<String, Set<String>> versionsByRoot = versionsByRootModel(new ClassFileImporter().importPackages("classman"));

    assertEquals(ROOT_MODEL_NAMES, versionsByRoot.keySet(), "root model classes found");
    Set<String> expected = versionsByRoot.values().iterator().next();
    versionsByRoot.forEach((root, versions) ->
      assertEquals(expected, versions, "versions of " + root + " differ from the other root models: " + versionsByRoot));
  }

  private static Map<String, Set<String>> versionsByRootModel(JavaClasses classes) {
    Map<String, Set<String>> versionsByRoot = new TreeMap<>();
    for (JavaClass javaClass : classes) {
      Matcher root = ROOT_MODEL.matcher(javaClass.getSimpleName());
      if (root.matches()) {
        versionsByRoot.computeIfAbsent(root.group(1), key -> new TreeSet<>()).add(root.group(2));
      }
    }
    return versionsByRoot;
  }
}
