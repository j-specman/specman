package classman.model.v001.builder;

import java.util.concurrent.atomic.AtomicInteger;

/** IDs for the elements whose builder got none: the test doesn't care about them unless it refers to the element. */
final class GeneratedIds {
  private static final AtomicInteger COUNTER = new AtomicInteger();

  private GeneratedIds() {
  }

  static String next() {
    return String.format("fe%06x", COUNTER.incrementAndGet());
  }
}
