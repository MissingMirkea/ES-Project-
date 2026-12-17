package ro.foodwise.model;

public enum BagCategory {
    BAKERY("Brutărie & patiserie", "bakery"),
    GROCERIES("Alimente & legume", "groceries"),
    MEALS("Mâncare gătită", "meals");

    private final String label;
    private final String image;
    BagCategory(String label, String image) { this.label = label; this.image = image; }
    public String getLabel() { return label; }
    public String getImage() { return "/images/" + image + ".jpg"; }
}
