package ma.enset.poc.transfer.mcp;

import ma.enset.poc.transfer.TransferStatus;
import ma.enset.poc.transfer.TransferType;
import ma.enset.poc.transfer.projection.TransferEntity;
import ma.enset.poc.transfer.projection.TransferRepository;
import ma.enset.poc.transfer.rest.TransferDto;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class TransferMcpTools {
    private final TransferRepository repository;

    public TransferMcpTools(TransferRepository repository) {
        this.repository = repository;
    }

    @Tool(name = "list_transfers", description = "List transfers optionally filtered by status")
    public List<TransferDto> listTransfers(@ToolParam(description = "Optional status filter", required = false) String status) {
        List<TransferEntity> list;
        if (status != null && !status.isBlank()) {
            list = repository.findByStatus(status);
        } else {
            list = repository.findAll();
        }
        return list.stream().map(this::toDto).collect(Collectors.toList());
    }

    @Tool(name = "get_transfer", description = "Get a transfer by id")
    public TransferDto getTransfer(@ToolParam(description = "Transfer id") String id) {
        Optional<TransferEntity> opt = repository.findById(id);
        return opt.map(this::toDto).orElse(null);
    }

    @Tool(name = "list_transfers_by_beneficiary", description = "List transfers by beneficiary id")
    public List<TransferDto> listTransfersByBeneficiary(@ToolParam(description = "Beneficiary id") String beneficiaryId) {
        return repository.findByBeneficiaryId(beneficiaryId).stream().map(this::toDto).collect(Collectors.toList());
    }

    @Tool(name = "get_transfer_statistics", description = "Get transfer statistics: total, byStatus, totalAmount")
    public Map<String, Object> getTransferStatistics() {
        List<TransferEntity> all = repository.findAll();
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", all.size());
        Map<String, Long> byStatus = new HashMap<>();
        for (TransferStatus s : TransferStatus.values()) {
            byStatus.put(s.name(), 0L);
        }
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (TransferEntity e : all) {
            if (e.getStatus() != null) {
                byStatus.put(e.getStatus(), byStatus.getOrDefault(e.getStatus(), 0L) + 1);
            }
            if (e.getAmount() != null) {
                totalAmount = totalAmount.add(e.getAmount());
            }
        }
        stats.put("byStatus", byStatus);
        stats.put("totalAmount", totalAmount);
        return stats;
    }

    private TransferDto toDto(TransferEntity entity) {
        TransferDto dto = new TransferDto();
        dto.setId(entity.getId());
        dto.setBeneficiaryId(entity.getBeneficiaryId());
        dto.setSourceRib(entity.getSourceRib());
        dto.setAmount(entity.getAmount());
        dto.setDescription(entity.getDescription());
        dto.setDate(entity.getDate());
        dto.setType(entity.getType() != null ? TransferType.valueOf(entity.getType()) : null);
        dto.setStatus(entity.getStatus() != null ? TransferStatus.valueOf(entity.getStatus()) : null);
        dto.setRejectionReason(entity.getRejectionReason());
        return dto;
    }
}