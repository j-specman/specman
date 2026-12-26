package specman.metatag.stepnumberlabel;

import specman.i18n.Messages;
import specman.view.AbstractSchrittView;
import specman.view.BreakSchrittView;
import specman.view.CatchBereich;
import static common.input.UiInputConventions.isMenuShortcutDown;
import static common.input.UiInputConventions.isPrimaryButton;
import static common.input.UiInputConventions.platformKey;
import static specman.Specman.editor;
import static specman.i18n.Messages.i18n;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;

public class BreakCatchScrollMouseAdapter extends MouseAdapter {
  public static final Cursor SCROLL_CURSOR = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR);

  static BreakCatchScrollMouseAdapter instance = new BreakCatchScrollMouseAdapter();

  public static boolean userWantsToScroll(MouseEvent e) {
    return isMenuShortcutDown(e) && e.getSource() instanceof StepnumberLabel;
  }

  public static String scrollTooltip() {
    return i18n(platformKey("tooltip.stepnumber.scroll", Messages::hasKey));
  }

  @Override
  public void mouseEntered(MouseEvent e) {
    if (userWantsToScroll(e) && stepRefersToOtherStep(e)) {
      setTooltipAndCursor(e, scrollTooltip(), SCROLL_CURSOR);
    }
  }

  private boolean stepRefersToOtherStep(MouseEvent e) {
    return editor().findStep(source(e)).refersToOtherStep();
  }

  @Override
  public void mouseExited(MouseEvent e) {
    setTooltipAndCursor(e, null, Cursor.getDefaultCursor());
  }

  private StepnumberLabel source(MouseEvent e) {
    return (StepnumberLabel) e.getSource();
  }

  @Override
  public void mouseClicked(MouseEvent e) {
    if (isPrimaryButton(e) && userWantsToScroll(e)) {
      StepnumberLabel stepnumberLabel = source(e);
      AbstractSchrittView step = editor().findStep(stepnumberLabel);
      if (step instanceof BreakSchrittView) {
        ((BreakSchrittView) step).scrollToCatch();
      }
      else if (step instanceof CatchBereich) {
        ((CatchBereich) step).scrollToBreak(stepnumberLabel);
      }
    }
  }

  private void setTooltipAndCursor(MouseEvent e, String tooltip, Cursor cursor) {
    StepnumberLabel stepnumberLabel = source(e);
    if (!Objects.equals(stepnumberLabel.getToolTipText(), tooltip)) {
      stepnumberLabel.setToolTipText(tooltip);
      editor().setCursor(cursor);
    }
  }

}
