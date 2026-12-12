package com.example.backend_spring.service;

import com.example.backend_spring.dto.CategoryDto;
import com.example.backend_spring.dto.CategoryRequest;
import com.example.backend_spring.mapper.CategoryMapper;
import com.example.backend_spring.model.Category;
import com.example.backend_spring.repository.CategoryRepository;
import org.springframework.stereotype.Service;

@Service
public class CategoryService extends CrudService<Category, Long, CategoryRequest, CategoryDto> {

    public CategoryService(CategoryRepository repository, CategoryMapper mapper) {
        super(repository, mapper, "Kategoria");
    }
}
