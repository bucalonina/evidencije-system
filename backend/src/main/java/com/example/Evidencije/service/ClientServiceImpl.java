package com.example.Evidencije.service;

import com.example.Evidencije.entity.Client;
import com.example.Evidencije.repository.ClientRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ClientServiceImpl implements ClientService {
    private final NotificationService notificationService;

    private final ClientRepository clientRepository;

    public ClientServiceImpl(ClientRepository clientRepository,
                             NotificationService notificationService) {
        this.clientRepository = clientRepository;
        this.notificationService = notificationService;
    }

    @Override
    public Client create(Client client) {
        return clientRepository.save(client);
    }

    @Override
    public List<Client> getAll() {
        return clientRepository.findAll();
    }

    @Override
    public void delete(Long id) {
        clientRepository.deleteById(id);

        notificationService.deleteAll();
        notificationService.generateNotifications();
    }
}
