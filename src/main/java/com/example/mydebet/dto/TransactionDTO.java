package com.example.mydebet.dto;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

public class TransactionDTO {

    private Long id;

    @NotBlank(message = "Описание не может быть пустым")
    @Size(min = 2, max = 100, message = "Описание должно быть от 2 до 100 символов")
    private String description;

    @NotNull(message = "Сумма обязательна")
    @Positive(message = "Сумма должна быть положительной")
    @DecimalMin(value = "0.01", message = "Сумма должна быть больше 0")
    private Double amount;

    @NotNull(message = "Дата обязательна")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @FutureOrPresent(message = "Дата не может быть в прошлом")
    private LocalDate date;

    @NotBlank(message = "Тип операции обязателен")
    private String type;

    private String category;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
}
