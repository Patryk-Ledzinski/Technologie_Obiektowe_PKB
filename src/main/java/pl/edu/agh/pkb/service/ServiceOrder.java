package pl.edu.agh.pkb.service;

import java.time.LocalDate;

public record ServiceOrder(Long serviceId,
                           int quantity,
                           LocalDate serviceDate) {
}
