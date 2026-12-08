package com.android.extensions.xr.function;

/**
 * COMPILE-TIME STUB. Never packaged, never loaded — the real class is provided
 * by the Android XR system image at runtime.
 *
 * It exists so R8 can see the single abstract method. androidx.xr creates 26
 * lambdas implementing this interface, and R8 desugars lambdas itself; with the
 * functional interface unresolvable it cannot tell what the SAM is, so it emits
 * classes whose accept() does not match what the compositor calls. The result
 * is AbstractMethodError the first time a spatial-state callback fires, which is
 * immediately, and no -keep rule can fix it because the fault is in desugaring
 * rather than in shrinking.
 *
 * `-dontwarn` is enough for the other extension types: they appear only in
 * signatures. This one is a functional interface, and that is the difference.
 */
public interface Consumer<T> {
    void accept(T t);
}
