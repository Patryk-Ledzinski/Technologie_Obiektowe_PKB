package pl.edu.agh.pkb.service;

import org.springframework.stereotype.Service;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.repository.OfferedServiceRepository;
import java.math.BigDecimal;
import java.util.List;

@Service
public class OfferedServiceService {
    private final OfferedServiceRepository offeredServiceRepository;

    public OfferedServiceService(OfferedServiceRepository offeredServiceRepository) {
        this.offeredServiceRepository = offeredServiceRepository;
    }

    public OfferedService create(OfferedService service) {
        if (service.getId() != null) {
            throw new IllegalArgumentException("A new offered service must not have an ID");
        }

        return offeredServiceRepository.save(service);
    }

    public OfferedService getById(Long id) {
        var result = offeredServiceRepository.findById(id);
        return result.orElseThrow();
    }

    public List<OfferedService> getAll() {
        return offeredServiceRepository.findAll();
    }

    public void delete(Long id){
        OfferedService service = getById(id);
        offeredServiceRepository.delete(service);
    }

    public OfferedService update(Long id, String name, String description,
                                 BigDecimal price, PricingType pricingType) {
        OfferedService service = getById(id);
        service.setName(name);
        service.setDescription(description);
        service.setPrice(price);
        service.setPricingType(pricingType);
        return offeredServiceRepository.save(service);
    }
}
