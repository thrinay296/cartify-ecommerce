package com.cartify.services;

import com.cartify.dto.Requests.*;
import com.cartify.dto.Views;
import com.cartify.entities.*;
import com.cartify.exceptions.ApiException;
import com.cartify.repositories.*;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.util.*;
import static com.cartify.utils.Values.*;

@Service
@Transactional(readOnly = true)
public class CatalogService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final StockLogRepository logs;
    private final ReviewRepository reviews;
    private final AccountRepository accounts;
    private final EntityManager persistence;

    public CatalogService(ProductRepository products, CategoryRepository categories,
                          StockLogRepository logs, ReviewRepository reviews, AccountRepository accounts, EntityManager persistence) {
        this.products = products;
        this.categories = categories;
        this.logs = logs;
        this.reviews = reviews;
        this.accounts = accounts;
        this.persistence = persistence;
    }

    public Map<String, Object> browse(UUID category, String search, BigDecimal min, BigDecimal max,
                                     String sort, boolean featured, int page, int limit, boolean admin) {
        if (page < 1 || page > 100000 || limit < 1 || limit > 100) throw ApiException.bad("Invalid pagination");
        if ((min != null && min.signum() < 0) || (max != null && max.signum() < 0)
                || (min != null && max != null && min.compareTo(max) > 0)) throw ApiException.bad("Invalid price range");
        if (search != null && search.length() > 120) throw ApiException.bad("Search is too long");

        Specification<Product> filters = (root, query, cb) -> {
            var terms = new ArrayList<jakarta.persistence.criteria.Predicate>();
            if (!admin) terms.add(cb.isTrue(root.get("active")));
            if (featured) terms.add(cb.isTrue(root.get("featured")));
            if (category != null) terms.add(cb.equal(root.get("category").get("id"), category));
            if (min != null) terms.add(cb.ge(root.get("price"), min));
            if (max != null) terms.add(cb.le(root.get("price"), max));
            if (search != null && !search.isBlank()) {
                String pattern = "%" + lower(search).replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
                terms.add(cb.or(cb.like(cb.lower(root.get("name")), pattern, '!'),
                        cb.like(cb.lower(root.get("description")), pattern, '!')));
            }
            return cb.and(terms.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        Sort ordering = switch (sort) {
            case "price_asc" -> Sort.by("price");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price");
            case "rating" -> Sort.by(Sort.Direction.DESC, "rating");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
        Page<Product> result = products.findAll(filters, PageRequest.of(page - 1, limit, ordering.and(Sort.by("id"))));
        return object("products", result.stream().map(Views::product).toList(),
                "total", result.getTotalElements(), "page", page, "pages", result.getTotalPages());
    }

    public Map<String, Object> product(UUID id) { return Views.product(activeProduct(id)); }

    public List<Map<String, Object>> categories(boolean withActiveProducts) {
        var entries = withActiveProducts ? categories.findWithActiveProducts() : categories.findAllByOrderByNameAsc();
        return entries.stream().map(Views::category).toList();
    }

    @Transactional
    public Map<String, Object> saveCategory(UUID id, CategoryInput input) {
        Category value = id == null ? new Category() : category(id);
        if (id == null || input.name() != null) {
            value.name = required(input.name(), "Name");
            value.slug = lower(value.name).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
            if (value.slug.isEmpty()) throw ApiException.bad("Category name must contain a letter or digit from A–Z or 0–9");
        }
        if (input.description() != null) value.description = input.description();
        if (input.image() != null) value.image = image(input.image());
        return Views.category(categories.saveAndFlush(value));
    }

    @Transactional
    public void deleteCategory(UUID id) { categories.delete(category(id)); }

    @Transactional
    public Map<String, Object> saveProduct(UUID id, ProductInput input) {
        Product value = id == null ? new Product() : lockedProduct(id);
        if (id == null || input.name() != null) value.name = required(input.name(), "Name");
        if (id == null || input.category() != null) {
            if (input.category() == null) throw ApiException.bad("Category is required");
            value.category = category(input.category());
        }
        if (id == null && input.price() == null) throw ApiException.bad("Price is required");
        if (input.price() != null) value.price = input.price();
        if (input.description() != null) value.description = input.description();
        value.compareAtPrice = input.compareAtPrice();
        if (input.images() != null) {
            value.images.clear();
            input.images().forEach(url -> value.images.add(image(url)));
        }
        if (input.isFeatured() != null) value.featured = input.isFeatured();
        if (input.isActive() != null) value.active = input.isActive();
        products.save(value);
        if (input.stock() != null) changeStock(value, input.stock() - value.stock,
                id == null ? "initial-stock" : "manual-adjustment");
        products.flush();
        return Views.product(value);
    }

    @Transactional
    public void deactivate(UUID id) { lockedProduct(id).active = false; }

    public List<Map<String, Object>> stockLog(UUID id) {
        if (!products.existsById(id)) throw ApiException.missing("Product");
        return logs.findByProductIdOrderByCreatedAtDesc(id).stream()
                .map(l -> object("change", l.quantityChange, "reason", l.reason, "date", l.createdAt)).toList();
    }

    public List<Map<String, Object>> reviews(UUID id) {
        activeProduct(id);
        return reviews.findByProductIdOrderByCreatedAtDesc(id).stream().map(Views::review).toList();
    }

    @Transactional
    public Map<String, Object> createReview(UUID account, ReviewInput input) {
        Product product = lockedProduct(input.product());
        if (!product.active) throw ApiException.missing("Product");
        if (reviews.existsByProductIdAndAccountId(product.id, account)) throw ApiException.conflict("You have already reviewed this product");
        Review review = new Review();
        review.product = product;
        review.account = accounts.findById(account).orElseThrow(() -> ApiException.missing("Account"));
        review.rating = input.rating();
        review.comment = text(input.comment());
        reviews.saveAndFlush(review);
        recalculateRating(product);
        return Views.review(review);
    }

    @Transactional
    public void deleteReview(UUID id, UUID account, boolean admin) {
        Review review = reviews.findById(id).orElseThrow(() -> ApiException.missing("Review"));
        if (!admin && !review.account.id.equals(account)) throw ApiException.forbidden();
        Product product = lockedProduct(review.product.id);
        reviews.delete(review);
        reviews.flush();
        recalculateRating(product);
    }

    Product activeProduct(UUID id) {
        return products.findById(id).filter(p -> p.active).orElseThrow(() -> ApiException.missing("Product"));
    }

    Product lockedProduct(UUID id) {
        Product locked = products.lock(id).orElseThrow(() -> ApiException.missing("Product"));
        // A purchase or return can already have loaded this product before taking its lock.
        persistence.refresh(locked);
        return locked;
    }

    void changeStock(Product product, int delta, String reason) {
        if (delta == 0) return;
        long next = (long) product.stock + delta;
        if (next < 0 || next > Integer.MAX_VALUE) throw ApiException.conflict("Stock adjustment is out of range");
        product.stock = (int) next;
        StockLog log = new StockLog();
        log.product = product;
        log.quantityChange = delta;
        log.reason = reason;
        logs.save(log);
    }

    private void recalculateRating(Product product) {
        product.numReviews = reviews.countByProductId(product.id);
        product.rating = product.numReviews == 0 ? BigDecimal.ZERO :
                BigDecimal.valueOf(reviews.ratingTotal(product.id))
                        .divide(BigDecimal.valueOf(product.numReviews), 2, RoundingMode.HALF_UP);
    }

    private Category category(UUID id) {
        return categories.findById(id).orElseThrow(() -> ApiException.missing("Category"));
    }

    private String image(String url) {
        if (url.isBlank()) return "";
        try {
            URI parsed = URI.create(url);
            if (parsed.getHost() != null && ("https".equalsIgnoreCase(parsed.getScheme())
                    || "http".equalsIgnoreCase(parsed.getScheme()))) return url;
        } catch (IllegalArgumentException ignored) {
            // Report the same validation error for malformed and unsupported URLs.
        }
        throw ApiException.bad("Images must use HTTP or HTTPS URLs");
    }
}
