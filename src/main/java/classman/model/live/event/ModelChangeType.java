package classman.model.live.event;

/** What happened to an element of the model. */
public enum ModelChangeType {
  /** A property of the element has another value. */
  CHANGED,
  /** The element was inserted into a package, or into the profile. */
  ADDED,
  /** The element was taken out of a package, or out of the profile. */
  REMOVED
}
