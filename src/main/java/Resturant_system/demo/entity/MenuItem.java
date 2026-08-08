package Resturant_system.demo.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "menu_item")
public class MenuItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false)
    private boolean available = true;

    @Column(name = "image_url", length = 255)
    private String imageUrl;

    @Column(name = "preparation_minutes")
    private Integer preparationMinutes = 10;

    protected MenuItem() {
    }

    public MenuItem(
            String name,
            String description,
            BigDecimal price,
            Category category,
            boolean available,
            String imageUrl
    ) {
        this(name, description, price, category, available, imageUrl, 10);
    }

    public MenuItem(
            String name,
            String description,
            BigDecimal price,
            Category category,
            boolean available,
            String imageUrl,
            Integer preparationMinutes
    ) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
        this.available = available;
        this.imageUrl = imageUrl;
        setPreparationMinutes(preparationMinutes);
    }

    public MenuItem(
            String name,
            String description,
            BigDecimal price,
            Category category,
            boolean available
    ) {
        this(name, description, price, category, available, null, 10);
    }

    @PrePersist
    @PreUpdate
    protected void normalizePreparationMinutes() {
        if (preparationMinutes == null || preparationMinutes < 1) preparationMinutes = 10;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public Category getCategory() { return category; }
    public boolean isAvailable() { return available; }
    public String getImageUrl() { return imageUrl; }
    public int getPreparationMinutes() { return preparationMinutes == null || preparationMinutes < 1 ? 10 : preparationMinutes; }

    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public void setCategory(Category category) { this.category = category; }
    public void setAvailable(boolean available) { this.available = available; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public void setPreparationMinutes(Integer preparationMinutes) {
        this.preparationMinutes = preparationMinutes == null || preparationMinutes < 1 ? 10 : Math.min(preparationMinutes, 240);
    }
}
