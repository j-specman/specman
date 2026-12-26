package classman.model.v001.io;

import classman.classdiagram.model.v001.Visibility_V001;
import classman.model.v001.ClassmanModel_V001;
import classman.model.v001.builder.ClassBuilder;
import classman.model.v001.builder.ClassmanModelBuilder;
import classman.model.v001.builder.DiagramBuilder;
import classman.model.v001.builder.PackageBuilder;
import classman.model.v001.builder.RelationBuilder;
import classman.model.v001.builder.StereotypeBuilder;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The serializer writes the canonical form of the file, which the hand-written sample is in. */
class ClassmanModelSerializer_V001Test {
  private static final Path SAMPLE = Path.of("src/test/resources/classman/model/v001/sample.clm");

  private static final String CLASS_DIAGRAM = """
    // {"classmanVersion":"0.1","modelType":"ClassDiagramModel_V001"}
    classdiagram "Kundenübersicht" (aaaaaaaa) {
        class Kunde (04de91aa) at(20, 20)
        class Konto (c3d4e5f6) at(220, 20)
        association (e0000001) 04de91aa 1 -> * c3d4e5f6 "besitzt"
    }
    """;
  private static final String SEQUENCE_DIAGRAM = """
    // {"classmanVersion":"0.1","modelType":"SequenceDiagramModel_V001"}
    sequencediagram "Konto eröffnen" (bbbbbbbb) {
        lifeline Sachbearbeiter (11111111) at(40) : Person
        lifeline Konto (22222222) at(220) : Konto type(c3d4e5f6)
        message (a0000001) 11111111 -> 22222222 "eröffnen"
    }
    """;
  private static final String SKETCH_DIAGRAM = """
    // {"classmanVersion":"0.1","modelType":"SketchDiagramModel_V001"}
    sketchdiagram "Anmeldemaske" (cccccccc) {
        box (b1b1b1b1) at(40, 30) size(120, 60) "Anmelden"
    }
    """;

  /** The model of the sample, built with the test builders, is written as the sample is. */
  @Test
  void builtModelAsSample() throws IOException {
    ClassmanModel_V001 model = new ClassmanModelBuilder()
      .name("Bank")
      .changeModeEnabled(false)
      .stereotype(new StereotypeBuilder("Entity", "7b2f90c1").label("Entity").fill("#fff2b3").tagKeys("TABLENAME", "OWNER"))
      .stereotype(new StereotypeBuilder("Service", "7b2f90c2").label("Service").fill("#d6e8ff"))
      .add(new PackageBuilder("Billing", "11110000"))
      .add(new PackageBuilder("Core", "22220000").in("11110000"))
      .add(new ClassBuilder("Kunde", "04de91aa").in("22220000").stereotype("Entity", "7b2f90c1").tag("TABLENAME", "kunde")
        .attribute(Visibility_V001.PRIVATE, "name", "0a0a0a01", "String")
        .method(Visibility_V001.PUBLIC, "eroeffneKonto", "0a0a0a02", "Konto", "titel: String"))
      .add(new ClassBuilder("Konto", "c3d4e5f6").in("22220000").fill("#e0ffe0")
        .attribute(null, "nummer", "0a0a0a03", "String", "Pflicht", "10"))
      .add(ClassBuilder.interfaceNamed("Zahlbar", "d4e5f6a7").in("11110000")
        .method(Visibility_V001.PUBLIC, "zahle", null, "boolean", "betrag: \"Map<A, B>\""))
      .add(ClassBuilder.enumNamed("Status", "e5f6a7b8")
        .attribute(null, "OFFEN", "0a0a0a04", null)
        .attribute(null, "GESCHLOSSEN", "0a0a0a05", null))
      .add(RelationBuilder.association("e0000001", "04de91aa", "c3d4e5f6").from("1").to("*").arrowToTarget().label("besitzt"))
      .add(RelationBuilder.implementsRelation("e0000002", "c3d4e5f6", "d4e5f6a7"))
      .add(RelationBuilder.dependency("e0000003", "04de91aa", "0a0a0a04").label("nutzt"))
      .diagram(new DiagramBuilder("aaaaaaaa", "classdiagram", "Kundenübersicht", CLASS_DIAGRAM).in("22220000"))
      .diagram(new DiagramBuilder("bbbbbbbb", "sequencediagram", "Konto eröffnen", SEQUENCE_DIAGRAM).in("22220000"))
      .diagram(new DiagramBuilder("cccccccc", "sketchdiagram", "Anmeldemaske", SKETCH_DIAGRAM))
      .build();

    String text = new ClassmanModelSerializer_V001().serialize(model);

    assertEquals(sample(), text);
  }

  /** The sample is read and written again without a change. */
  @Test
  void sampleRoundTrip() throws Exception {
    ClassmanModel_V001 model = new ClassmanModelParser_V001().parse(sample());

    assertEquals(sample(), new ClassmanModelSerializer_V001().serialize(model));
  }

  /** Marks of all kinds, names which need quotes, and members with special forms survive a round trip. */
  @Test
  void marksAndQuotesRoundTrip() throws Exception {
    String text = """
      // {"classmanVersion":"0.1","modelType":"ClassmanModel_V001"}
      settings {
      changeSetName=yellow
      }
      === PROFILE ===
      stereotype "in" (7b2f90c3)
      stereotype Plain (7b2f90c4) label "Plain \\"x\\"" style(fill="#ffffff", textcolor="#112233", linecolor="#445566", fontsize=12) {A, B}
      === MODEL ===
      package Neu was(yellow, Alt) (11110000) change(added, yellow)
      class "Alter Kunde" (04de91aa) change(removed, yellow) in 11110000 <<Entity>> was(yellow, Old) (7b2f90c1) change(added, yellow) {TABLENAME=kunde was(yellow, alt), OWNER=x change(added, yellow)} {
      -name was(yellow, vorname) (0a0a0a01) : String was(yellow, Text) [Pflicht change(added, yellow), 10 was(yellow, 12)]
      +kind (0a0a0a02) (hidden)
      ...
      ~"change"("0a0a0a0a") (0a0a0a03) change(added, yellow)
      #zahle(betrag: Integer was(yellow)) : "Map<A, B>" was(yellow)
      }
      class "label" (c3d4e5f6)
      aggregation (e0000008) 04de91aa "0..n x" was(yellow, 1) -> * c3d4e5f6
      extends (e0000009) change(added, yellow) c3d4e5f6 -> 04de91aa "erbt" was(yellow)
      assocclass (a1a1a1a1) change(added, yellow) c3d4e5f6 -- e0000008
      === DIAGRAMS ===
      diagram (dddddddd) change(added, yellow) classdiagram "Neu" was(yellow, Alt) in 11110000 `
      // {"classmanVersion":"0.1","modelType":"ClassDiagramModel_V001"}
      classdiagram "Neu" (dddddddd) {
      }
      `
      === APPENDIX ===
      """;

    ClassmanModel_V001 model = new ClassmanModelParser_V001().parse(text);

    assertEquals(text, new ClassmanModelSerializer_V001().serialize(model));
  }

  private static String sample() throws IOException {
    return Files.readString(SAMPLE).replace("\r\n", "\n");
  }
}
