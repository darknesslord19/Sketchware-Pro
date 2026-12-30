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

    /** Web store start page: https://web.<domain>/ */
    public static String getWebHome(Context context) {
        Uri uri = Uri.parse(getBaseUrl(context));
        return uri.getScheme() + "://" + webHost(uri) + "/";
    }

    /** True for the configured domain and the known Sketchub domains (old .in and new .com). */
    public static boolean isSketchubHost(Context context, Uri uri) {
        String host = uri.getHost();
        if (host == null || !"https".equals(uri.getScheme())) return false;
        host = host.toLowerCase(java.util.Locale.US);
        if (isDomain(host, "sketchub.in") || isDomain(host, "sketchub.com")) return true;
        String own = Uri.parse(getBaseUrl(context)).getHost();
        if (own == null) return false;
        own = own.toLowerCase(java.util.Locale.US);
        if (own.startsWith("web.") || own.startsWith("www.")) own = own.substring(4);
        return isDomain(host, own);
    }

    private static boolean isDomain(String host, String domain) {
        return host.equals(domain) || host.endsWith("." + domain);
    }

    private static String webHost(Uri uri) {
        String host = uri.getHost();
        if (host == null) host = "sketchub.in";
        if (host.startsWith("www.")) host = host.substring(4);
        if (!host.startsWith("web.")) host = "web." + host;
        return host;
    }

    /** Project page on the web version: https://web.<domain>/p/<id> */
    public static String getProjectWebUrl(Context context, String projectId) {
        Uri uri = Uri.parse(getBaseUrl(context));
        String scheme = uri.getScheme() != null ? uri.getScheme() : "https";
        return scheme + "://" + webHost(uri) + "/p/" + projectId;
    }
}
