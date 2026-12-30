package pro.sketchware.activities.main.fragments.projects_store.api;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

/**
 * Stores the Sketchub address, which the user can change from the main drawer.
 */
public class SketchubConfig {
    public static final String DEFAULT_URL = "https://sketchub.in/";
    private static final String PREFS = "sketchub_config";
    private static final String KEY_URL = "base_url";

    private SketchubConfig() {
    }

    /** Returns the address that ends with "/", e.g. https://sketchub.in/ */
    public static String getBaseUrl(Context context) {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return normalize(sp.getString(KEY_URL, DEFAULT_URL));
    }

    public static void setBaseUrl(Context context, String url) {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_URL, normalize(url)).apply();
    }

    public static void reset(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_URL).apply();
    }

    public static String normalize(String url) {
        if (url == null) return DEFAULT_URL;
        url = url.trim();
        if (url.isEmpty()) return DEFAULT_URL;
        if (!url.contains("://")) url = "https://" + url;
        if (!url.endsWith("/")) url = url + "/";
        return url;
    }

    /** Project page on the web version: https://web.<domain>/p/<id> */
    public static String getProjectWebUrl(Context context, String projectId) {
        Uri uri = Uri.parse(getBaseUrl(context));
        String host = uri.getHost();
        if (host == null) host = "sketchub.in";
        if (host.startsWith("www.")) host = host.substring(4);
        if (!host.startsWith("web.")) host = "web." + host;
        String scheme = uri.getScheme() != null ? uri.getScheme() : "https";
        return scheme + "://" + host + "/p/" + projectId;
    }
}
