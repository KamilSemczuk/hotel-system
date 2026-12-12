package com.example.backend_spring.service;

import com.example.backend_spring.exception.NotFoundException;
import com.example.backend_spring.mapper.EntityMapper;
import com.example.backend_spring.model.BaseEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Generyczny serwis CRUD dla dowolnej encji. Na zewnątrz wychodzą tylko DTO – encje zamienia mapper.
 *
 * @param <T>   typ encji (musi mieć id – BaseEntity)
 * @param <ID>  typ identyfikatora
 * @param <REQ> DTO wejściowe (POST/PUT)
 * @param <RES> DTO wyjściowe (odpowiedź API)
 */
@Transactional
public abstract class CrudService<T extends BaseEntity<ID>, ID, REQ, RES> {

    protected final JpaRepository<T, ID> repository;
    protected final EntityMapper<T, REQ, RES> mapper;
    private final String entityName;

    protected CrudService(JpaRepository<T, ID> repository, EntityMapper<T, REQ, RES> mapper, String entityName) {
        this.repository = repository;
        this.mapper = mapper;
        this.entityName = entityName;
    }

    @Transactional(readOnly = true)
    public List<RES> findAll() {
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public RES findById(ID id) {
        return mapper.toDto(getEntity(id));
    }

    // saveAndFlush – błąd unikalności pojawi się tutaj (→ 409), a nie dopiero przy commicie
    public RES create(REQ request) {
        return mapper.toDto(repository.saveAndFlush(mapper.toEntity(request)));
    }

    public RES update(ID id, REQ request) {
        T entity = getEntity(id);   // 404, jeśli nie ma takiego rekordu
        mapper.updateEntity(entity, request);
        return mapper.toDto(repository.saveAndFlush(entity));
    }

    public void delete(ID id) {
        T entity = getEntity(id);
        beforeDelete(entity);
        repository.delete(entity);
        repository.flush(); // błąd klucza obcego pojawi się tutaj (→ 409)
    }

    protected T getEntity(ID id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException(entityName + " o id " + id + " nie istnieje"));
    }

    // Miejsce na dodatkową logikę w klasach pochodnych
    protected void beforeDelete(T entity) {
    }
}
