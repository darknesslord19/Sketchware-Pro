package pro.sketchware.activities.main.fragments.projects_store;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import pro.sketchware.BuildConfig;
import pro.sketchware.activities.main.fragments.projects_store.adapters.StoreProjectsAdapter;
import pro.sketchware.activities.main.fragments.projects_store.api.ProjectModel;
import pro.sketchware.activities.main.fragments.projects_store.api.SketchubAPI;
import pro.sketchware.activities.main.fragments.projects_store.api.SketchubConfig;

/**
 * Sitenin "Tüm uygulamalar" sayfası 20 uygulamada bittiği için, Sketchub'ın liste sunucusundan
 * sayfa sayfa yükleyen ek liste. Aşağı kaydırdıkça sonraki sayfa gelir.
 */
public class StoreMoreActivity extends BaseAppCompatActivity {
    private static final String[] SCOPE_VALUES = {null, "most_liked", "trending", "editor_choice"};
    private static final String[] SCOPE_NAMES = {"Yeni", "Beğenilen", "Trend", "Editörün seçimi"};

    private SketchubAPI api;
    private StoreProjectsAdapter adapter;
    private GridLayoutManager layoutManager;
    private ProgressBar progress;
    private TextView message;
    private MaterialButton retry;

    private int scopeIndex = 0;
    private int page = 0;
    private int totalPages = Integer.MAX_VALUE;
    private boolean loading = false;
    private int generation = 0;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        api = new SketchubAPI(BuildConfig.SKETCHUB_API_KEY, SketchubConfig.getBaseUrl(this));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        setContentView(root);

        TextView title = new TextView(this);
        title.setText("Daha fazla uygulama");
        title.setTextSize(20);
        title.setPadding(dp(16), dp(16), dp(16), dp(8));
        root.addView(title);

        ChipGroup chips = new ChipGroup(this);
        chips.setSingleSelection(true);
        chips.setSelectionRequired(true);
        chips.setPadding(dp(12), 0, dp(12), dp(8));
        for (int i = 0; i < SCOPE_NAMES.length; i++) {
            Chip chip = new Chip(this);
            chip.setText(SCOPE_NAMES[i]);
            chip.setCheckable(true);
            chip.setId(View.generateViewId());
            chip.setTag(i);
            chips.addView(chip);
            if (i == 0) chip.setChecked(true);
        }
        chips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            View chip = group.findViewById(checkedIds.get(0));
            if (chip != null && chip.getTag() instanceof Integer index && index != scopeIndex) {
                scopeIndex = index;
                reset();
            }
        });
        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.addView(chips);
        root.addView(chipScroll);

        FrameLayout body = new FrameLayout(this);
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1f));

        RecyclerView list = new RecyclerView(this);
        layoutManager = new GridLayoutManager(this, 3);
        list.setLayoutManager(layoutManager);
        list.setClipToPadding(false);
        list.setPadding(dp(16), 0, 0, dp(16));
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (layoutManager.findLastVisibleItemPosition() >= layoutManager.getItemCount() - 6) {
                    loadNext();
                }
            }
        });
        body.addView(list, new FrameLayout.LayoutParams(-1, -1));

        progress = new ProgressBar(this);
        body.addView(progress, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));

        LinearLayout errorBox = new LinearLayout(this);
        errorBox.setOrientation(LinearLayout.VERTICAL);
        errorBox.setGravity(Gravity.CENTER);
        errorBox.setPadding(dp(24), dp(24), dp(24), dp(24));
        message = new TextView(this);
        message.setGravity(Gravity.CENTER);
        errorBox.addView(message);
        retry = new MaterialButton(this);
        retry.setText("Tekrar dene");
        retry.setOnClickListener(v -> {
            hideMessage();
            loadNext();
        });
        errorBox.addView(retry, new LinearLayout.LayoutParams(-2, -2));
        errorBox.setVisibility(View.GONE);
        message.setTag(errorBox);
        body.addView(errorBox, new FrameLayout.LayoutParams(-1, -1));

        adapter = new StoreProjectsAdapter(null, this);
        list.setAdapter(adapter);
        loadNext();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void reset() {
        generation++;
        page = 0;
        totalPages = Integer.MAX_VALUE;
        loading = false;
        adapter.clear();
        hideMessage();
        loadNext();
    }

    private void showMessage(String text, boolean canRetry) {
        ((View) message.getTag()).setVisibility(View.VISIBLE);
        message.setText(text);
        retry.setVisibility(canRetry ? View.VISIBLE : View.GONE);
    }

    private void hideMessage() {
        ((View) message.getTag()).setVisibility(View.GONE);
    }

    private void loadNext() {
        if (loading || page >= totalPages) return;
        loading = true;
        progress.setVisibility(View.VISIBLE);
        final int gen = generation;
        final int next = page + 1;
        api.getProjects(SCOPE_VALUES[scopeIndex], next, model -> {
            if (gen != generation || isFinishing() || isDestroyed()) return;
            loading = false;
            progress.setVisibility(View.GONE);

            if (model == null) {
                if (adapter.getItemCount() == 0) {
                    showMessage("Liste alınamadı. Sunucu yanıt vermedi ya da erişim anahtarı istiyor olabilir.", true);
                }
                return;
            }
            var projects = model.getProjects();
            if (projects == null || projects.isEmpty()) {
                totalPages = page;
                if (adapter.getItemCount() == 0) {
                    String raw = SketchubAPI.lastResponse;
                    if (raw.length() > 300) raw = raw.substring(0, 300);
                    showMessage("Bu listede uygulama yok.\n\nSunucu yanıtı:\n" + raw, true);
                }
                return;
            }
            page = next;
            try {
                totalPages = Integer.parseInt(model.getTotalPages().trim());
            } catch (Exception e) {
                totalPages = Integer.MAX_VALUE;
            }
            adapter.addProjects(projects);
            // Ekran dolmadıysa kaydırma olayı gelmez, bir sonraki sayfayı hemen iste
            progress.post(() -> {
                if (layoutManager.findLastVisibleItemPosition() >= layoutManager.getItemCount() - 6) {
                    loadNext();
                }
            });
        });
    }
}
