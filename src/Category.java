public class Category {
    private final String categoryName;

    public Category(String name) {
        this.categoryName = name;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String setCategoryName(String category) {
        // Immutable class; return existing value for compatibility
        return this.categoryName;
    }
}
