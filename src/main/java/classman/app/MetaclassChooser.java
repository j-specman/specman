package classman.app;

import classman.model.v001.shared.Metaclass_V001;

import javax.swing.JComboBox;
import java.awt.event.ItemEvent;

/**
 * The combo box in which the user chooses the metaclass a stereotype applies to. Closed it shows the name of the chosen
 * one, opened it shows the hierarchy of the metaclasses, each indented below the one it belongs to. One is always chosen.
 */
class MetaclassChooser extends JComboBox<Metaclass_V001> {

  MetaclassChooser(Metaclass_V001 start) {
    super(Metaclass_V001.values());
    setMaximumRowCount(Metaclass_V001.values().length);
    setRenderer(new MetaclassItemRenderer());
    setSelectedItem(start);
  }

  /** @return the metaclass which is chosen */
  Metaclass_V001 chosen() {
    return (Metaclass_V001) getSelectedItem();
  }

  /** Chooses the metaclass, which counts as a change if it is another one. */
  void choose(Metaclass_V001 metaclass) {
    setSelectedItem(metaclass);
  }

  /** @param listener is told when the user has chosen another metaclass */
  void whenChanged(Runnable listener) {
    addItemListener(e -> {
      if (e.getStateChange() == ItemEvent.SELECTED) {
        listener.run();
      }
    });
  }
}
