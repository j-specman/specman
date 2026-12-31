package specman.menubar;

import common.changes.DotIcon;
import specman.ChangeSet;

public class ChangeSetDotIcon extends DotIcon {
  public ChangeSetDotIcon(ChangeSet changeSet) {
    super(changeSet.menuColor());
  }
}
