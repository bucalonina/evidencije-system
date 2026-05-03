package com.example.Evidencije.controller;

import com.example.Evidencije.entity.Client;
import com.example.Evidencije.service.ClientService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/clients")
@CrossOrigin(origins = "*") // kasnije ćemo suziti za React
public class ClientController {

    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    // dodaj klijenta
    @PostMapping
    public Client create(@RequestBody Client client) {
        return clientService.create(client);
    }

    // svi klijenti
    @GetMapping
    public List<Client> getAll() {
        return clientService.getAll();
    }

    // obriši klijenta
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        clientService.delete(id);
    }

}
