package io.eddie.demo.domain.products.model.entity;

import io.eddie.core.model.persistence.BaseEntity;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.elasticsearch.annotations.Setting;

@Getter
@Entity
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
@Table(
        indexes = {
                @Index(name = "idx_product_updated_at", columnList = "updatedAt")
        }
)
public class Product extends BaseEntity {

    private String accountCode;

    private String name;
    private String description;
    private Long price;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_code", referencedColumnName = "code")
    private Category category;

    @Builder
    public Product(String accountCode, String name, String description, Long price) {
        this.accountCode = accountCode;
        this.name = name;
        this.description = description;
        this.price = price;
    }

    public void update(String name, String description, Long price) {
        this.name = name;
        this.description = description;
        this.price = price;
    }

}
