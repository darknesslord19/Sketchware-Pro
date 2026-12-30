package pro.sketchware.activities.main.fragments.projects_store;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SnapHelper;

import com.google.android.material.transition.MaterialFadeThrough;

import pro.sketchware.BuildConfig;
import pro.sketchware.activities.main.fragments.projects_store.adapters.StorePagerProjectsAdapter;
import pro.sketchware.activities.main.fragments.projects_store.adapters.StoreProjectsAdapter;
import pro.sketchware.activities.main.fragments.projects_store.api.ProjectModel;
import pro.sketchware.activities.main.fragments.projects_store.api.SketchubAPI;
import pro.sketchware.activities.main.fragments.projects_store.api.SketchubConfig;
import pro.sketchware.activities.main.fragments.projects_store.classes.CenterZoomListener;
import pro.sketchware.databinding.FragmentProjectsStoreBinding;
import pro.sketchware.utility.UI;

public class ProjectsStoreFragment extends Fragment {
    private FragmentProjectsStoreBinding binding;
    private SketchubAPI sketchubAPI;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setEnterTransition(new MaterialFadeThrough());
        setReturnTransition(new MaterialFadeThrough());
        setExitTransition(new MaterialFadeThrough());
        setReenterTransition(new MaterialFadeThrough());
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentProjectsStoreBinding.inflate(inflater, container, false);
        sketchubAPI = new SketchubAPI(BuildConfig.SKETCHUB_API_KEY, SketchubConfig.getBaseUrl(inflater.getContext()));
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupRecyclerView(binding.editorsChoiceProjectsRecyclerView);
        fetchData();

        UI.addSystemWindowInsetToPadding(binding.textEditorsChoice, true, false, true, false);
        UI.addSystemWindowInsetToPadding(binding.editorsChoiceProjectsRecyclerView, true, false, true, false);
        UI.addSystemWindowInsetToPadding(binding.textRecent, true, false, true, false);
        UI.addSystemWindowInsetToPadding(binding.recentProjectsRecyclerView, true, false, true, false);
        UI.addSystemWindowInsetToPadding(binding.textMostDownloaded, true, false, true, false);
        UI.addSystemWindowInsetToPadding(binding.mostDownloadedProjectsRecyclerView, true, false, true, true);
        UI.addSystemWindowInsetToMargin(binding.cardWarning, true, false, true, false);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null; // avoid memory leaks
    }

    private void setupRecyclerView(RecyclerView recyclerView) {
        LinearLayoutManager layoutManager = new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false);
        recyclerView.setLayoutManager(layoutManager);

        SnapHelper snapHelper = new LinearSnapHelper();
        snapHelper.attachToRecyclerView(recyclerView);

        recyclerView.addOnScrollListener(new CenterZoomListener());

        recyclerView.setClipToPadding(false);
        recyclerView.setClipChildren(false);

        ViewParent parent = recyclerView.getParent();
        if (parent instanceof ViewGroup) {
            ((ViewGroup) parent).setClipChildren(false);
            ((ViewGroup) parent).setClipToPadding(false);
        }
    }

    /** Called after the store address changed in the drawer. */
    public void reload() {
        if (binding == null || getContext() == null) return;
        sketchubAPI = new SketchubAPI(BuildConfig.SKETCHUB_API_KEY, SketchubConfig.getBaseUrl(requireContext()));
        fetchData();
    }

    private static class Section {
        final RecyclerView recyclerView;
        final boolean pager;
        RecyclerView.Adapter<?> adapter;
        int page = 0;
        int totalPages = 1;
        boolean loading = false;
        int generation = 0;

        Section(RecyclerView recyclerView, boolean pager) {
            this.recyclerView = recyclerView;
            this.pager = pager;
        }
    }

    private interface PageLoader {
        void load(int page, java.util.function.Consumer<ProjectModel> consumer);
    }

    private Section editorsSection;
    private Section recentSection;
    private Section mostDownloadedSection;

    private void fetchData() {
        editorsSection = new Section(binding.editorsChoiceProjectsRecyclerView, true);
        recentSection = new Section(binding.recentProjectsRecyclerView, false);
        mostDownloadedSection = new Section(binding.mostDownloadedProjectsRecyclerView, false);

        setupSection(editorsSection, (page, c) -> sketchubAPI.getEditorsChoicerProjects(page, c));
        setupSection(recentSection, (page, c) -> sketchubAPI.getRecentProjects(page, c));
        setupSection(mostDownloadedSection, (page, c) -> sketchubAPI.getMostDownloadedProjects(page, c));
    }

    private void setupSection(Section section, PageLoader loader) {
        section.generation++;
        section.page = 0;
        section.totalPages = 1;
        section.loading = false;
        section.adapter = null;
        section.recyclerView.setAdapter(null);

        if (section.recyclerView.getTag() == null) {
            section.recyclerView.setTag(Boolean.TRUE);
            section.recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                    var lm = (LinearLayoutManager) rv.getLayoutManager();
                    if (lm == null || section.adapter == null) return;
                    int total = lm.getItemCount();
                    if (total > 0 && lm.findLastVisibleItemPosition() >= total - 3) {
                        loadNextPage(section, loader);
                    }
                }
            });
        }
        loadNextPage(section, loader);
    }

    private void loadNextPage(Section section, PageLoader loader) {
        if (section.loading || section.page >= section.totalPages) return;
        var activity = getActivity();
        if (activity == null) return;

        section.loading = true;
        final int generation = section.generation;
        final int nextPage = section.page + 1;
        loader.load(nextPage, projectModel -> {
            if (binding == null || generation != section.generation) return;
            section.loading = false;
            if (projectModel == null || projectModel.getProjects() == null) return;

            section.page = nextPage;
            try {
                section.totalPages = Math.max(section.totalPages, Integer.parseInt(projectModel.getTotalPages().trim()));
            } catch (Exception e) {
                // Unknown page count: keep going until a page comes back empty
                section.totalPages = projectModel.getProjects().isEmpty() ? section.page : section.page + 1;
            }
            if (projectModel.getProjects().isEmpty()) {
                section.totalPages = section.page;
                return;
            }

            if (section.adapter == null) {
                if (section.pager) {
                    section.adapter = new StorePagerProjectsAdapter(projectModel.getProjects(), activity);
                } else {
                    section.adapter = new StoreProjectsAdapter(projectModel.getProjects(), activity);
                }
                section.recyclerView.setAdapter(section.adapter);
            } else if (section.adapter instanceof StorePagerProjectsAdapter pagerAdapter) {
                pagerAdapter.addProjects(projectModel.getProjects());
            } else if (section.adapter instanceof StoreProjectsAdapter itemsAdapter) {
                itemsAdapter.addProjects(projectModel.getProjects());
            }

            // Short first pages may not fill the screen, so the scroll listener never fires: load one more
            section.recyclerView.post(() -> {
                if (binding == null || generation != section.generation) return;
                var lm = (LinearLayoutManager) section.recyclerView.getLayoutManager();
                if (lm != null && lm.getItemCount() > 0 && lm.findLastVisibleItemPosition() >= lm.getItemCount() - 3) {
                    loadNextPage(section, loader);
                }
            });
        });
    }
}
