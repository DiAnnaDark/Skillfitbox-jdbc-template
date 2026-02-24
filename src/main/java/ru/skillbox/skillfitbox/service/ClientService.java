package ru.skillbox.skillfitbox.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.skillfitbox.dto.ClientDetailDto;
import ru.skillbox.skillfitbox.dto.ClientDto;
import ru.skillbox.skillfitbox.entity.*;
import ru.skillbox.skillfitbox.mapper.*;
import ru.skillbox.skillfitbox.repository.*;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ClientService {

    private final ClientRepository clientRepository;
    private final TrainerRepository trainerRepository;
    private final LockerRepository lockerRepository;
    private final AdditionalServiceRepository additionalServiceRepository;
    private final ClientMapper clientMapper;
    private final TrainerMapper trainerMapper;
    private final LockerMapper lockerMapper;

    @Transactional
    public ClientDto addClient(ClientDto clientDto) {
        Client client = clientMapper.toEntity(clientDto);
        client.setIsActive(true);
        Client savedClient = clientRepository.save(client);
        return clientMapper.toDto(savedClient);
    }

    @Transactional
    public ClientDto updateClient(UUID id, ClientDto clientDto) {
        Client existingClient = clientRepository.findClientDetailById(id);
        if (existingClient == null) {
            throw new RuntimeException("Клиент с ID " + id + " не найден");
        }

        clientDto.setId(id);
        Client client = clientMapper.toEntity(clientDto);
        client.setServices(existingClient.getServices());
        client.setLocker(existingClient.getLocker());
        client.setTrainer(existingClient.getTrainer());
        client.setCreatedDatetime(existingClient.getCreatedDatetime());

        Client updatedClient = clientRepository.update(client);
        return clientMapper.toDto(updatedClient);
    }

    public List<ClientDto> getAllClients() {
        return clientRepository.findAll()
                .stream()
                .map(clientMapper::toDto)
                .collect(Collectors.toList());
    }

    public ClientDto getClientById(UUID id) {
        Client client = clientRepository.findById(id);
        return client != null ? clientMapper.toDto(client) : null;
    }

    public ClientDetailDto getClientDetailById(UUID id) {
        Client client = clientRepository.findClientDetailById(id);
        if (client == null) return null;

        ClientDetailDto detailDto = new ClientDetailDto();
        detailDto.setId(client.getId());
        detailDto.setSurname(client.getSurname());
        detailDto.setName(client.getName());
        detailDto.setPatronymic(client.getPatronymic());
        detailDto.setBirthday(client.getBirthday());
        detailDto.setPhone(client.getPhone());
        detailDto.setEmail(client.getEmail());
        detailDto.setIsActive(client.getIsActive());

        if (client.getTrainer() != null)
            detailDto.setTrainer(trainerMapper.toDto(client.getTrainer()));

        if (client.getLocker() != null)
            detailDto.setLocker(lockerMapper.toDto(client.getLocker()));

        if (client.getServices() != null && !client.getServices().isEmpty()) {
            detailDto.setServices(
                    client.getServices().stream()
                            .map(AdditionalService::getName)
                            .collect(Collectors.toList())
            );
        } else {
            detailDto.setServices(new ArrayList<>());
        }

        return detailDto;
    }

    @Transactional
    public void updateClientStatus(UUID id, Boolean isActive) {
        Client client = clientRepository.findClientDetailById(id);
        if (client == null)
            throw new RuntimeException("Клиент с ID " + id + " не найден");

        client.setIsActive(isActive);
        clientRepository.update(client);
    }

    @Transactional
    public void assignTrainer(UUID clientId, UUID trainerId) {
        Client client = clientRepository.findClientDetailById(clientId);
        if (client == null)
            throw new RuntimeException("Клиент не найден");

        Trainer trainer = trainerRepository.findById(trainerId);
        if (trainer == null)
            throw new RuntimeException("Тренер не найден");

        client.setTrainer(trainer);
        clientRepository.update(client);
    }

    @Transactional
    public void addServiceToClient(UUID clientId, String serviceId) {
        if (clientRepository.findById(clientId) == null)
            throw new RuntimeException("Клиент не найден");

        if (additionalServiceRepository.findById(serviceId) == null)
            throw new RuntimeException("Услуга не найдена");

        additionalServiceRepository.addServiceToClient(clientId, serviceId);
    }

    @Transactional
    public void assignLocker(UUID clientId, UUID lockerId) {

        Client client = clientRepository.findClientDetailById(clientId);
        if (client == null)
            throw new RuntimeException("Клиент не найден");

        Locker locker = lockerRepository.findById(lockerId);
        if (locker == null)
            throw new RuntimeException("Шкафчик не найден");

        if (locker.getClient() != null &&
                locker.getClient().getId() != null &&
                !Objects.equals(clientId, locker.getClient().getId())) {
            throw new RuntimeException("Шкафчик уже занят");
        }

        if (client.getLocker() != null) {
            client.getLocker().setClient(null);
            lockerRepository.update(client.getLocker());
        }

        client.setLocker(locker);
        locker.setClient(client);

        clientRepository.update(client);
        lockerRepository.update(locker);
    }
}