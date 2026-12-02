package com.armamentobelico.portalarmamentobelico.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.armamentobelico.portalarmamentobelico.model.Aliado;

@Repository
public interface AliadoRepository extends CrudRepository<Aliado, UUID> {

    @Query("SELECT * FROM aliado WHERE ativo = 1 ORDER BY ordem_exibicao ASC, nome COLLATE NOCASE ASC")
    List<Aliado> findAllAtivosOrdenados();

    @Query("SELECT * FROM aliado ORDER BY ordem_exibicao ASC, nome COLLATE NOCASE ASC")
    List<Aliado> findAllOrdenados();

    @Query("SELECT * FROM aliado WHERE ativo = :ativo ORDER BY ordem_exibicao ASC, nome COLLATE NOCASE ASC")
    List<Aliado> findByAtivoOrdenados(@Param("ativo") int ativo);

    @Query("SELECT COUNT(*) FROM aliado WHERE ativo = 1")
    long countAtivos();

    @Query("SELECT COUNT(*) FROM aliado WHERE ativo = 0")
    long countInativos();
}
