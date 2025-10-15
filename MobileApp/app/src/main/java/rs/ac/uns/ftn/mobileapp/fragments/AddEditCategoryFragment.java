package rs.ac.uns.ftn.mobileapp.fragments;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.activities.CategoryManagementActivity;
import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.services.CategoryService;

public class AddEditCategoryFragment extends Fragment {

    private static final String ARG_CATEGORY = "category";

    // Predefined colors (hex values)
    private static final String[] COLORS = {
            "#FF5252",  // Red
            "#4CAF50",  // Green
            "#2196F3",  // Blue
            "#FFC107",  // Yellow
            "#9C27B0"   // Purple
    };

    private EditText editCategoryName;
    private TextView errorMessage;
    private View selectedColorPreview;
    private Button btnSave, btnCancel, btnDelete;
    private TextView title;

    private CategoryService categoryService;
    private Category categoryToEdit;
    private String selectedColor;

    public static AddEditCategoryFragment newInstance(Category category) {
        AddEditCategoryFragment fragment = new AddEditCategoryFragment();
        Bundle args = new Bundle();
        if (category != null) {
            args.putSerializable(ARG_CATEGORY, category);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_edit_category, container, false);

        // Initialize views
        editCategoryName = view.findViewById(R.id.edit_category_name);
        errorMessage = view.findViewById(R.id.error_message);
        selectedColorPreview = view.findViewById(R.id.selected_color_preview);
        btnSave = view.findViewById(R.id.btn_save);
        btnCancel = view.findViewById(R.id.btn_cancel);
        btnDelete = view.findViewById(R.id.btn_delete);
        title = view.findViewById(R.id.title);

        categoryService = new CategoryService(getContext());

        // Check if we're editing or creating
        if (getArguments() != null) {
            categoryToEdit = (Category) getArguments().getSerializable(ARG_CATEGORY);
        }

        if (categoryToEdit != null) {
            // Edit mode
            title.setText("Edit Category");
            editCategoryName.setText(categoryToEdit.getName());
            selectedColor = categoryToEdit.getColour();
            updateSelectedColorPreview();
            btnDelete.setVisibility(View.VISIBLE);
        } else {
            // Create mode
            title.setText("Add Category");
            selectedColor = COLORS[0]; // Default to first color
            updateSelectedColorPreview();
        }

        // Set up color option clicks
        setupColorOptions(view);

        // Set up buttons
        btnSave.setOnClickListener(v -> saveCategory());
        btnCancel.setOnClickListener(v -> goBack());
        btnDelete.setOnClickListener(v -> deleteCategory());

        return view;
    }

    private void setupColorOptions(View view) {
        int[] colorOptionIds = {
                R.id.color_option_1,
                R.id.color_option_2,
                R.id.color_option_3,
                R.id.color_option_4,
                R.id.color_option_5
        };

        for (int i = 0; i < colorOptionIds.length; i++) {
            View colorOption = view.findViewById(colorOptionIds[i]);
            String color = COLORS[i];
            colorOption.setOnClickListener(v -> {
                selectedColor = color;
                updateSelectedColorPreview();
                errorMessage.setVisibility(View.GONE);
            });
        }
    }

    private void updateSelectedColorPreview() {
        GradientDrawable drawable = (GradientDrawable) selectedColorPreview.getBackground();
        drawable.setColor(Color.parseColor(selectedColor));
    }

    private void saveCategory() {
        String name = editCategoryName.getText().toString().trim();

        // Validation
        if (name.isEmpty()) {
            editCategoryName.setError("Category name is required");
            return;
        }

        // Check if color is already used by another category
        if (!isColorAvailable(selectedColor)) {
            errorMessage.setText("This color is already used by another category. Please select a different color.");
            errorMessage.setVisibility(View.VISIBLE);
            return;
        }

        if (categoryToEdit != null) {
            // Update existing category
            categoryToEdit.setName(name);
            categoryToEdit.setColour(selectedColor);
            int result = categoryService.updateCategory(categoryToEdit);
            if (result > 0) {
                Toast.makeText(getContext(), "Category updated", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "Failed to update category", Toast.LENGTH_SHORT).show();
                return;
            }
        } else {
            // Create new category
            Category newCategory = new Category(0, name, selectedColor);
            long id = categoryService.createCategory(newCategory);
            if (id > 0) {
                Toast.makeText(getContext(), "Category created", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "Failed to create category", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        goBack();
    }

    private boolean isColorAvailable(String color) {
        Integer excludeId = categoryToEdit != null ? categoryToEdit.getId() : null;
        return categoryService.isColorAvailable(color, excludeId);
    }

    private void deleteCategory() {
        if (categoryToEdit != null) {
            categoryService.deleteCategory(categoryToEdit.getId());
            Toast.makeText(getContext(), "Category deleted", Toast.LENGTH_SHORT).show();
            goBack();
        }
    }

    private void goBack() {
        ((CategoryManagementActivity) getActivity()).showCategoryList();
    }
}
