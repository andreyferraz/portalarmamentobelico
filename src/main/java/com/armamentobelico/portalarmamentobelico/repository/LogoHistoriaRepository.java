package com.armamentobelico.portalarmamentobelico.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.armamentobelico.portalarmamentobelico.model.LogoHistoria;

@Repository
public interface LogoHistoriaRepository extends CrudRepository<LogoHistoria, UUID> {

    @Query("SELECT * FROM logo_historia WHERE ativo = 1 ORDER BY ordem_exibicao ASC, ano_inicio ASC, titulo_pt COLLATE NOCASE ASC")
    List<LogoHistoria> findAllAtivasOrdenadas();

    @Query("SELECT * FROM logo_historia ORDER BY ordem_exibicao ASC, ano_inicio ASC, titulo_pt COLLATE NOCASE ASC")
    List<LogoHistoria> findAllOrdenadas();

    @Query("SELECT * FROM logo_historia WHERE ativo = :ativo ORDER BY ordem_exibicao ASC, ano_inicio ASC, titulo_pt COLLATE NOCASE ASC")
    List<LogoHistoria> findByAtivoOrdenadas(@Param("ativo") int ativo);

    @Query("SELECT COUNT(*) FROM logo_historia WHERE ativo = 1")
    long countAtivas();

    @Query("SELECT COUNT(*) FROM logo_historia WHERE ativo = 0")
    long countInativas();

    @Modifying
    @Query("UPDATE logo_historia SET atual = 0, atualizado_em = :atualizadoEm WHERE atual = 1")
    void desmarcarTodasAtuais(@Param("atualizadoEm") String atualizadoEm);
}
