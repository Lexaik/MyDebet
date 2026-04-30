package com.example.mydebet.service;

import com.example.mydebet.model.Transaction;
import com.example.mydebet.model.TransactionType;
import com.example.mydebet.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.*;

@Service
public class TransactionService {

    @Autowired
    private TransactionRepository transactionRepository;

    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAllByOrderByDateAsc();
    }

    public Transaction getTransactionById(Long id) {
        return transactionRepository.findById(id).orElse(null);
    }

    public Transaction saveTransaction(Transaction transaction) {
        return transactionRepository.save(transaction);
    }

    public void deleteTransaction(Long id) {
        transactionRepository.deleteById(id);
    }

    public double getBalanceUpToDate(LocalDate date) {
        Double totalIncome = transactionRepository.getTotalIncomeUpToDate(date);
        Double totalExpense = transactionRepository.getTotalExpenseUpToDate(date);

        totalIncome = totalIncome == null ? 0 : totalIncome;
        totalExpense = totalExpense == null ? 0 : totalExpense;

        return totalIncome - totalExpense;
    }

    public List<Transaction> getTransactionsWithWarning() {
        List<Transaction> allTransactions = getAllTransactions();
        double runningBalance = 0;
        Set<Long> warningIds = new HashSet<>();

        allTransactions.sort(Comparator.comparing(Transaction::getDate));

        for (Transaction transaction : allTransactions) {
            if (transaction.getType() == TransactionType.INCOME) {
                runningBalance += transaction.getAmount();
            } else {
                if (runningBalance - transaction.getAmount() < 0) {
                    warningIds.add(transaction.getId());
                }
                runningBalance -= transaction.getAmount();
            }
        }

        for (Transaction transaction : allTransactions) {
            transaction.setWarning(warningIds.contains(transaction.getId()));
        }

        return allTransactions;
    }

}
