package com.example.Evidencije.service;

import com.example.Evidencije.entity.Client;
import java.util.List;

public interface ClientService {
    Client create(Client client);
    List<Client> getAll();
    void delete(Long id);
}