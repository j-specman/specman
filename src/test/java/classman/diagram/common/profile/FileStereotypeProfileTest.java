package classman.diagram.common.profile;

import classman.diagram.classdiagram.model.v001.change.StereotypeReferences_V001;
import classman.diagram.common.render.StereotypeLook;
import classman.model.v001.StereotypeModel_V001;
import classman.model.v001.io.ClmFileExcerpts;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The profile cut out of a model file answers like the one of a live model. */
class FileStereotypeProfileTest {
  private static FileStereotypeProfile profileOfSample() throws Exception {
    String text = Files.readString(Path.of("src/test/resources/classman/model/v001/sample.clm"), StandardCharsets.UTF_8)
      .replace("\r\n", "\n");
    return new FileStereotypeProfile(new ClmFileExcerpts(text).profile());
  }

  /** Name and ID find each other, an unknown one is none. */
  @Test
  void namesAndIds() throws Exception {
    FileStereotypeProfile profile = profileOfSample();

    assertEquals("7b2f90c1", profile.idOf("Entity"));
    assertEquals("Service", profile.nameOf("7b2f90c2"));
    assertNull(profile.idOf("Ghost"));
  }

  /** The look has the label and the fill of the stereotype. */
  @Test
  void look() throws Exception {
    StereotypeLook look = profileOfSample().lookOf("Entity");

    assertEquals("Entity", look.label);
    assertNull(profileOfSample().lookOf("Ghost"));
  }

  private static final String GOOD_SVG =
    "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"16\" height=\"16\"><rect width=\"16\" height=\"16\"/></svg>";

  /** A stereotype with a usable SVG has it as icon, one with an SVG which can't be shown has none, and nothing breaks. */
  @Test
  void iconIsTheSvgIfItCanBeShown() {
    StereotypeModel_V001 good = new StereotypeModel_V001("Good", "7b2f90c1");
    good.iconSvg = GOOD_SVG;
    StereotypeModel_V001 broken = new StereotypeModel_V001("Broken", "7b2f90c2");
    broken.iconSvg = "this is no svg";
    StereotypeModel_V001 plain = new StereotypeModel_V001("Plain", "7b2f90c3");
    FileStereotypeProfile profile = new FileStereotypeProfile(List.of(good, broken, plain));

    assertNotNull(profile.lookOf("Good").icon);
    assertNull(profile.lookOf("Broken").icon);
    assertEquals("", profile.lookOf("Broken").label);
    assertNull(profile.lookOf("Plain").icon);
  }

  /** A stereotype without label has an empty one, so that it shows only its icon. */
  @Test
  void noLabelIsEmptyAndNotTheName() {
    StereotypeModel_V001 iconOnly = new StereotypeModel_V001("IconOnly", "7b2f90c1");
    iconOnly.iconSvg = GOOD_SVG;

    StereotypeLook look = new FileStereotypeProfile(List.of(iconOnly)).lookOf("IconOnly");

    assertEquals("", look.label);
    assertNotNull(look.icon);
  }

  /** The graphic is read once, not at every drawing. */
  @Test
  void iconIsReadOnce() {
    StereotypeModel_V001 good = new StereotypeModel_V001("Good", "7b2f90c1");
    good.iconSvg = GOOD_SVG;
    FileStereotypeProfile profile = new FileStereotypeProfile(List.of(good));

    assertSame(profile.lookOf("Good").icon, profile.lookOf("Good").icon);
  }

  /** The translation works with it like with the live profile. */
  @Test
  void translation() throws Exception {
    StereotypeTranslation translation = new StereotypeTranslation(profileOfSample(), new StereotypeReferences_V001());

    String editor = translation.toEditor("classdiagram {\n  class A (11111111) at(10, 10) <<Entity>> (7b2f90c1)\n}");

    assertTrue(editor.contains("<<:Entity>>"), editor);
  }
}
