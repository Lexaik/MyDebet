package com.example.mydebet.repository;

import com.example.mydebet.model.Transaction;
import com.example.mydebet.model.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findAllByOrderByDateAsc();

    List<Transaction> findByTypeOrderByDateAsc(TransactionType type);

    @Query("SELECT SUM(t.amount) FROM Transaction t WHERE t.type = 'INCOME' AND t.date <= ?1")
    Double getTotalIncomeUpToDate(LocalDate date);

    @Query("SELECT SUM(t.amount) FROM Transaction t WHERE t.type = 'EXPENSE' AND t.date <= ?1")
    Double getTotalExpenseUpToDate(LocalDate date);
}
