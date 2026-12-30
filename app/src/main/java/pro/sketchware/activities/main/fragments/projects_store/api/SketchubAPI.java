package pro.sketchware.activities.main.fragments.projects_store.api;

import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import pro.sketchware.utility.Network;

public class SketchubAPI {

    private static final String TAG = "SketchubAPI";
    private static final String API_PATH = "api/v3/";
    private static final String GET_PROJECTS_ENDPOINT = "get_project_list.php";

    /** Last raw server response, shown on screen when a list comes back empty. */
    public static volatile String lastResponse = "";

    private final String apiKey;
    private final String baseUrl;
    private final Network network = new Network();
    private final Gson gson = new Gson();

    public SketchubAPI(String apiKey, String siteUrl) {
        this.apiKey = apiKey;
        this.baseUrl = SketchubConfig.normalize(siteUrl) + API_PATH;
    }

    public void getEditorsChoicerProjects(int pageNumber, Consumer<ProjectModel> consumer) {
        getProjects("editor_choice", pageNumber, consumer);
    }

    public void getMostDownloadedProjects(int pageNumber, Consumer<ProjectModel> consumer) {
        // The official Sketchub app only knows "most_liked"; fall back to it if the server returns nothing
        getProjects("most_downloaded", pageNumber, model -> {
            if (model == null || model.getProjects() == null || model.getProjects().isEmpty()) {
                getProjects("most_liked", pageNumber, consumer);
            } else {
                consumer.accept(model);
            }
        });
    }

    public void getRecentProjects(int pageNumber, Consumer<ProjectModel> consumer) {
        getProjects(null, pageNumber, consumer);
    }

    public void getProjects(String scope, int pageNumber, Consumer<ProjectModel> consumer) {
        Map<String, String> formData = new HashMap<>();
        if (apiKey != null && !apiKey.isEmpty() && !"null".equals(apiKey)) formData.put("api_key", apiKey);
        formData.put("page_number", String.valueOf(pageNumber));
        if (scope != null) formData.put("scope", scope);

        network.postForm(baseUrl + GET_PROJECTS_ENDPOINT, null, formData, response -> {
            lastResponse = response == null ? "(yanıt yok)" : response;
            if (response != null && !response.isEmpty()) {
                try {
                    ProjectModel projectModel = gson.fromJson(response, ProjectModel.class);
                    consumer.accept(projectModel);
                } catch (JsonSyntaxException e) {
                    Log.e(TAG, "Failed to parse response", e);
                    consumer.accept(null);
                }
            } else {
                consumer.accept(null);
            }
        });
    }
}
