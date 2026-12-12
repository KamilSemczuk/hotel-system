package com.example.backend_spring.mapper;

/**
 * Wspólny kontrakt mappera używany przez generyczny CrudService.
 *
 * @param <T>   encja
 * @param <REQ> DTO wejściowe (POST/PUT)
 * @param <RES> DTO wyjściowe (odpowiedź API)
 */
public interface EntityMapper<T, REQ, RES> {

    RES toDto(T entity);

    T toEntity(REQ request);

    // Nadpisanie pól przy PUT
    void updateEntity(T entity, REQ request);
}
