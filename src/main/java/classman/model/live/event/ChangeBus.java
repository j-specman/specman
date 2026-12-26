package classman.model.live.event;

import java.util.ArrayList;
import java.util.List;

/**
 * Collects the changes of the model and tells them to the listeners in bundles. While a bundle is held back, by
 * {@link #hold(Runnable)}, the changes pile up and are told together when the outermost hold ends. While a listener is
 * told, the model must not be changed, which {@link #assertNotDelivering()} checks.
 */
public class ChangeBus {
  private final List<ModelListener> listeners = new ArrayList<>();
  private final List<ModelChange> pending = new ArrayList<>();
  private int holdDepth;
  private boolean isDelivering;

  public void addListener(ModelListener listener) {
    listeners.add(listener);
  }

  public void removeListener(ModelListener listener) {
    listeners.remove(listener);
  }

  /** @throws IllegalStateException if a listener is being told, which must not change the model */
  public void assertNotDelivering() {
    if (isDelivering) {
      throw new IllegalStateException("A listener must not change the model while it is told about a change.");
    }
  }

  public void fire(ModelChange change) {
    pending.add(change);
    if (holdDepth == 0) {
      deliver();
    }
  }

  /** Runs the work and tells what it changed in one bundle, after the outermost hold. */
  public void hold(Runnable work) {
    holdDepth++;
    try {
      work.run();
    }
    finally {
      holdDepth--;
    }
    if (holdDepth == 0) {
      deliver();
    }
  }

  /** Runs the work and forgets what it changed, nobody is told. For loading a model into the memory. */
  public void runSilently(Runnable work) {
    int before = pending.size();
    holdDepth++;
    try {
      work.run();
    }
    finally {
      holdDepth--;
      pending.subList(before, pending.size()).clear();
    }
  }

  private void deliver() {
    if (pending.isEmpty()) {
      return;
    }
    List<ModelChange> bundle = List.copyOf(pending);
    pending.clear();
    isDelivering = true;
    try {
      for (ModelListener listener : new ArrayList<>(listeners)) {
        listener.modelChanged(bundle);
      }
    }
    finally {
      isDelivering = false;
    }
  }
}
