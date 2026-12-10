package com.fem.firmas.repository;

import com.fem.firmas.model.Firma;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FirmaRepository extends JpaRepository<Firma, Integer> {

    List<Firma> findByDocTipoAndReferenciaIdOrderByIdFirmaAsc(String docTipo, Integer referenciaId);

    Optional<Firma> findFirstByDocTipoAndReferenciaIdAndFirmanteAndEstadoOrderByIdFirmaDesc(
            String docTipo, Integer referenciaId, String firmante, String estado);

    Optional<Firma> findFirstByDocTipoAndReferenciaIdAndFirmanteOrderByIdFirmaDesc(
            String docTipo, Integer referenciaId, String firmante);

    List<Firma> findAllByOrderByIdFirmaDesc();
}
