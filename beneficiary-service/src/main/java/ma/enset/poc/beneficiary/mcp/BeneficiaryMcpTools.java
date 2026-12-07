package ma.enset.poc.beneficiary.mcp;

import ma.enset.poc.beneficiary.PersonType;
import ma.enset.poc.beneficiary.projection.BeneficiaryEntity;
import ma.enset.poc.beneficiary.projection.BeneficiaryRepository;
import ma.enset.poc.beneficiary.rest.BeneficiaryDto;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class BeneficiaryMcpTools {
    private final BeneficiaryRepository repository;

    public BeneficiaryMcpTools(BeneficiaryRepository repository) {
        this.repository = repository;
    }

    @Tool(name = "list_beneficiaries", description = "List all non-deleted beneficiaries")
    public List<BeneficiaryDto> listBeneficiaries() {
        return repository.findByDeletedFalse().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Tool(name = "get_beneficiary", description = "Get a beneficiary by id")
    public BeneficiaryDto getBeneficiary(@ToolParam(description = "Beneficiary id") String id) {
        Optional<BeneficiaryEntity> opt = repository.findByIdAndDeletedFalse(id);
        if (opt.isEmpty()) {
            return null;
        }
        return toDto(opt.get());
    }

    @Tool(name = "search_beneficiaries", description = "Case-insensitive contains search on firstName, lastName, or rib")
    public List<BeneficiaryDto> searchBeneficiaries(@ToolParam(description = "Search query") String query) {
        if (query == null) query = "";
        String q = query.toLowerCase();
        return repository.findByDeletedFalse().stream()
                .filter(e -> (e.getFirstName() != null && e.getFirstName().toLowerCase().contains(q))
                        || (e.getLastName() != null && e.getLastName().toLowerCase().contains(q))
                        || (e.getRib() != null && e.getRib().toLowerCase().contains(q)))
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    private BeneficiaryDto toDto(BeneficiaryEntity entity) {
        BeneficiaryDto dto = new BeneficiaryDto();
        dto.setId(entity.getId());
        dto.setFirstName(entity.getFirstName());
        dto.setLastName(entity.getLastName());
        dto.setRib(entity.getRib());
        dto.setPersonType(entity.getPersonType() != null ? PersonType.valueOf(entity.getPersonType()) : null);
        return dto;
    }
}