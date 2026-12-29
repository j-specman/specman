package classman.app;

import classman.model.live.AbstractElement_LIMO;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.util.List;

/** The stereotypes and packages of the profile which are dragged inside of the application. */
final class ProfileElementTransferable implements Transferable {
  static final DataFlavor FLAVOR = new DataFlavor(List.class, "profile elements");

  private final List<AbstractElement_LIMO> elements;

  ProfileElementTransferable(List<AbstractElement_LIMO> elements) {
    this.elements = List.copyOf(elements);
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
    return elements;
  }
}
