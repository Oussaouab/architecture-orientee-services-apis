package ma.fpl.banquesecured.mapper;

import ma.fpl.banquesecured.dto.RequestCompteDto;
import ma.fpl.banquesecured.dto.ResponseCompteDto;
import ma.fpl.banquesecured.entities.Compte;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Mapper assurant les conversions entre {@link Compte} et ses DTOs.
 */
@Component
public class CompteMapper {

    public ResponseCompteDto toDto(Compte compte) {
        if (compte == null) {
            return null;
        }
        return new ResponseCompteDto(
                compte.getId(),
                compte.getNom(),
                compte.getTel(),
                normaliserMontant(compte.getSolde())
        );
    }

    public Compte toEntity(RequestCompteDto dto) {
        if (dto == null) {
            return null;
        }
        Compte compte = new Compte();
        updateEntity(compte, dto);
        return compte;
    }

    public void updateEntity(Compte compte, RequestCompteDto dto) {
        compte.setNom(dto.getNom().trim());
        compte.setTel(dto.getTel().trim());
        compte.setSolde(normaliserMontant(dto.getSolde()));
    }

    private BigDecimal normaliserMontant(BigDecimal montant) {
        return montant == null ? null : montant.setScale(2, RoundingMode.HALF_UP);
    }
}
