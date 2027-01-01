package classman.diagram.common.render;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A link is its icon with the name below it. With 10 pixels a character and 20 a line, a name of six letters makes a
 * link of 68 x 62 pixels. */
class LinkLayouterTest {
  private static final String DIAGRAM_URL = "classman://#bbbbbbbb,Kunden";
  private static final ChangeColors YELLOW = changeSet -> "yellow".equals(changeSet) ? "#ffff00" : null;

  private final LinkLayouter layouter = new LinkLayouter(new FixedTextMeasurer(),
    new ChangePalette(YELLOW), TextFont.DEFAULT);

  private LinkModel_V001 diagramLink(String stereotype) {
    LinkModel_V001 link = new LinkModel_V001(0, 0, DIAGRAM_URL);
    link.stereotype = stereotype;
    return link;
  }

  private static <T extends AbstractSceneElement> List<T> all(LinkBoxLayout layout, Class<T> type) {
    return layout.placedAt(0, 0).stream().filter(type::isInstance).map(type::cast).toList();
  }

  private List<String> nameLines(LinkModel_V001 link) {
    return all(layouter.layout(link), SceneText.class).stream().map(text -> text.text).toList();
  }

  /** The icon of a link to a diagram is the one of the kind which the built-in stereotype names. */
  @Test
  void builtInStereotypeGivesKindIcon() {
    assertSame(DiagramKindIcons.ofLink("sequencediagram"),
      all(layouter.layout(diagramLink("sequencediagram")), SceneVectorImage.class).get(0).image);
    assertFalse(DiagramKindIcons.ofLink("sequencediagram") == DiagramKindIcons.ofLink("classdiagram"));
    assertFalse(DiagramKindIcons.ofLink("sketchdiagram") == DiagramKindIcons.ofLink("classdiagram"));
  }

  /** A link to a diagram which the model does not have shows the problem icon, whatever its stereotype says. */
  @Test
  void linkToMissingDiagramShowsProblemIcon() {
    LinkLayouter checking = new LinkLayouter(new FixedTextMeasurer(), new ChangePalette(YELLOW), TextFont.DEFAULT,
      id -> false);

    assertSame(ProblemIcon.get(), all(checking.layout(diagramLink("classdiagram")), SceneVectorImage.class).get(0).image);
  }

  /** A link to a diagram which the model has, and a link to anything else, keep their icons. */
  @Test
  void goodAndForeignLinksKeepTheirIcons() {
    LinkLayouter checking = new LinkLayouter(new FixedTextMeasurer(), new ChangePalette(YELLOW), TextFont.DEFAULT,
      id -> id.equals("bbbbbbbb"));
    LinkModel_V001 foreign = new LinkModel_V001(0, 0, "http://example.org");

    assertSame(DiagramKindIcons.ofLink("classdiagram"),
      all(checking.layout(diagramLink("classdiagram")), SceneVectorImage.class).get(0).image);
    assertSame(DiagramKindIcons.ofLink(null), all(checking.layout(foreign), SceneVectorImage.class).get(0).image);
  }

  /** Without a stereotype, and with one which isn't built in, the link has the neutral icon. */
  @Test
  void otherLinksHaveNeutralIcon() {
    assertSame(DiagramKindIcons.ofLink(null),
      all(layouter.layout(diagramLink(null)), SceneVectorImage.class).get(0).image);
    assertSame(DiagramKindIcons.ofLink(null),
      all(layouter.layout(diagramLink("Wiki")), SceneVectorImage.class).get(0).image);
    assertNotNull(DiagramKindIcons.ofLink("Wiki"));
  }

  /** A link to a diagram shows the name in its URL, or a name of its own if it has one. */
  @Test
  void diagramLinkShowsNameOfUrl() {
    LinkModel_V001 renamed = diagramLink("classdiagram");
    renamed.name = "Mein Name";

    assertEquals(List.of("Kunden"), nameLines(diagramLink("classdiagram")));
    assertEquals(List.of("Mein Name"), nameLines(renamed));
  }

  /** Any other link shows its own name, or its URL if it has none. */
  @Test
  void otherLinkShowsOwnNameOrUrl() {
    LinkModel_V001 named = new LinkModel_V001(0, 0, "http://example.org");
    named.name = "Example";
    LinkModel_V001 unnamed = new LinkModel_V001(0, 0, "http://a.org");

    assertEquals(List.of("Example"), nameLines(named));
    assertEquals(List.of("http://a.org"), nameLines(unnamed));
  }

  /** The URL of a link without a name is cut off with an ellipsis where it doesn't fit. */
  @Test
  void longUrlIsCutOff() {
    List<String> lines = nameLines(new LinkModel_V001(0, 0, "http://example.org/a/very/long/path"));

    assertEquals(1, lines.size());
    assertTrue(lines.get(0).startsWith("http://exam"));
    assertTrue(lines.get(0).endsWith("…"));
  }

  /** The link is as wide as the wider one of the icon and the name, and as high as both with the space around them. */
  @Test
  void sizeIsIconAndName() {
    LinkBoxLayout layout = layouter.layout(diagramLink("classdiagram"));

    assertEquals(68, layout.width, 0.001);
    assertEquals(62, layout.height, 0.001);
  }

  /** A short name leaves the icon the wider part. */
  @Test
  void iconWiderThanShortName() {
    LinkModel_V001 link = new LinkModel_V001(0, 0, "classman://#bbbbbbbb,A");

    assertEquals(40, layouter.layout(link).width, 0.001);
  }

  /** The name is centered below the icon. */
  @Test
  void nameCenteredBelowIcon() {
    LinkBoxLayout layout = layouter.layout(diagramLink("classdiagram"));
    SceneVectorImage icon = all(layout, SceneVectorImage.class).get(0);
    SceneText text = all(layout, SceneText.class).get(0);

    assertEquals(layout.width / 2, text.x, 0.001);
    assertEquals(layout.width / 2, icon.x + icon.width / 2, 0.001);
    assertTrue(text.y - 15 >= icon.y + icon.height);
  }

  /** A name which is wider than 140 pixels is wrapped at spaces. */
  @Test
  void longNameWraps() {
    LinkModel_V001 link = new LinkModel_V001(0, 0, "classman://#bbbbbbbb,aaaa bbbb cccc dddd eeee");

    assertEquals(List.of("aaaa bbbb cccc", "dddd eeee"), nameLines(link));
  }

  /** A name of more than three lines is cut off after the third, which ends with an ellipsis. */
  @Test
  void manyLinesAreCutOff() {
    LinkModel_V001 link = new LinkModel_V001(0, 0,
      "classman://#bbbbbbbb,aaaa bbbb cccc dddd eeee ffff gggg hhhh iiii jjjj kkkk llll");

    List<String> lines = nameLines(link);

    assertEquals(3, lines.size());
    assertTrue(lines.get(2).endsWith("…"));
    assertEquals("aaaa bbbb cccc", lines.get(0));
  }

  /** A word which is wider than a line is cut off with an ellipsis, so the link never grows beyond its width. */
  @Test
  void tooWideWordIsCutOff() {
    LinkModel_V001 link = new LinkModel_V001(0, 0, "classman://#bbbbbbbb," + "w".repeat(40));

    List<String> lines = nameLines(link);

    assertEquals(1, lines.size());
    assertTrue(lines.get(0).endsWith("…"));
    assertTrue(lines.get(0).length() * 10 <= 140);
  }

  /** A link without a mark has nothing which reaches out of its box. */
  @Test
  void plainLinkHasNoMark() {
    LinkBoxLayout layout = layouter.layout(diagramLink("classdiagram"));

    assertEquals(0, layout.outset, 0.001);
    assertTrue(layout.markAt(0, 0).isEmpty());
  }

  /** An added link gets the frame of its change set around it, which reaches out of its box. */
  @Test
  void addedLinkHasFrame() {
    LinkModel_V001 link = diagramLink("classdiagram");
    link.change = new ChangeModel_V001(ChangeType_V001.ADDED, "yellow");

    LinkBoxLayout layout = layouter.layout(link);

    assertEquals(1, layout.markAt(0, 0).size());
    assertEquals("#ffff00", ((SceneRectangle) layout.markAt(0, 0).get(0)).stroke);
    assertTrue(layout.outset > 0);
  }

  /** The frame of an added link shows as wide as the frame of an added class does: a class box covers the inner half of
   * the frame, so what shows is the part outside of the box. A link has no box, so its frame lies outside completely. */
  @Test
  void addedLinkFrameIsAsWideAsTheOneOfAClass() {
    LinkModel_V001 link = diagramLink("classdiagram");
    link.change = new ChangeModel_V001(ChangeType_V001.ADDED, "yellow");

    LinkBoxLayout layout = layouter.layout(link);
    SceneRectangle frame = (SceneRectangle) layout.markAt(0, 0).get(0);

    assertEquals(DiagramStyle.FRAME_REACH, frame.strokeWidth, 0.001);
    assertEquals(-DiagramStyle.FRAME_REACH / 2, frame.x, 0.001);
    assertEquals(-DiagramStyle.FRAME_REACH / 2, frame.y, 0.001);
  }

  /** The shape which an anchor line leaves: the icon and, below it, the name, each with a little air around it. They
   * make one shape from the top to the bottom of the link, narrower than its box where the name is narrower than the
   * name. */
  @Test
  void hullFollowsIconAndName() {
    LinkModel_V001 link = new LinkModel_V001(0, 0, "http://example.org");
    link.name = "A long name of a link";

    LinkBoxLayout layout = layouter.layout(link);
    List<java.awt.geom.Rectangle2D.Double> hull = layout.hullAt(10, 20);

    double margin = DiagramStyle.LINK_PADDING / 2;
    double nameWidth = layout.width - 2 * DiagramStyle.LINK_PADDING;
    assertEquals(2, hull.size());
    assertEquals(DiagramStyle.LINK_ICON_SIZE + 2 * margin, hull.get(0).width, 0.001);
    assertEquals(nameWidth + 2 * margin, hull.get(1).width, 0.001);
    assertEquals(10 + layout.width / 2, hull.get(0).getCenterX(), 0.001);
    assertEquals(20, hull.get(0).y, 0.001);
    assertEquals(hull.get(0).getMaxY(), hull.get(1).y, 0.001);
    assertEquals(20 + layout.height, hull.get(1).getMaxY(), 0.001);
  }

  /** A removed link is struck through and its icon is faded. */
  @Test
  void removedLinkIsStruckAndFaded() {
    LinkModel_V001 link = diagramLink("classdiagram");
    link.change = new ChangeModel_V001(ChangeType_V001.REMOVED, "yellow");

    LinkBoxLayout layout = layouter.layout(link);

    assertEquals(1, all(layout, SceneLine.class).size());
    assertTrue(all(layout, SceneVectorImage.class).get(0).opacity < 1);
  }
}
