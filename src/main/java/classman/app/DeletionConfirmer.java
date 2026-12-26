package classman.app;

/** Asks the user whether to delete, after telling what the deletion takes along. */
interface DeletionConfirmer {
  /** @return true if the user wants it deleted anyway */
  boolean confirm(DeletionWarning warning);
}
