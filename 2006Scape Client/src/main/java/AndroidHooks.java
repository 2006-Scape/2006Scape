/**
 * Desktop stub for AndroidHooks so that guarded code compiles cleanly under Maven.
 * In the Android build, this file is replaced by the actual Android implementation.
 */
public final class AndroidHooks {

    private AndroidHooks() {}

    public static boolean isAppInBackground() {
        return false;
    }

    public static int[] getTutorialProgressOrigin() {
        return null;
    }

    public static void decodeImage(Sprite sprite, byte[] abyte0) {}

    public static String getClipBoard() {
        return "";
    }

    public static void takeScreenshot(Game game, boolean sendMessage, String... subfolders) {}

    public static void showErrorScreen(Game game, boolean loadingError, boolean genericLoadingError, boolean rsAlreadyLoaded) {}

    public static void playSound(byte[] buffer, int offset, int length, int level, int delay) {}

    public static void setSoundVolume(int config) {}

    public static String getCacheDir() {
        return "";
    }

    public static void playMidi(String location, int midiVolume) {}

    public static void stopMidi() {}

    public static boolean setMidiVolume(int value) {
        return false;
    }

    public static Object getMusicPlayer() {
        return null;
    }

    public static void pauseMidi() {}

    public static void resumeMidi() {}

    public static void showKeyboard() {}

    public static void hideKeyboard() {}

    public static void drawModernMinimap(Object graphics, int[] minimapPixels, int windowWidth) {}

    public static Object getRenderGraphics(Object screenGraphics) {
        return screenGraphics;
    }

    public static void flip(Object screenGraphics) {}

    public static void loadExternalDexPlugins(java.io.File file, java.util.List<ClientPlugin> plugins, java.util.List<ClientScript> scripts) {}

    public static void showPluginManagerDialog(Game game) {}

    public static void openScriptsFolder() {
        try {
            java.io.File dir = new java.io.File(Signlink.findcachedir(), "scripts");
            if (!dir.exists()) dir.mkdirs();
            java.awt.Desktop.getDesktop().open(dir);
        } catch (Throwable ignored) {}
    }
}
