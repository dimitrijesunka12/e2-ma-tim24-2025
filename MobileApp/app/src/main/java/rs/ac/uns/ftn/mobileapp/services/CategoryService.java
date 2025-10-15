package rs.ac.uns.ftn.mobileapp.services;

import android.content.Context;

import java.util.List;

import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.repositories.CategoryRepository;

/**
 * Service layer for Category-related business logic.
 * This layer sits between UI (Fragments/Activities) and Repository (Database).
 */
public class CategoryService {
    private CategoryRepository categoryRepository;

    public CategoryService(Context context) {
        this.categoryRepository = new CategoryRepository(context);
    }

    /**
     * Create a new category
     * @param category Category to create
     * @return ID of created category, or -1 if failed
     */
    public long createCategory(Category category) {
        // Business logic: Validate before creating
        if (category.getName() == null || category.getName().trim().isEmpty()) {
            return -1; // Invalid name
        }

        if (!isColorAvailable(category.getColour(), null)) {
            return -1; // Color already used
        }

        return categoryRepository.insert(category);
    }

    /**
     * Update an existing category
     * @param category Category to update
     * @return Number of rows affected
     */
    public int updateCategory(Category category) {
        // Business logic: Validate before updating
        if (category.getName() == null || category.getName().trim().isEmpty()) {
            return 0; // Invalid name
        }

        if (!isColorAvailable(category.getColour(), category.getId())) {
            return 0; // Color already used by another category
        }

        return categoryRepository.update(category);
    }

    /**
     * Delete a category
     * @param id Category ID to delete
     * @return Number of rows deleted
     */
    public int deleteCategory(int id) {
        // Future: Add logic to check if category has tasks before deleting
        return categoryRepository.delete(id);
    }

    /**
     * Get all categories
     * @return List of all categories
     */
    public List<Category> getAllCategories() {
        return categoryRepository.getAll();
    }

    /**
     * Get category by ID
     * @param id Category ID
     * @return Category or null if not found
     */
    public Category getCategoryById(int id) {
        return categoryRepository.getById(id);
    }

    /**
     * Check if a color is available (not used by another category)
     * @param color Color to check (hex format)
     * @param excludeCategoryId Category ID to exclude from check (for updates)
     * @return true if color is available, false otherwise
     */
    public boolean isColorAvailable(String color, Integer excludeCategoryId) {
        List<Category> categories = categoryRepository.getAll();

        for (Category category : categories) {
            // Skip the category we're excluding (when updating)
            if (excludeCategoryId != null && category.getId() == excludeCategoryId) {
                continue;
            }

            // Check if color is already used
            if (category.getColour().equalsIgnoreCase(color)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Get count of categories
     * @return Number of categories
     */
    public int getCategoryCount() {
        return categoryRepository.getAll().size();
    }
}
