package pl.edu.agh.pkb.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.catalog.ServiceProvider;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.repository.ServiceProviderRepository;
import pl.edu.agh.pkb.repository.OfferedServiceRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional
public class OfferedServiceService {
    private final OfferedServiceRepository offeredServiceRepository;
    private final ServiceProviderRepository serviceProviderRepository;

    public OfferedServiceService(
            OfferedServiceRepository offeredServiceRepository,
            ServiceProviderRepository serviceProviderRepository) {
        this.offeredServiceRepository = offeredServiceRepository;
        this.serviceProviderRepository = serviceProviderRepository;
    }

    public OfferedService create(OfferedService service) {
        if (service == null || service.getId() != null) {
            throw new IllegalArgumentException("A new offered service must not have an ID");
        }

        validate(service.getName(), service.getPrice(),
                service.getPricingType());

        if (service.getProvider() == null) {
            throw new IllegalArgumentException(
                    "Service provider is required");
        }

        ServiceProvider provider =
                getProviderById(service.getProvider().getId());

        service.setProvider(provider);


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
        validate(name, price, pricingType);
        OfferedService service = getById(id);
        service.setName(name);
        service.setDescription(description);
        service.setPrice(price);
        service.setPricingType(pricingType);
        return offeredServiceRepository.save(service);
    }

    public OfferedService updateProvider(Long id, Long providerId) {

        OfferedService service = getById(id);
        ServiceProvider provider = getProviderById(providerId);

        service.setProvider(provider);

        return offeredServiceRepository.save(service);
    }

    private ServiceProvider getProviderById(Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Service provider ID is required");
        }

        return serviceProviderRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException(
                        "Service provider not found: " + id));
    }

    private void validate(
            String name, BigDecimal price, PricingType pricingType) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Service name is required");
        }

        if (price == null || price.signum() < 0) {
            throw new IllegalArgumentException(
                    "Invalid service price");
        }

        if (pricingType == null) {
            throw new IllegalArgumentException(
                    "Pricing type is required");
        }
    }
}
