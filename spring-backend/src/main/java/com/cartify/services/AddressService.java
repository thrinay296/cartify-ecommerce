package com.cartify.services;

import com.cartify.dto.Requests.Shipping;
import com.cartify.entities.Address;
import com.cartify.entities.SavedAddress;
import com.cartify.exceptions.ApiException;
import com.cartify.repositories.AccountRepository;
import com.cartify.repositories.SavedAddressRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class AddressService {
    private static final int MAX_ADDRESSES = 10;
    private final AccountRepository accounts;
    private final SavedAddressRepository addresses;

    public AddressService(AccountRepository accounts, SavedAddressRepository addresses) {
        this.accounts = accounts;
        this.addresses = addresses;
    }

    public List<SavedAddressView> list(UUID account) {
        return addresses.findByAccountIdOrderByCreatedAtAsc(account).stream()
                .map(this::view).toList();
    }

    @Transactional
    public SavedAddressView create(UUID account, Shipping input) {
        var owner = accounts.lock(account).orElseThrow(() -> ApiException.missing("Account"));
        if (addresses.countByAccountId(account) >= MAX_ADDRESSES) {
            throw ApiException.conflict("You can save up to ten addresses");
        }
        SavedAddress entry = new SavedAddress();
        entry.account = owner;
        entry.address = address(input);
        return view(addresses.save(entry));
    }

    @Transactional
    public SavedAddressView update(UUID account, UUID id, Shipping input) {
        SavedAddress entry = owned(account, id);
        entry.address = address(input);
        return view(entry);
    }

    @Transactional
    public void delete(UUID account, UUID id) {
        addresses.delete(owned(account, id));
    }

    private SavedAddress owned(UUID account, UUID id) {
        return addresses.findByIdAndAccountId(id, account)
                .orElseThrow(() -> ApiException.missing("Saved address"));
    }

    public static Address address(Shipping input) {
        return new Address(input.fullName(), input.phone(), input.line1(), input.line2(),
                input.city(), input.state(), input.postalCode(), input.country());
    }

    private SavedAddressView view(SavedAddress entry) {
        return new SavedAddressView(entry.id, entry.address);
    }

    public record SavedAddressView(UUID id, Address address) {}
}
