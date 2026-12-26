package com.sajhastock.service;

import com.sajhastock.dto.CommonDtos.*;
import com.sajhastock.entity.Product;
import com.sajhastock.entity.Wholesaler;
import com.sajhastock.entity.WholesalerProduct;
import com.sajhastock.repository.ProductRepository;
import com.sajhastock.repository.WholesalerProductRepository;
import com.sajhastock.repository.WholesalerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Read APIs for the product catalog and the wholesaler directory (with each wholesaler's offerings).
 */
@Service
public class CatalogService {

    private final ProductRepository productRepository;
    private final WholesalerRepository wholesalerRepository;
    private final WholesalerProductRepository wholesalerProductRepository;

    public CatalogService(ProductRepository productRepository, WholesalerRepository wholesalerRepository,
                          WholesalerProductRepository wholesalerProductRepository) {
        this.productRepository = productRepository;
        this.wholesalerRepository = wholesalerRepository;
        this.wholesalerProductRepository = wholesalerProductRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductDto> listProducts() {
        return productRepository.findAll().stream()
                .map(p -> new ProductDto(p.getId(), p.getName(), p.getCategory(),
                        p.getBaseUnit(), p.getIndicativeRetailPrice()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<WholesalerDto> listWholesalers() {
        return wholesalerRepository.findAll().stream().map(this::toDto).toList();
    }

    private WholesalerDto toDto(Wholesaler w) {
        List<WholesalerProductDto> catalog = wholesalerProductRepository.findByWholesalerId(w.getId())
                .stream()
                .map(this::toCatalogDto)
                .toList();
        return new WholesalerDto(w.getId(), w.getName(), w.getCity(), w.getRating(),
                w.getServiceRadiusKm(), w.getAggressiveness(), catalog);
    }

    private WholesalerProductDto toCatalogDto(WholesalerProduct wp) {
        Product p = wp.getProduct();
        return new WholesalerProductDto(wp.getId(), p.getName(), p.getBaseUnit(),
                wp.getBasePricePerUnit(), wp.getMaxDiscountPct());
    }
}
