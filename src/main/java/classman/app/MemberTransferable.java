package classman.app;

import classman.model.live.AbstractMember_LIMO;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;

/** The member of a class which is dragged inside of the model tree to another place in its class. */
final class MemberTransferable implements Transferable {
  static final DataFlavor FLAVOR = new DataFlavor(AbstractMember_LIMO.class, "member");

  private final AbstractMember_LIMO member;

  MemberTransferable(AbstractMember_LIMO member) {
    this.member = member;
  }

  @Override
  public DataFlavor[] getTransferDataFlavors() {
    return new DataFlavor[] {FLAVOR};
  }

  @Override
  public boolean isDataFlavorSupported(DataFlavor flavor) {
    return FLAVOR.equals(flavor);
  }

  @Override
  public Object getTransferData(DataFlavor flavor) {
    return member;
  }
}
