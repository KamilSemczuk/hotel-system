package com.example.backend_spring.controller;

import com.example.backend_spring.dto.CategoryDto;
import com.example.backend_spring.dto.CategoryRequest;
import com.example.backend_spring.service.CategoryService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
public class CategoryController extends CrudController<Long, CategoryRequest, CategoryDto> {

    public CategoryController(CategoryService service) {
        super(service);
    }
}
