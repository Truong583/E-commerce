package com.myapp.myapp.dto;

import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.myapp.myapp.model.ProductType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProductRequest {

    @NotNull(message = "Danh mục sản phẩm không được để trống")
    private Long categoryId;

    @NotNull(message = "Loại sản phẩm (DIRECT/AFFILIATE) không được để trống")
    private ProductType productType;

    @NotBlank(message = "Tên sản phẩm không được để trống")
    @Size(max = 255, message = "Tên sản phẩm tối đa 255 ký tự")
    private String name;

    @NotBlank(message = "Slug sản phẩm không được để trống")
    @Size(max = 255, message = "Slug sản phẩm tối đa 255 ký tự")
    private String slug;

    @NotBlank(message = "Thương hiệu không được để trống")
    @Size(max = 100, message = "Thương hiệu tối đa 100 ký tự")
    private String brand;

    @NotBlank(message = "Mô tả sản phẩm không được để trống")
    private String description;

    @NotNull(message = "Giá sản phẩm không được để trống")
    @DecimalMin(value = "0.00", inclusive = true, message = "Giá sản phẩm không được âm")
    private BigDecimal price;

    @NotNull(message = "Số lượng tồn kho không được để trống")
    @Min(value = 0, message = "Số lượng tồn kho không được âm")
    private Integer stockQuantity;

    @NotBlank(message = "Ảnh đại diện sản phẩm không được để trống")
    private String imageUrl;

    private List<String> images;

    @JsonProperty("isFeatured")
    private Boolean isFeatured;

    @Size(max = 64, message = "Tên sàn bán tối đa 64 ký tự")
    private String merchant;

    private String affiliateUrl;

    @Size(max = 64, message = "Nhãn nổi bật tối đa 64 ký tự")
    private String highlightTag;

    private Boolean active;
}
