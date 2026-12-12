package com.example.backend_spring.mapper;

import com.example.backend_spring.dto.CategoryDto;
import com.example.backend_spring.dto.CategoryRequest;
import com.example.backend_spring.model.Category;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper implements EntityMapper<Category, CategoryRequest, CategoryDto> {

    @Override
    public CategoryDto toDto(Category c) {
        return new CategoryDto(c.getId(), c.getName(), c.getDescription(), c.getCapacity(), c.getBasePrice());
    }

    @Override
    public Category toEntity(CategoryRequest req) {
        return new Category(req.name(), req.description(), req.capacity(), req.basePrice());
    }

    @Override
    public void updateEntity(Category c, CategoryRequest req) {
        c.setName(req.name());
        c.setDescription(req.description());
        c.setCapacity(req.capacity());
        c.setBasePrice(req.basePrice());
    }
}
