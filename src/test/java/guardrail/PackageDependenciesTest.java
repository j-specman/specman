package guardrail;

import classman.model.v001.builder.ClassmanModelBuilder;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * Guardrail: the layers of Classman and what each package may know. They check the compiled classes of main and test
 * code, so a forbidden dependency is found wherever it hides. The picture:
 * <pre>
 *   classman.app (planned) -> classman.diagram -> classman.model (-> common)
 *   classman.model.v001 (clm file) -> classman.model.v001.shared (shared with all diagrams)
 * </pre>
 */
class PackageDependenciesTest {
  private static JavaClasses classes;

  @BeforeAll
  static void importClasses() {
    classes = new ClassFileImporter().importPackages("classman", "common", "specman");
  }

  /** Classman is meant to leave Specman one day, so nothing in classman.* may refer to specman.*. */
  @Test
  void classmanKnowsNoSpecman() {
    noClasses().that().resideInAPackage("classman..")
      .should().dependOnClassesThat().resideInAPackage("specman..")
      .check(classes);
  }

  /** The neutral code in common.* is shared by Specman and Classman and so knows neither. */
  @Test
  void commonKnowsNeitherSpecmanNorClassman() {
    noClasses().that().resideInAPackage("common..")
      .should().dependOnClassesThat().resideInAnyPackage("specman..", "classman..")
      .check(classes);
  }

  /** The model is the lower layer: the diagrams are views on it and refer to it, never the other way round. */
  @Test
  void modelKnowsNoDiagram() {
    noClasses().that().resideInAPackage("classman.model..")
      .should().dependOnClassesThat().resideInAPackage("classman.diagram..")
      .check(classes);
  }

  /** The model, the live model included, works without Swing and AWT, so that it can be tested without a display. */
  @Test
  void modelKnowsNoSwing() {
    noClasses().that().resideInAPackage("classman.model..")
      .should().dependOnClassesThat().resideInAnyPackage("javax.swing..", "java.awt..")
      .check(classes);
  }

  /** The files and the shared part describe what is stored, the live model is built from them and not the other way round.
   * The one exception is the builder of test models, which also offers to build the live model from what it built. */
  @Test
  void fileModelKnowsNoLiveModel() {
    noClasses().that().resideInAPackage("classman.model.v001..")
      .and().doNotHaveFullyQualifiedName(ClassmanModelBuilder.class.getName())
      .should().dependOnClassesThat().resideInAPackage("classman.model.live..")
      .check(classes);
  }

  /** The application sits on top: the diagrams are used by it and know nothing about it. */
  @Test
  void diagramKnowsNoApp() {
    noClasses().that().resideInAPackage("classman.diagram..")
      .should().dependOnClassesThat().resideInAPackage("classman.app..")
      .check(classes);
  }

  /** The shared part is what the model file and the diagrams have in common, so it must not know the model file. */
  @Test
  void sharedKnowsNoModelFile() {
    noClasses().that().resideInAPackage("classman.model.v001.shared..")
      .should().dependOnClassesThat().resideInAnyPackage("classman.model.v001", "classman.model.v001.io")
      .check(classes);
  }

  /** The parts of Classman below classman.* (model, diagram, later app) don't depend on each other in a circle. */
  @Test
  void classmanPartsHaveNoCycles() {
    slices().matching("classman.(*)..").should().beFreeOfCycles().check(classes);
  }
}
