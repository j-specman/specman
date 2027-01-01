package classman.diagram.common.render;

import common.changes.ChangeSetColor;
import common.changes.ChangeSetPalette;

import java.awt.Color;

/** The colors of the change sets of the shared palette, for the diagrams of any application which uses it. */
public class PaletteChangeColors implements ChangeColors {

  @Override
  public String strongColorOf(String changeSetName) {
    ChangeSetColor changeSet = ChangeSetPalette.colorOf(changeSetName);
    return changeSet != null ? hex(changeSet.color()) : null;
  }

  @Override
  public String dotColorOf(String changeSetName) {
    ChangeSetColor changeSet = ChangeSetPalette.colorOf(changeSetName);
    return changeSet != null ? hex(changeSet.saturatedColor()) : null;
  }

  @Override
  public String selectionColorOf(String changeSetName) {
    ChangeSetColor changeSet = ChangeSetPalette.colorOf(changeSetName);
    return changeSet != null && changeSet.selectColor() != null ? hex(changeSet.selectColor()) : null;
  }

  private static String hex(Color color) {
    return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
  }
}
