# All code of this project is on branch -> new-main

# Mobile App - Project Structure

This is an Android mobile application for task management with gamification (XP system).

## Project Architecture

The app follows a **3-tier architecture**:

```
UI Layer (Activities/Fragments)
    ↓
Service Layer (Business Logic)
    ↓
Repository Layer (Database Access)
    ↓
SQLite Database
```

---

## Folder Structure

### `app/src/main/java/rs/ac/uns/ftn/mobileapp/`

#### **activities/**

Contains Activity classes - full screen pages in the app.

- **CategoryManagementActivity** - Container activity that hosts category-related fragments

**What is an Activity?**
An Activity represents a single screen with a user interface. It's the entry point for user interaction.

---

#### **adapters/**

Contains Adapter classes for RecyclerView - these bind data to list items.

- **CategoryAdapter** - Adapts category data to display in RecyclerView list items

**What is an Adapter?**
An Adapter acts as a bridge between data (from database) and the UI (RecyclerView). It creates views for each item in the list.

---

#### **database/**

Contains database-related classes.

- **DatabaseHelper** - Manages SQLite database creation, version upgrades, and table schemas

**What is DatabaseHelper?**
It extends SQLiteOpenHelper to manage the database lifecycle. It creates tables when the app first runs and handles schema changes when the database version increases.

---

#### **enums/**

Contains enum classes - predefined constant values.

- **RepeatUnit** - Day or Week options for repeating tasks
- **TaskDifficulty** - VERY_EASY (1 XP), EASY (3 XP), HARD (7 XP), EXTREMELY_HARD (20 XP)
- **TaskImportance** - NORMAL (1 XP), IMPORTANT (3 XP), EXTREMLY_IMPORTANT (10 XP), SPECIAL (100 XP)

**What are Enums?**
Enums define a set of named constants. They prevent invalid values and make code more readable.

---

#### **fragments/**

Contains Fragment classes - reusable UI components that live inside Activities.

- **CategoryListFragment** - Displays list of all categories with RecyclerView
- **AddEditCategoryFragment** - Form to create or edit a category

**What is a Fragment?**
A Fragment is a modular section of an Activity. It has its own lifecycle and UI. Multiple fragments can exist in one Activity, and they can be swapped dynamically.

---

#### **models/**

Contains data model classes - represent entities in the app.

- **Category** - Represents a category (id, name, colour)
- **Task** - Abstract base class for tasks (contains common fields)
- **OneTimeTask** - Extends Task for single-execution tasks
- **RepeatingTask** - Extends Task for recurring tasks (with interval, dates)

**What are Models?**
Models are Plain Old Java Objects (POJOs) that represent data structures. They match database tables and are passed between layers.

---

#### **repositories/**

Contains Repository classes - handle database CRUD operations.

- **CategoryRepository** - Database operations for categories (insert, update, delete, getAll, getById)
- **TaskRepository** - Database operations for tasks (handles both OneTimeTask and RepeatingTask)

**What is a Repository?**
A Repository encapsulates data access logic. It talks directly to the database and returns model objects. It keeps database code separate from business logic.

---

#### **services/**

Contains Service classes - handle business logic and validation.

- **CategoryService** - Business logic for categories (validation, color uniqueness check)
- **TaskService** - Business logic for tasks (validation, XP calculation)

**What is a Service?**
A Service (not Android Service) contains business rules and validation logic. It sits between UI and Repository, ensuring data is valid before saving to database.

---

### `app/src/main/res/`

#### **drawable/**

Contains drawable resources (shapes, icons, images).

- **circle_shape.xml** - Circle shape used for category color indicators

---

#### **layout/**

Contains XML layout files that define UI structure.

- **activity_main.xml** - Layout for MainActivity (test button)
- **activity_category_management.xml** - Layout for CategoryManagementActivity (fragment container)
- **fragment_category_list.xml** - Layout for category list (RecyclerView + Add button)
- **fragment_add_edit_category.xml** - Layout for category form (name input, color picker, buttons)
- **item_category.xml** - Layout for single category item in RecyclerView (color circle + name + edit button)

---

## Data Flow Example

**Creating a Category:**

1. User clicks "Add Category" in **CategoryListFragment**
2. **CategoryManagementActivity** swaps to **AddEditCategoryFragment**
3. User enters name and selects color, clicks Save
4. **AddEditCategoryFragment** calls **CategoryService.createCategory()**
5. **CategoryService** validates:
   - Name is not empty
   - Color is unique (not used by another category)
6. If valid, **CategoryService** calls **CategoryRepository.insert()**
7. **CategoryRepository** saves to SQLite database
8. Returns to **CategoryListFragment**, which reloads and displays the new category

---

## Database Schema

### **categories** table

- `id` (INTEGER, PRIMARY KEY, AUTOINCREMENT)
- `name` (TEXT, NOT NULL)
- `colour` (TEXT, NOT NULL) - Hex color code (e.g., "#FF5252")

### **tasks** table

- `id` (INTEGER, PRIMARY KEY)
- `category_id` (INTEGER, FOREIGN KEY → categories.id)
- `user_id` (INTEGER)
- `name` (TEXT)
- `description` (TEXT, NULLABLE)
- `difficulty` (TEXT) - Enum name (VERY_EASY, EASY, HARD, EXTREMELY_HARD)
- `importance` (TEXT) - Enum name (NORMAL, IMPORTANT, EXTREMLY_IMPORTANT, SPECIAL)
- `total_xp` (INTEGER) - Calculated from difficulty + importance
- `execution_time` (TEXT) - LocalTime as String
- `is_completed` (INTEGER) - 0 or 1 (boolean)
- `task_type` (TEXT) - "ONE_TIME" or "REPEATING"
- `repeat_interval` (INTEGER, NULLABLE) - For repeating tasks
- `repeat_unit` (TEXT, NULLABLE) - "DAY" or "WEEK"
- `start_date` (TEXT, NULLABLE) - LocalDate as String
- `end_date` (TEXT, NULLABLE) - LocalDate as String

---

## Key Technologies

- **Language**: Java 11
- **Build System**: Gradle 8.13
- **Database**: SQLite (local)
- **Cloud**: Firebase (Auth + Firestore) - configured but not yet used
- **UI Components**: RecyclerView, Fragments, Activities
- **Min SDK**: 30 (Android 11)
- **Target SDK**: 36

---

## Current Features Implemented

✅ Category Management

- Create unlimited categories
- Each category has name + unique color (5 colors available)
- Edit category (name and color)
- Delete category
- Color uniqueness validation (no two categories can have the same color)

🔄 Task Management (Models and Database ready, UI not yet implemented)

- Models: Task, OneTimeTask, RepeatingTask
- Repository and Service layers ready
- Database schema created

---

## How to Build and Run

```bash
# Build the project
./gradlew assembleDebug

# Install on device/emulator
./gradlew installDebug

# Run both
./gradlew installDebug
```

---

## Navigation Flow

```
MainActivity
    ↓ (Click "Manage Categories")
CategoryManagementActivity
    ↓
CategoryListFragment (shows all categories)
    ↓ (Click "Add Category")
AddEditCategoryFragment (create mode)
    ↓ (Save)
CategoryListFragment (refreshed with new category)
    ↓ (Click "Edit" on a category)
AddEditCategoryFragment (edit mode)
```

---

## Notes

- Database version is currently **2**
- When database schema changes, increment `DATABASE_VERSION` in `DatabaseHelper.java`
- All date/time fields are stored as String in ISO format
- Enums are stored as their name() in the database
