package biomegraph.solver;

import com.google.ortools.Loader;

/** Loads OR-Tools' native libraries once per JVM, before any model is built. */
final class OrTools {

    private static boolean loaded;

    private OrTools() {
    }

    static synchronized void ensureLoaded() {
        if (!loaded) {
            Loader.loadNativeLibraries();
            loaded = true;
        }
    }
}
