package com.cartify.controllers;

import com.cartify.dto.Requests.Shipping;
import com.cartify.services.AddressService;
import com.cartify.services.AddressService.SavedAddressView;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/addresses")
@SecurityRequirement(name = "bearerAuth")
public class AddressController {
    private final AddressService service;

    public AddressController(AddressService service) {
        this.service = service;
    }

    @GetMapping
    public List<SavedAddressView> list(@AuthenticationPrincipal UUID account) {
        return service.list(account);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SavedAddressView create(@AuthenticationPrincipal UUID account, @Valid @RequestBody Shipping input) {
        return service.create(account, input);
    }

    @PutMapping("/{id}")
    public SavedAddressView update(@AuthenticationPrincipal UUID account, @PathVariable UUID id,
                                   @Valid @RequestBody Shipping input) {
        return service.update(account, id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UUID account, @PathVariable UUID id) {
        service.delete(account, id);
    }
}
