package rs.ac.uns.ftn.mobileapp.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.activities.CategoryManagementActivity;
import rs.ac.uns.ftn.mobileapp.adapters.CategoryAdapter;
import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.services.CategoryService;

public class CategoryListFragment extends Fragment {

    private RecyclerView recyclerView;
    private CategoryAdapter adapter;
    private CategoryService categoryService;
    private Button btnAddCategory;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_category_list, container, false);

        recyclerView = view.findViewById(R.id.recycler_view_categories);
        btnAddCategory = view.findViewById(R.id.btn_add_category);

        categoryService = new CategoryService(getContext());

        setupRecyclerView();
        loadCategories();

        btnAddCategory.setOnClickListener(v -> {
            // Navigate to AddEditCategoryFragment (create mode)
            AddEditCategoryFragment fragment = AddEditCategoryFragment.newInstance(null);
            ((CategoryManagementActivity) getActivity()).loadFragment(fragment);
        });

        return view;
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new CategoryAdapter(new ArrayList<>(), category -> {
            // Navigate to AddEditCategoryFragment (edit mode)
            AddEditCategoryFragment fragment = AddEditCategoryFragment.newInstance(category);
            ((CategoryManagementActivity) getActivity()).loadFragment(fragment);
        });
        recyclerView.setAdapter(adapter);
    }

    private void loadCategories() {
        List<Category> categories = categoryService.getAllCategories();
        adapter.updateCategories(categories);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Reload categories when returning to this fragment
        loadCategories();
    }
}
