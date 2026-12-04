package headless.steps;

import headless.HeadlessExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import specman.draganddrop.DragSource;
import specman.draganddrop.DraggingLogic;
import specman.draganddrop.GlassPane;
import specman.ops.buttons.CreateCaseStepOpButton;
import specman.ops.buttons.CreateSimpleStepOpButton;
import specman.view.CaseSchrittView;
import specman.view.EinfacherSchrittView;
import specman.view.ZweigSchrittSequenzView;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Point;
import java.awt.Rectangle;

import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that the drag-and-drop drop indicator on the {@link GlassPane} aligns with the actual
 * drop zone regardless of whether the menu bar is embedded in the window title bar (Windows FlatLaf)
 * or placed inside the root pane above the content pane (macOS FlatLaf and other LookAndFeels).
 */
@ExtendWith(HeadlessExtension.class)
class DragIndicatorPositionTest {

  @Test
  void testIndicatorAlignsWithStepTopWhenMenuBarIsNotEmbedded() throws Exception {
    specman.click(CreateSimpleStepOpButton.class);
    EinfacherSchrittView step = specman.findStepByStepID("1", EinfacherSchrittView.class);
    specman.layoutComponents();

    GlassPane glassPane = (GlassPane) specman.getGlassPane();
    int menuHeight = specman.getJMenuBar().getHeight();
    assertTrue(menuHeight > 0, "menu bar must occupy space above the content pane in non-embedded layout");
    assertEquals(0, glassPane.getY(), "glass pane starts at top of root pane when no custom title pane is present");
    assertEquals(menuHeight, SwingUtilities.convertPoint(specman.getContentPane(), 0, 0, specman).y);

    JComponent stepPanel = step.getPanel();
    Point stepOrigin = SwingUtilities.convertPoint(stepPanel, 0, 0, specman);
    Point cursorNearTop = new Point(stepOrigin.x + stepPanel.getWidth() / 2, stepOrigin.y + 1);

    new DraggingLogic(specman).onDrag(cursorNearTop, new DragSource.StepCreation(EinfacherSchrittView.class));

    assertTrue(glassPane.isVisible());
    Rectangle indicatorInRoot = SwingUtilities.convertRectangle(glassPane, glassPane.getInsertPosIndicatorBounds(), specman);
    assertEquals(stepOrigin.x, indicatorInRoot.x);
    assertEquals(stepOrigin.y, indicatorInRoot.y);
    assertEquals(stepPanel.getWidth(), indicatorInRoot.width);
  }

  @Test
  void testIndicatorAlignsWithStepBottom() throws Exception {
    specman.click(CreateSimpleStepOpButton.class);
    EinfacherSchrittView step = specman.findStepByStepID("1", EinfacherSchrittView.class);
    specman.layoutComponents();

    JComponent stepPanel = step.getPanel();
    Point stepOrigin = SwingUtilities.convertPoint(stepPanel, 0, 0, specman);
    Point cursorInStep = new Point(stepOrigin.x + stepPanel.getWidth() / 2, stepOrigin.y + stepPanel.getHeight() / 2);

    new DraggingLogic(specman).onDrag(cursorInStep, new DragSource.StepCreation(EinfacherSchrittView.class));

    GlassPane glassPane = (GlassPane) specman.getGlassPane();
    assertTrue(glassPane.isVisible());
    Rectangle indicatorInRoot = SwingUtilities.convertRectangle(glassPane, glassPane.getInsertPosIndicatorBounds(), specman);
    assertEquals(stepOrigin.x, indicatorInRoot.x);
    assertEquals(stepOrigin.y + stepPanel.getHeight() - indicatorInRoot.height, indicatorInRoot.y);
    assertEquals(stepPanel.getWidth(), indicatorInRoot.width);
  }

  @Test
  void testIndicatorAlignsWithCaseBranch() throws Exception {
    specman.click(CreateCaseStepOpButton.class);
    CaseSchrittView caseStep = specman.findStepByStepID("1", CaseSchrittView.class);
    specman.layoutComponents();

    ZweigSchrittSequenzView branch = (ZweigSchrittSequenzView) caseStep.unterSequenzen().get(0);
    Component heading = branch.getUeberschrift();
    Component container = branch.getContainer();
    Point headingOrigin = SwingUtilities.convertPoint(heading, 0, 0, specman);
    Point containerOrigin = SwingUtilities.convertPoint(container, 0, 0, specman);
    Point cursorInHeading = new Point(headingOrigin.x + heading.getWidth() / 2, headingOrigin.y + heading.getHeight() / 2);

    new DraggingLogic(specman).onDrag(cursorInHeading, new DragSource.CaseBranchCreation());

    GlassPane glassPane = (GlassPane) specman.getGlassPane();
    assertTrue(glassPane.isVisible());
    Rectangle indicatorInRoot = SwingUtilities.convertRectangle(glassPane, glassPane.getInsertPosIndicatorBounds(), specman);
    int expectedTopY = headingOrigin.y + branch.dragIndicatorTopOffset();
    int expectedBottomY = containerOrigin.y + container.getHeight();
    assertEquals(containerOrigin.x + container.getWidth() - indicatorInRoot.width, indicatorInRoot.x);
    assertEquals(expectedTopY, indicatorInRoot.y);
    assertEquals(expectedBottomY - expectedTopY, indicatorInRoot.height);
  }

  @Test
  void testIndicatorAlignsWhenGlassPaneHasTitleBarAndInsetOffset() throws Exception {
    specman.click(CreateSimpleStepOpButton.class);
    EinfacherSchrittView step = specman.findStepByStepID("1", EinfacherSchrittView.class);
    specman.layoutComponents();

    // Simulate a RootPaneUI that positions the glass pane below a custom title bar and with horizontal insets
    // (as FlatRootPaneUI does on Windows with custom window decorations).
    GlassPane glassPane = (GlassPane) specman.getGlassPane();
    glassPane.setBounds(7, 30, specman.getWidth() - 7, specman.getHeight() - 30);

    JComponent stepPanel = step.getPanel();
    Point stepOrigin = SwingUtilities.convertPoint(stepPanel, 0, 0, specman);
    Point cursorNearTop = new Point(stepOrigin.x + stepPanel.getWidth() / 2, stepOrigin.y + 1);

    new DraggingLogic(specman).onDrag(cursorNearTop, new DragSource.StepCreation(EinfacherSchrittView.class));

    assertTrue(glassPane.isVisible());
    Rectangle indicatorInRoot = SwingUtilities.convertRectangle(glassPane, glassPane.getInsertPosIndicatorBounds(), specman);
    assertEquals(stepOrigin.x, indicatorInRoot.x);
    assertEquals(stepOrigin.y, indicatorInRoot.y);
    assertEquals(stepPanel.getWidth(), indicatorInRoot.width);
  }
}
