package ma.enset.poc.beneficiary.projection;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BeneficiaryRepository extends JpaRepository<BeneficiaryEntity, String> {
    List<BeneficiaryEntity> findByDeletedFalse();
    Optional<BeneficiaryEntity> findByIdAndDeletedFalse(String id);
    Optional<BeneficiaryEntity> findByRibAndDeletedFalse(String rib);
}