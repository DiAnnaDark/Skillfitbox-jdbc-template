package ru.skillbox.skillfitbox.service;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.skillfitbox.dto.ServiceDto;
import ru.skillbox.skillfitbox.entity.AdditionalService;
import ru.skillbox.skillfitbox.mapper.ServiceMapper;
import ru.skillbox.skillfitbox.repository.AdditionalServiceRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdditionalServicesHandlingService {

    private final AdditionalServiceRepository additionalServiceRepository;
    private final ServiceMapper serviceMapper;

    public List<ServiceDto> getAllServices() {
        List<AdditionalService> additionalServices = additionalServiceRepository.findAll();
        return additionalServices.stream()
                .map(service -> {
                    ServiceDto serviceDto = serviceMapper.toDto(service);
                    List<String> clientNames =
                            additionalServiceRepository.findClientNamesByServiceId(serviceDto.getId());
                    serviceDto.setClientNames(clientNames);
                    return serviceDto;
                })
                .collect(Collectors.toList());
    }

    public ServiceDto getServiceByIdWithClients(String id) {
        AdditionalService additionalService = additionalServiceRepository.findById(id);
        if (additionalService == null) {
            return null;
        }

        ServiceDto serviceDto = serviceMapper.toDto(additionalService);
        List<String> clientNames =
                additionalServiceRepository.findClientNamesByServiceId(serviceDto.getId());
        serviceDto.setClientNames(clientNames);

        return serviceDto;
    }
}