package com.example.backend_spring.controller;

import com.example.backend_spring.service.CrudService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Generyczny kontroler REST: GET, GET/{id}, POST, PUT/{id}, DELETE/{id}.
 * Przyjmuje DTO wejściowe (REQ), zwraca DTO wyjściowe (RES) – nigdy encję.
 * Klasa pochodna podaje tylko @RequestMapping i serwis.
 */
public abstract class CrudController<ID, REQ, RES> {

    protected final CrudService<?, ID, REQ, RES> service;

    protected CrudController(CrudService<?, ID, REQ, RES> service) {
        this.service = service;
    }

    @GetMapping
    public List<RES> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public RES getById(@PathVariable ID id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RES create(@Valid @RequestBody REQ request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public RES update(@PathVariable ID id, @Valid @RequestBody REQ request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable ID id) {
        service.delete(id);
    }
}
