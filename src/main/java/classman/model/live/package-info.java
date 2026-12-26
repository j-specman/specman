/**
 * The model in the memory, the single truth which the trees and the editors show. Its core classes carry the suffix
 * {@code _LIMO}, as the plain objects of the file carry {@code _V001}, so that the two kinds of {@code Package} or
 * {@code Classifier} are told apart at a glance. The classes around them, like listeners and edits, have no suffix.
 * <p>
 * Every change goes through the model, is recorded for undo and is told to the listeners in bundles, see
 * {@link classman.model.live.ClassmanModel_LIMO}. The file objects of {@code classman.model.v001} know nothing about this
 * package.
 */
package classman.model.live;
