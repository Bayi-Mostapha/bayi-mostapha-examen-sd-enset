package ma.enset.poc.transfer.projection;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransferRepository extends JpaRepository<TransferEntity, String> {
    List<TransferEntity> findByStatus(String status);
    List<TransferEntity> findByBeneficiaryId(String beneficiaryId);
    List<TransferEntity> findByStatusAndBeneficiaryId(String status, String beneficiaryId);
}