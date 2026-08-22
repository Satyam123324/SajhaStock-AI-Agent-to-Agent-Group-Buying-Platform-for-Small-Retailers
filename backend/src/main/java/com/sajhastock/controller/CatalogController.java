package com.sajhastock.controller;

import com.sajhastock.dto.CommonDtos.ProductDto;
import com.sajhastock.dto.CommonDtos.WholesalerDto;
import com.sajhastock.service.CatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/products")
    public List<ProductDto> products() {
        return catalogService.listProducts();
    }

    @GetMapping("/wholesalers")
    public List<WholesalerDto> wholesalers() {
        return catalogService.listWholesalers();
    }
}
