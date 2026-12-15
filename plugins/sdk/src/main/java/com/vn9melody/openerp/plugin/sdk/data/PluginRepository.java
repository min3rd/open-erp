package com.vn9melody.openerp.plugin.sdk.data;

import java.util.List;
import java.util.Optional;

/**
 * Typed DAO facade for one {@link PluginEntity} (ADR-S21-004 E2). Entity type,
 * identifier type and field access are checked by the compiler; callers no
 * longer supply SQL strings, query descriptors or {@code ResponseKey} maps.
 * Implementations are contributed by each plugin module (Hibernate/Panache or
 * typed JDBC) and registered in {@link PluginRepositoryRegistry}.
 */
public interface PluginRepository<E, ID> {

    Optional<E> findById(ID id);

    List<E> findAll();

    PageResult<E> findPage(TypedQuery<E> query);

    E save(E entity);

    void deleteById(ID id);

    long count();
}
