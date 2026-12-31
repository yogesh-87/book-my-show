package com.yogesh.bookmyshowbackend.service;

import com.yogesh.bookmyshowbackend.dto.CreateProfileRequest;
import com.yogesh.bookmyshowbackend.dto.ProfileResponse;
import com.yogesh.bookmyshowbackend.entity.Customer;
import com.yogesh.bookmyshowbackend.repository.CustomerRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class ProfileService {

    private final CustomerRepository customerRepository;

    public ProfileService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional
    public ProfileResponse create(CreateProfileRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String phone = request.phone().replaceAll("[\\s()-]", "");
        if (customerRepository.existsByEmailIgnoreCase(email)) {
            throw new ProfileConflictException("A profile with this email already exists");
        }
        if (customerRepository.existsByPhone(phone)) {
            throw new ProfileConflictException("A profile with this phone already exists");
        }

        Customer customer = new Customer(request.name().trim(), email, phone);
        try {
            return ProfileResponse.from(customerRepository.saveAndFlush(customer));
        } catch (DataIntegrityViolationException exception) {
            throw new ProfileConflictException("A profile with this email or phone already exists");
        }
    }
}
